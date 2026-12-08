package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTutorService
import com.example.data.ProgressManager
import com.example.data.db.AppDatabase
import com.example.data.db.QuestionDbRepository
import com.example.model.ChildProfile
import com.example.model.ParentSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(application: Application) : AndroidViewModel(application) {

    val appDatabase: AppDatabase = AppDatabase.getDatabase(application)
    val questionDbRepository = QuestionDbRepository(appDatabase.questionDao())
    val aiTutorService = AiTutorService()

    private val metaPrefs = application.getSharedPreferences("quest_profiles_meta", Application.MODE_PRIVATE)

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<ChildProfile>> = _profiles.asStateFlow()

    private val _activeProfile = MutableStateFlow(loadActiveProfile())
    val activeProfile: StateFlow<ChildProfile> = _activeProfile.asStateFlow()

    private val _progressManager = MutableStateFlow(createProgressManagerFor(_activeProfile.value.id))
    val progressManager: StateFlow<ProgressManager> = _progressManager.asStateFlow()

    private val _parentSettings = MutableStateFlow(loadParentSettings())
    val parentSettings: StateFlow<ParentSettings> = _parentSettings.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            AppDatabase.populateDatabase(appDatabase.questionDao())
        }
    }

    private fun createProgressManagerFor(profileId: String): ProgressManager {
        val prefsName = if (profileId == "default") "quest_learning_prefs" else "quest_learning_prefs_$profileId"
        return ProgressManager(getApplication(), prefsName = prefsName, mistakeDao = appDatabase.mistakeDao())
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
}
