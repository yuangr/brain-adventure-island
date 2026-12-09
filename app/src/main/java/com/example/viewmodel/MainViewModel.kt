package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorService
import com.example.data.ProgressManager
import com.example.data.UpdateCheckerService
import com.example.data.WebDavConfig
import com.example.data.WebDavSyncService
import com.example.data.db.AppDatabase
import com.example.data.db.DailyCacheEntity
import com.example.data.db.QuestionDbRepository
import com.example.model.AiConfig
import com.example.model.AiProtocol
import com.example.model.AiProviderPreset
import com.example.model.ChildProfile
import com.example.model.ParentSettings
import com.example.util.CryptoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val appDatabase: AppDatabase = AppDatabase.getDatabase(application)
    val questionDbRepository = QuestionDbRepository(appDatabase.questionDao())
    val aiTutorService = AiTutorService()
    val webDavSyncService = WebDavSyncService()
    val updateCheckerService = UpdateCheckerService()

    private val metaPrefs = application.getSharedPreferences("quest_profiles_meta", Application.MODE_PRIVATE)

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<ChildProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow(loadActiveProfile())
    val activeProfile: StateFlow<ChildProfile> = _activeProfile.asStateFlow()

    private val _progressManager = MutableStateFlow(createProgressManagerFor(_activeProfile.value.id))
    val progressManager: StateFlow<ProgressManager> = _progressManager.asStateFlow()

    private val _parentSettings = MutableStateFlow(loadParentSettings())
    val parentSettings: StateFlow<ParentSettings> = _parentSettings.asStateFlow()

    private val _aiConfig = MutableStateFlow(loadAiConfig())
    val aiConfig: StateFlow<AiConfig> = _aiConfig.asStateFlow()

    private val _webDavConfig = MutableStateFlow(loadWebDavConfig())
    val webDavConfig: StateFlow<WebDavConfig> = _webDavConfig.asStateFlow()

    private val _todayStudiedMinutes = MutableStateFlow(loadTodayStudiedMinutes())
    val todayStudiedMinutes: StateFlow<Int> = _todayStudiedMinutes.asStateFlow()

    init {
        aiTutorService.updateConfig(_aiConfig.value)
        viewModelScope.launch(Dispatchers.IO) {
            AppDatabase.populateDatabase(appDatabase.questionDao())
            val today = todayDateStr()
            val gradeNum = _progressManager.value.currentGrade.value.gradeNumber
            val cacheKey = "${_activeProfile.value.id}_${today}_$gradeNum"
            appDatabase.dailyCacheDao().getByKey(cacheKey)?.let { cached ->
                val list = aiTutorService.deserializeQuestionsFromJson(cached.questionsJson)
                if (list.isNotEmpty()) {
                    _progressManager.value.setDailyChallengeQuestionsOverride(list)
                }
            }
        }
    }

    private fun createProgressManagerFor(profileId: String): ProgressManager {
        val prefsName = if (profileId == "default") "quest_learning_prefs" else "quest_learning_prefs_$profileId"
        return ProgressManager(
            getApplication(),
            prefsName = prefsName,
            mistakeDao = appDatabase.mistakeDao(),
            profileId = profileId
        )
    }

    fun switchProfile(profileId: String) {
        val target = _profiles.value.find { it.id == profileId } ?: return
        metaPrefs.edit().putString("active_profile_id", target.id).apply()
        _activeProfile.value = target
        _progressManager.value = createProgressManagerFor(target.id)
    }

    fun createProfile(name: String, avatarEmoji: String, gradeNumber: Int): ChildProfile {
        val cleanName = name.trim().ifEmpty { "小状元" }
        val profile = ChildProfile(
            id = "child_${System.currentTimeMillis()}",
            name = cleanName,
            avatarEmoji = avatarEmoji,
            gradeNumber = gradeNumber.coerceIn(1, 6)
        )
        val updated = _profiles.value + profile
        saveProfiles(updated)
        metaPrefs.edit().putString("active_profile_id", profile.id).apply()
        _activeProfile.value = profile
        val pm = createProgressManagerFor(profile.id)
        val grade = com.example.model.Grade.entries.find { it.gradeNumber == profile.gradeNumber }
            ?: com.example.model.Grade.GRADE_1
        pm.selectGrade(grade)
        _progressManager.value = pm
        return profile
    }

    fun updateParentSettings(settings: ParentSettings) {
        metaPrefs.edit()
            .putInt("eye_care_minutes", settings.eyeCareMinutes)
            .putInt("daily_limit_minutes", settings.dailyLimitMinutes)
            .apply()
        _parentSettings.value = settings
    }

    fun updateAiConfig(config: AiConfig) {
        val cleanedModels = config.cachedModels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val cleanedVisionModels = config.visionCachedModels.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val finalConfig = config.copy(
            baseUrl = config.baseUrl.trim(),
            apiKey = config.apiKey.trim(),
            model = config.model.trim(),
            cachedModels = cleanedModels,
            visionBaseUrl = config.visionBaseUrl.trim(),
            visionApiKey = config.visionApiKey.trim(),
            visionModel = config.visionModel.trim(),
            visionCachedModels = cleanedVisionModels
        )
        val modelsArr = JSONArray().apply { cleanedModels.forEach { put(it) } }
        val visionModelsArr = JSONArray().apply { cleanedVisionModels.forEach { put(it) } }
        metaPrefs.edit()
            .putString("ai_preset_id", finalConfig.presetId)
            .putString("ai_protocol", finalConfig.protocol.id)
            .putString("ai_base_url", finalConfig.baseUrl)
            .putString("ai_api_key", CryptoHelper.encrypt(finalConfig.apiKey))
            .putString("ai_model", finalConfig.model)
            .putString("ai_cached_models_json", modelsArr.toString())
            .putString("ai_vision_mode", finalConfig.visionMode.id)
            .putString("ai_vision_preset_id", finalConfig.visionPresetId)
            .putString("ai_vision_protocol", finalConfig.visionProtocol.id)
            .putString("ai_vision_base_url", finalConfig.visionBaseUrl)
            .putString("ai_vision_api_key", CryptoHelper.encrypt(finalConfig.visionApiKey))
            .putString("ai_vision_model", finalConfig.visionModel)
            .putString("ai_vision_cached_models_json", visionModelsArr.toString())
            .apply()
        _aiConfig.value = finalConfig
        aiTutorService.updateConfig(finalConfig)
    }

    private fun loadAiConfig(): AiConfig {
        val preset = AiProviderPreset.fromId(metaPrefs.getString("ai_preset_id", AiProviderPreset.DEEPSEEK.id))
        val protocol = AiProtocol.fromId(metaPrefs.getString("ai_protocol", preset.protocol.id))
        val baseUrl = metaPrefs.getString("ai_base_url", preset.defaultBaseUrl) ?: preset.defaultBaseUrl
        val rawStoredKey = metaPrefs.getString("ai_api_key", "") ?: ""
        val apiKey = CryptoHelper.decrypt(rawStoredKey)
        if (rawStoredKey.isNotEmpty() && !rawStoredKey.startsWith("enc_v1:") && !rawStoredKey.startsWith("local_v1:") && apiKey.isNotEmpty()) {
            metaPrefs.edit().putString("ai_api_key", CryptoHelper.encrypt(apiKey)).apply()
        }
        val model = metaPrefs.getString("ai_model", preset.defaultModel) ?: preset.defaultModel
        val cachedJson = metaPrefs.getString("ai_cached_models_json", null)
        val cachedModels = if (!cachedJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(cachedJson)
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val visionMode = com.example.model.AiVisionMode.fromId(metaPrefs.getString("ai_vision_mode", null))
        val visionPreset = AiProviderPreset.fromId(metaPrefs.getString("ai_vision_preset_id", AiProviderPreset.ZHIPU.id))
        val visionProtocol = AiProtocol.fromId(metaPrefs.getString("ai_vision_protocol", visionPreset.protocol.id))
        val visionBaseUrl = metaPrefs.getString("ai_vision_base_url", visionPreset.defaultBaseUrl) ?: visionPreset.defaultBaseUrl
        val rawStoredVisionKey = metaPrefs.getString("ai_vision_api_key", "") ?: ""
        val visionApiKey = CryptoHelper.decrypt(rawStoredVisionKey)
        if (rawStoredVisionKey.isNotEmpty() && !rawStoredVisionKey.startsWith("enc_v1:") && !rawStoredVisionKey.startsWith("local_v1:") && visionApiKey.isNotEmpty()) {
            metaPrefs.edit().putString("ai_vision_api_key", CryptoHelper.encrypt(visionApiKey)).apply()
        }
        val defaultVisionModel = visionPreset.defaultVisionModel ?: visionPreset.defaultModel
        val visionModel = metaPrefs.getString("ai_vision_model", defaultVisionModel) ?: defaultVisionModel
        val visionCachedJson = metaPrefs.getString("ai_vision_cached_models_json", null)
        val visionCachedModels = if (!visionCachedJson.isNullOrBlank()) {
            try {
                val arr = JSONArray(visionCachedJson)
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        return AiConfig(
            presetId = preset.id,
            protocol = protocol,
            baseUrl = baseUrl,
            apiKey = apiKey,
            model = model,
            cachedModels = cachedModels,
            visionMode = visionMode,
            visionPresetId = visionPreset.id,
            visionProtocol = visionProtocol,
            visionBaseUrl = visionBaseUrl,
            visionApiKey = visionApiKey,
            visionModel = visionModel,
            visionCachedModels = visionCachedModels
        )
    }

    fun exportAllBackupJson(): String {
        val app = getApplication<Application>()
        val profilesList = _profiles.value
        val profilesArr = JSONArray()
        val prefsMapObj = JSONObject()

        profilesList.forEach { prof ->
            profilesArr.put(JSONObject().apply {
                put("id", prof.id)
                put("name", prof.name)
                put("avatarEmoji", prof.avatarEmoji)
                put("gradeNumber", prof.gradeNumber)
            })
            val prefsName = if (prof.id == "default") "quest_learning_prefs" else "quest_learning_prefs_${prof.id}"
            val sp = app.getSharedPreferences(prefsName, Application.MODE_PRIVATE)
            val entriesObj = JSONObject()
            sp.all.forEach { (k, v) ->
                val itemObj = when (v) {
                    is Boolean -> JSONObject().put("type", "bool").put("value", v)
                    is Int -> JSONObject().put("type", "int").put("value", v)
                    is Long -> JSONObject().put("type", "long").put("value", v)
                    is Float -> JSONObject().put("type", "float").put("value", v.toDouble())
                    is String -> JSONObject().put("type", "string").put("value", v)
                    is Set<*> -> JSONObject().put("type", "string_set").put("value", JSONArray(v.map { it.toString() }))
                    else -> null
                }
                if (itemObj != null) entriesObj.put(k, itemObj)
            }
            prefsMapObj.put(prefsName, entriesObj)
        }

        val ps = _parentSettings.value
        val root = JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("activeProfileId", _activeProfile.value.id)
            put("parentSettings", JSONObject().apply {
                put("eyeCareMinutes", ps.eyeCareMinutes)
                put("dailyLimitMinutes", ps.dailyLimitMinutes)
            })
            put("profiles", profilesArr)
            put("profilePrefs", prefsMapObj)
        }
        return root.toString(2)
    }

    fun importAllBackupJson(rawJson: String): Result<Int> {
        return try {
            val trimmed = rawJson.trim()
            if (trimmed.isBlank()) {
                return Result.failure(IllegalArgumentException("请粘贴备份 JSON 内容"))
            }
            val root = JSONObject(trimmed)
            val profilesArr = root.optJSONArray("profiles")
                ?: return Result.failure(IllegalArgumentException("备份格式不正确：缺少 profiles 字段"))
            val prefsMapObj = root.optJSONObject("profilePrefs")
                ?: return Result.failure(IllegalArgumentException("备份格式不正确：缺少 profilePrefs 字段"))

            val importedProfiles = mutableListOf<ChildProfile>()
            for (i in 0 until profilesArr.length()) {
                val o = profilesArr.optJSONObject(i) ?: continue
                importedProfiles.add(
                    ChildProfile(
                        id = o.optString("id", "default"),
                        name = o.optString("name", "默认小档案"),
                        avatarEmoji = o.optString("avatarEmoji", "🐰"),
                        gradeNumber = o.optInt("gradeNumber", 1).coerceIn(1, 6)
                    )
                )
            }
            if (importedProfiles.isEmpty()) {
                return Result.failure(IllegalArgumentException("备份中没有任何有效档案"))
            }

            val app = getApplication<Application>()
            val keys = prefsMapObj.keys()
            while (keys.hasNext()) {
                val prefsName = keys.next()
                if (!prefsName.startsWith("quest_learning_prefs")) continue
                val entriesObj = prefsMapObj.optJSONObject(prefsName) ?: continue
                val editor = app.getSharedPreferences(prefsName, Application.MODE_PRIVATE).edit()
                editor.clear()
                val eKeys = entriesObj.keys()
                while (eKeys.hasNext()) {
                    val k = eKeys.next()
                    val entry = entriesObj.optJSONObject(k) ?: continue
                    when (entry.optString("type")) {
                        "bool" -> editor.putBoolean(k, entry.optBoolean("value"))
                        "int" -> editor.putInt(k, entry.optInt("value"))
                        "long" -> editor.putLong(k, entry.optLong("value"))
                        "float" -> editor.putFloat(k, entry.optDouble("value").toFloat())
                        "string" -> editor.putString(k, entry.optString("value"))
                        "string_set" -> {
                            val arr = entry.optJSONArray("value")
                            val set = linkedSetOf<String>()
                            if (arr != null) {
                                for (j in 0 until arr.length()) {
                                    set.add(arr.optString(j))
                                }
                            }
                            editor.putStringSet(k, set)
                        }
                    }
                }
                editor.commit()
            }

            saveProfiles(importedProfiles)
            val activeId = root.optString("activeProfileId", importedProfiles.first().id)
            val resolvedActive = importedProfiles.find { it.id == activeId } ?: importedProfiles.first()
            metaPrefs.edit().putString("active_profile_id", resolvedActive.id).commit()

            root.optJSONObject("parentSettings")?.let { psObj ->
                updateParentSettings(
                    ParentSettings(
                        eyeCareMinutes = psObj.optInt("eyeCareMinutes", 20),
                        dailyLimitMinutes = psObj.optInt("dailyLimitMinutes", 60)
                    )
                )
            }

            _activeProfile.value = resolvedActive
            _progressManager.value = createProgressManagerFor(resolvedActive.id)
            Result.success(importedProfiles.size)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("备份解析失败：${e.message ?: "请检查 JSON 格式"}"))
        }
    }

    private fun loadParentSettings(): ParentSettings {
        return ParentSettings(
            eyeCareMinutes = metaPrefs.getInt("eye_care_minutes", 20),
            dailyLimitMinutes = metaPrefs.getInt("daily_limit_minutes", 60)
        )
    }

    private fun loadActiveProfile(): ChildProfile {
        val activeId = metaPrefs.getString("active_profile_id", "default")
        return _profiles.value.find { it.id == activeId } ?: _profiles.value.first()
    }

    private fun saveProfiles(list: List<ChildProfile>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("avatarEmoji", it.avatarEmoji)
                put("gradeNumber", it.gradeNumber)
            })
        }
        metaPrefs.edit().putString("profiles_json", arr.toString()).apply()
        _profiles.value = list
    }

    private fun loadProfiles(): List<ChildProfile> {
        val defaultList = listOf(ChildProfile("default", "默认小档案", "🐰", 1))
        val json = metaPrefs.getString("profiles_json", null) ?: return defaultList
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<ChildProfile>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    ChildProfile(
                        id = o.optString("id", "default"),
                        name = o.optString("name", "默认小档案"),
                        avatarEmoji = o.optString("avatarEmoji", "🐰"),
                        gradeNumber = o.optInt("gradeNumber", 1).coerceIn(1, 6)
                    )
                )
            }
            if (list.isEmpty()) defaultList else list
        } catch (_: Exception) {
            defaultList
        }
    }

    private fun todayDateStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun loadTodayStudiedMinutes(): Int {
        val key = "studied_minutes_${todayDateStr()}"
        return metaPrefs.getInt(key, 0)
    }

    fun addStudiedMinutes(delta: Int = 1) {
        val key = "studied_minutes_${todayDateStr()}"
        val updated = (_todayStudiedMinutes.value + delta).coerceAtLeast(0)
        metaPrefs.edit().putInt(key, updated).apply()
        _todayStudiedMinutes.value = updated
    }

    fun updateWebDavConfig(config: WebDavConfig) {
        val normalized = config.copy(
            serverUrl = config.serverUrl.trim(),
            username = config.username.trim(),
            remoteFileName = config.remoteFileName.trim().ifBlank { "brain_adventure_island_backup.json" }
        )
        metaPrefs.edit()
            .putString("webdav_url", normalized.serverUrl)
            .putString("webdav_user", normalized.username)
            .putString("webdav_pass", CryptoHelper.encrypt(normalized.password))
            .putString("webdav_file", normalized.remoteFileName)
            .putBoolean("webdav_auto", normalized.autoSyncEnabled)
            .apply()
        _webDavConfig.value = normalized
    }

    private fun loadWebDavConfig(): WebDavConfig {
        val rawPass = metaPrefs.getString("webdav_pass", "") ?: ""
        val pass = CryptoHelper.decrypt(rawPass)
        return WebDavConfig(
            serverUrl = metaPrefs.getString("webdav_url", "") ?: "",
            username = metaPrefs.getString("webdav_user", "") ?: "",
            password = pass,
            remoteFileName = metaPrefs.getString("webdav_file", "brain_adventure_island_backup.json")
                ?: "brain_adventure_island_backup.json",
            autoSyncEnabled = metaPrefs.getBoolean("webdav_auto", false)
        )
    }

    suspend fun syncUploadToWebDav(): Result<String> {
        val cfg = _webDavConfig.value
        val backupJson = exportAllBackupJson()
        return webDavSyncService.uploadBackup(cfg, backupJson)
    }

    suspend fun syncRestoreFromWebDav(): Result<Int> {
        val cfg = _webDavConfig.value
        val dl = webDavSyncService.downloadBackup(cfg)
        return dl.fold(
            onSuccess = { json -> importAllBackupJson(json) },
            onFailure = { err -> Result.failure(err) }
        )
    }

    suspend fun loadOrGenerateAiDailyChallenge(forceRefresh: Boolean = false): Result<String> {
        val today = todayDateStr()
        val profile = _activeProfile.value
        val pm = _progressManager.value
        val gradeNum = pm.currentGrade.value.gradeNumber
        val cacheKey = "${profile.id}_${today}_$gradeNum"
        val dao = appDatabase.dailyCacheDao()

        if (!forceRefresh) {
            val cached = dao.getByKey(cacheKey)
            if (cached != null) {
                val restored = aiTutorService.deserializeQuestionsFromJson(cached.questionsJson)
                if (restored.isNotEmpty()) {
                    pm.setDailyChallengeQuestionsOverride(restored)
                    return Result.success("已加载今日缓存的 ${restored.size} 道 AI 专属新题")
                }
            }
        }

        val weakTopics = pm.mistakes.value.filter { !it.isResolved }.map { it.subject.displayName + ":" + it.textbookSource }.distinct()
        val genRes = aiTutorService.generateDailyChallengeQuestions(gradeNum, weakTopics)
        return genRes.map { questions ->
            val json = aiTutorService.serializeQuestionsToJson(questions)
            dao.upsert(DailyCacheEntity(cacheKey, json, "AI-${gradeNum}年级", System.currentTimeMillis()))
            pm.setDailyChallengeQuestionsOverride(questions)
            "🤖 已为 ${gradeNum} 年级生成 ${questions.size} 道今日全新 AI 挑战题！"
        }
    }
}
