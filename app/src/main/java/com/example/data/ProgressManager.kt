package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.db.MistakeDao
import com.example.data.db.toEntity
import com.example.model.AchievementBadge
import com.example.model.AudioSettings
import com.example.model.BadgeTier
import com.example.model.BgmTrack
import com.example.model.CheckInClaimResult
import com.example.model.CheckInRewards
import com.example.model.CheckInState
import com.example.model.ChildProfile
import com.example.model.CurrencyType
import com.example.model.DailyChallengeRewardResult
import com.example.model.DailyChallengeTask
import com.example.model.Grade
import com.example.model.Mascot
import com.example.model.MascotSpecies
import com.example.model.MistakeItem
import com.example.model.OverallLearningStats
import com.example.model.ParentSettings
import com.example.model.PetShopItem
import com.example.model.PowerUpType
import com.example.model.Question
import com.example.model.RareDressUpRewards
import com.example.model.RewardType
import com.example.model.Subject
import com.example.model.SubjectStats
import com.example.model.AchievementCategory
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

class ProgressManager(
    context: Context,
    prefsName: String = "quest_learning_prefs",
    private val mistakeDao: MistakeDao? = null,
    private val profileId: String = "default"
) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val defaultOwnedShopItems = setOf("item_hat_1", "item_prop_1")

    private val _progressVersion = MutableStateFlow(0)
    val progressVersion: StateFlow<Int> = _progressVersion.asStateFlow()

    private fun bumpProgressVersion() {
        _progressVersion.value += 1
    }

    private val _coins = MutableStateFlow(prefs.getInt("coins", 150))
    val coins: StateFlow<Int> = _coins.asStateFlow()

    private val _diamonds = MutableStateFlow(prefs.getInt("diamonds", 12))
    val diamonds: StateFlow<Int> = _diamonds.asStateFlow()

    private val _consecutiveCorrectStreak = MutableStateFlow(0)
    val consecutiveCorrectStreak: StateFlow<Int> = _consecutiveCorrectStreak.asStateFlow()

    private val _maxStreak = MutableStateFlow(prefs.getInt("max_correct_streak", 0))
    val maxStreak: StateFlow<Int> = _maxStreak.asStateFlow()

    private val _newlyUnlockedBadge = MutableStateFlow<AchievementBadge?>(null)
    val newlyUnlockedBadge: StateFlow<AchievementBadge?> = _newlyUnlockedBadge.asStateFlow()

    private val pendingBadgeQueue = ArrayDeque<AchievementBadge>()

    private val _audioSettings = MutableStateFlow(loadAudioSettings())
    val audioSettings: StateFlow<AudioSettings> = _audioSettings.asStateFlow()

    private val _checkInState = MutableStateFlow(loadCheckInState())
    val checkInState: StateFlow<CheckInState> = _checkInState.asStateFlow()

    private val _currentGrade = MutableStateFlow(
        Grade.entries.find { it.gradeNumber == prefs.getInt("selected_grade", 1) } ?: Grade.GRADE_1
    )
    val currentGrade: StateFlow<Grade> = _currentGrade.asStateFlow()

    private val _currentSubject = MutableStateFlow(
        Subject.entries.find { it.name == prefs.getString("selected_subject", Subject.CHINESE.name) } ?: Subject.CHINESE
    )
    val currentSubject: StateFlow<Subject> = _currentSubject.asStateFlow()

    private val _mascot = MutableStateFlow(loadMascot())
    val mascot: StateFlow<Mascot> = _mascot.asStateFlow()

    private val _badges = MutableStateFlow(loadBadges())
    val badges: StateFlow<List<AchievementBadge>> = _badges.asStateFlow()

    private val _mistakes = MutableStateFlow(loadMistakes())
    val mistakes: StateFlow<List<MistakeItem>> = _mistakes.asStateFlow()

    private val _shopItems = MutableStateFlow(loadShopItems())
    val shopItems: StateFlow<List<PetShopItem>> = _shopItems.asStateFlow()

    private val _dailyChallengeTask = MutableStateFlow(loadDailyChallengeTask())
    val dailyChallengeTask: StateFlow<DailyChallengeTask> = _dailyChallengeTask.asStateFlow()

    private val _powerUpCounts = MutableStateFlow(loadPowerUpCounts())
    val powerUpCounts: StateFlow<Map<PowerUpType, Int>> = _powerUpCounts.asStateFlow()

    private val _mathBlitzBestScore = MutableStateFlow(prefs.getInt("math_blitz_best_score", 0))
    val mathBlitzBestScore: StateFlow<Int> = _mathBlitzBestScore.asStateFlow()

    fun dismissNewlyUnlockedBadge() {
        if (pendingBadgeQueue.isNotEmpty()) {
            _newlyUnlockedBadge.value = pendingBadgeQueue.removeFirst()
        } else {
            _newlyUnlockedBadge.value = null
        }
    }

    fun recordAnswerResult(isCorrect: Boolean) {
        if (isCorrect) {
            val current = _consecutiveCorrectStreak.value + 1
            _consecutiveCorrectStreak.value = current
            if (current > _maxStreak.value) {
                _maxStreak.value = current
                prefs.edit().putInt("max_correct_streak", current).apply()
            }
        } else {
            _consecutiveCorrectStreak.value = 0
        }
        checkAndUnlockAchievements()
    }

    fun selectGrade(grade: Grade) {
        prefs.edit().putInt("selected_grade", grade.gradeNumber).apply()
        _currentGrade.value = grade
        _dailyChallengeTask.value = loadDailyChallengeTask()
        _badges.value = loadBadges()
    }

    fun selectSubject(subject: Subject) {
        prefs.edit().putString("selected_subject", subject.name).apply()
        _currentSubject.value = subject
    }

    fun getStageStars(grade: Int, subject: Subject, levelNumber: Int): Int {
        return prefs.getInt("stars_${grade}_${subject.name}_$levelNumber", 0)
    }

    fun isStageUnlocked(grade: Int, subject: Subject, levelNumber: Int): Boolean {
        if (levelNumber == 1) return true
        val prevStars = getStageStars(grade, subject, levelNumber - 1)
        return prevStars > 0 || prefs.getBoolean("unlocked_${grade}_${subject.name}_$levelNumber", false)
    }

    fun saveStageResult(grade: Int, subject: Subject, levelNumber: Int, starsEarned: Int, coinsEarned: Int, expEarned: Int) {
        if (starsEarned > 0) {
            val oldStars = getStageStars(grade, subject, levelNumber)
            val editor = prefs.edit()
            if (starsEarned > oldStars) {
                editor.putInt("stars_${grade}_${subject.name}_$levelNumber", starsEarned)
            }
            if (levelNumber < 5) {
                editor.putBoolean("unlocked_${grade}_${subject.name}_${levelNumber + 1}", true)
            }
            editor.apply()
            updateBadgeProgress("stage_clear", 1)
            if (starsEarned == 3) {
                updateBadgeProgress("three_stars", 1)
            }
        }

        if (coinsEarned > 0) {
            addCoins(coinsEarned)
        }
        if (expEarned > 0) {
            addMascotExp(expEarned)
        }
        checkAndUnlockAchievements()
        bumpProgressVersion()
    }

    fun getLearningStats(grade: Grade = _currentGrade.value): OverallLearningStats {
        val gradeNum = grade.gradeNumber
        val subjects = listOf(Subject.CHINESE, Subject.MATH, Subject.ENGLISH)
        val subjectStatsList = mutableListOf<SubjectStats>()

        var totalCleared = 0
        var totalStars = 0
        var threeStars = 0
        var twoStars = 0
        var oneStar = 0
        val totalStagesPerGrade = subjects.size * 5 // 15 stages per grade

        subjects.forEach { subject ->
            var subCleared = 0
            var subStars = 0
            for (level in 1..5) {
                val stars = getStageStars(gradeNum, subject, level)
                if (stars > 0) {
                    subCleared++
                    subStars += stars
                    totalStars += stars
                    when (stars) {
                        3 -> threeStars++
                        2 -> twoStars++
                        1 -> oneStar++
                    }
                }
            }
            totalCleared += subCleared
            val passRate = (subCleared.toFloat() / 5f) * 100f
            subjectStatsList.add(
                SubjectStats(
                    subject = subject,
                    totalStages = 5,
                    clearedStages = subCleared,
                    totalStars = subStars,
                    maxStars = 15,
                    passRatePercentage = passRate
                )
            )
        }

        val overallPassRate = if (totalStagesPerGrade > 0) {
            (totalCleared.toFloat() / totalStagesPerGrade.toFloat()) * 100f
        } else 0f

        val totalMistakes = _mistakes.value.size
        val resolvedMistakes = _mistakes.value.count { it.isResolved }
        val mistakeMasteryRate = if (totalMistakes > 0) {
            (resolvedMistakes.toFloat() / totalMistakes.toFloat()) * 100f
        } else 100f

        val hintCount = prefs.getInt("badge_use_hint", 0)

        val scholarTitle = when {
            overallPassRate >= 80f -> "学贯三科 · 大状元 👑"
            overallPassRate >= 50f -> "博学多才 · 小达人 🌟"
            overallPassRate >= 20f -> "勤学好问 · 进阶者 🚀"
            else -> "书海探索 · 萌新秀 🌱"
        }

        val mascotAdvice = when {
            overallPassRate >= 80f -> "太厉害了！你的关卡通过率超过80%，各科表现极其优异，即将登顶状元宝座！"
            overallPassRate >= 50f -> "很棒的答题势头！遇到难题记得善用【💡智慧锦囊】的3层提示，冲刺全部三星！"
            overallPassRate >= 20f -> "已经迈出了坚实的脚步！多在错题本中复习巩固，你的通过率很快就能翻倍！"
            else -> "新学期新起点！聪聪兔每天陪伴你闯关，从第一关开始慢慢积累吧！"
        }

        return OverallLearningStats(
            grade = grade,
            totalStagesCount = totalStagesPerGrade,
            clearedStagesCount = totalCleared,
            totalStarsEarned = totalStars,
            maxPossibleStars = totalStagesPerGrade * 3,
            threeStarStagesCount = threeStars,
            twoStarStagesCount = twoStars,
            oneStarStagesCount = oneStar,
            overallPassRatePercentage = overallPassRate,
            subjectStats = subjectStatsList,
            totalMistakesRecorded = totalMistakes,
            mistakesResolved = resolvedMistakes,
            mistakeMasteryRatePercentage = mistakeMasteryRate,
            hintUseCount = hintCount,
            scholarTitle = scholarTitle,
            mascotEncouragement = mascotAdvice
        )
    }

    fun addDiamonds(amount: Int) {
        val newAmount = (_diamonds.value + amount).coerceAtLeast(0)
        prefs.edit().putInt("diamonds", newAmount).apply()
        _diamonds.value = newAmount
    }

    fun spendDiamonds(amount: Int): Boolean {
        if (amount <= 0) return true
        if (_diamonds.value >= amount) {
            addDiamonds(-amount)
            return true
        }
        return false
    }

    private fun loadPowerUpCounts(): Map<PowerUpType, Int> {
        return PowerUpType.entries.associateWith { type ->
            prefs.getInt("powerup_${type.id}", 1) // 初始赠送每种道具1个便于体验
        }
    }

    fun buyPowerUp(type: PowerUpType): Boolean {
        if (!spendDiamonds(type.diamondPrice)) return false
        val current = _powerUpCounts.value[type] ?: 0
        val updated = current + 1
        prefs.edit().putInt("powerup_${type.id}", updated).apply()
        _powerUpCounts.value = _powerUpCounts.value + (type to updated)
        return true
    }

    fun consumePowerUp(type: PowerUpType): Boolean {
        val current = _powerUpCounts.value[type] ?: 0
        if (current <= 0) return false
        val updated = current - 1
        prefs.edit().putInt("powerup_${type.id}", updated).apply()
        _powerUpCounts.value = _powerUpCounts.value + (type to updated)
        return true
    }

    fun openDiamondBlindBox(): String? {
        val cost = 8
        if (!spendDiamonds(cost)) return null
        val ownedSet = (prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems).toMutableSet()
        val unownedSpecial = _shopItems.value.filter { !it.isOwned && (it.currencyType == CurrencyType.DIAMONDS || it.isRare) }
        return if (unownedSpecial.isNotEmpty() && Random.nextFloat() < 0.7f) {
            val won = unownedSpecial.random()
            ownedSet.add(won.id)
            prefs.edit().putStringSet("owned_shop_items", ownedSet).apply()
            _shopItems.value = loadShopItems()
            equipItem(won.copy(isOwned = true))
            "🎉 欧气爆棚！开出限定装扮【${won.iconEmoji} ${won.name}】并已穿戴！"
        } else {
            val bonusPowerUp = PowerUpType.entries.random()
            val prevCount = _powerUpCounts.value[bonusPowerUp] ?: 0
            prefs.edit().putInt("powerup_${bonusPowerUp.id}", prevCount + 2).apply()
            _powerUpCounts.value = _powerUpCounts.value + (bonusPowerUp to (prevCount + 2))
            addCoins(80)
            "🎁 惊喜礼盒开启！获得 ${bonusPowerUp.iconEmoji} ${bonusPowerUp.displayName} ×2 与 🪙80 金币！"
        }
    }

    private fun loadAudioSettings(): AudioSettings {
        return AudioSettings(
            sfxEnabled = prefs.getBoolean("audio_sfx_enabled", true),
            sfxVolume = prefs.getFloat("audio_sfx_volume", 0.8f),
            bgmEnabled = prefs.getBoolean("audio_bgm_enabled", true),
            bgmVolume = prefs.getFloat("audio_bgm_volume", 0.5f),
            vibrationEnabled = prefs.getBoolean("audio_vibration_enabled", true),
            bgmTrackId = prefs.getString("audio_bgm_track_id", BgmTrack.SUNNY_ISLAND.id) ?: BgmTrack.SUNNY_ISLAND.id,
            ttsEnabled = prefs.getBoolean("audio_tts_enabled", true)
        )
    }

    fun updateAudioSettings(settings: AudioSettings) {
        prefs.edit()
            .putBoolean("audio_sfx_enabled", settings.sfxEnabled)
            .putFloat("audio_sfx_volume", settings.sfxVolume)
            .putBoolean("audio_bgm_enabled", settings.bgmEnabled)
            .putFloat("audio_bgm_volume", settings.bgmVolume)
            .putBoolean("audio_vibration_enabled", settings.vibrationEnabled)
            .putString("audio_bgm_track_id", BgmTrack.fromId(settings.bgmTrackId).id)
            .putBoolean("audio_tts_enabled", settings.ttsEnabled)
            .apply()
        _audioSettings.value = settings
    }

    fun getTodayDateString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun getYesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }

    private fun loadCheckInState(): CheckInState {
        val today = getTodayDateString()
        val yesterday = getYesterdayDateString()
        val lastDate = prefs.getString("last_checkin_date", null)
        val hasCheckedInToday = (lastDate == today)
        val savedStreak = prefs.getInt("checkin_streak", 0)
        val totalDays = prefs.getInt("total_checkin_days", 0)

        val effectiveStreak = when {
            hasCheckedInToday -> savedStreak.coerceAtLeast(1)
            lastDate == yesterday -> savedStreak
            else -> 0
        }
        val cycleDay = when {
            hasCheckedInToday -> ((effectiveStreak - 1) % 7) + 1
            lastDate == yesterday -> (effectiveStreak % 7) + 1
            else -> 1
        }
        return CheckInState(
            currentStreak = effectiveStreak,
            hasCheckedInToday = hasCheckedInToday,
            lastCheckInDate = lastDate,
            totalCheckInDays = totalDays,
            currentCycleDay = cycleDay
        )
    }

    fun hasCheckedInToday(): Boolean {
        return _checkInState.value.hasCheckedInToday
    }

    fun claimDailyCheckIn(): CheckInClaimResult? {
        val today = getTodayDateString()
        val yesterday = getYesterdayDateString()
        val lastDate = prefs.getString("last_checkin_date", null)

        if (lastDate == today) return null

        val currentStreak = prefs.getInt("checkin_streak", 0)
        val newStreak = if (lastDate == yesterday) currentStreak + 1 else 1

        val dayIndex = ((newStreak - 1) % 7) + 1
        val reward = CheckInRewards.sevenDayRewards.find { it.dayNumber == dayIndex } ?: CheckInRewards.sevenDayRewards[0]

        when (reward.rewardType) {
            RewardType.COINS -> addCoins(reward.amount)
            RewardType.DIAMONDS -> addDiamonds(reward.amount)
            RewardType.EXP -> addMascotExp(reward.amount)
            RewardType.EXCLUSIVE_PROP -> {
                unlockExclusiveItem("item_prop_checkin", "探险小指南针", "道具")
            }
            RewardType.EXCLUSIVE_HAT -> {
                unlockExclusiveItem("item_hat_checkin", "七日之星闪耀状元冠", "帽子")
            }
        }
        if (dayIndex == 5) {
            addCoins(80)
        }

        val newTotal = prefs.getInt("total_checkin_days", 0) + 1
        prefs.edit()
            .putString("last_checkin_date", today)
            .putInt("checkin_streak", newStreak)
            .putInt("total_checkin_days", newTotal)
            .putInt("checkin_cycle_day", dayIndex)
            .apply()

        updateBadgeProgress("daily_checkin", 1)

        val updated = CheckInState(
            currentStreak = newStreak,
            hasCheckedInToday = true,
            lastCheckInDate = today,
            totalCheckInDays = newTotal,
            currentCycleDay = dayIndex
        )
        _checkInState.value = updated
        return CheckInClaimResult(dayIndex, reward, newStreak)
    }

    fun unlockExclusiveItem(id: String, name: String, category: String) {
        val ownedSet = (prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems).toMutableSet()
        ownedSet.add(id)
        prefs.edit().putStringSet("owned_shop_items", ownedSet).apply()
        _shopItems.value = loadShopItems()
        equipItem(PetShopItem(id, name, category, if (category == "帽子") "👑" else "🧭", 0, "【签到限定】", true))
    }

    fun addCoins(amount: Int) {
        val newAmount = (_coins.value + amount).coerceAtLeast(0)
        prefs.edit().putInt("coins", newAmount).apply()
        _coins.value = newAmount
    }

    fun spendCoins(amount: Int): Boolean {
        if (_coins.value >= amount) {
            addCoins(-amount)
            return true
        }
        return false
    }

    fun addMascotExp(expGained: Int) {
        var currentExp = _mascot.value.exp + expGained
        var currentLevel = _mascot.value.level
        var maxExp = _mascot.value.maxExp

        while (currentExp >= maxExp) {
            currentExp -= maxExp
            currentLevel += 1
            maxExp = (maxExp * 1.3).toInt()
            updateBadgeProgress("pet_level", currentLevel)
        }

        val updated = _mascot.value.copy(
            level = currentLevel,
            exp = currentExp,
            maxExp = maxExp
        )
        saveMascot(updated)
    }

    fun feedMascot(): Boolean {
        if (!spendCoins(15)) return false
        val current = _mascot.value
        val newMood = (current.moodScore + 15).coerceAtMost(100)
        saveMascot(current.copy(moodScore = newMood))
        addMascotExp(20)
        return true
    }

    fun petMascot(): Int {
        val current = _mascot.value
        val newMood = (current.moodScore + 5).coerceAtMost(100)
        saveMascot(current.copy(moodScore = newMood))
        return newMood
    }

    fun switchMascot(species: MascotSpecies) {
        val updated = _mascot.value.copy(species = species)
        saveMascot(updated)
    }

    fun equipItem(item: PetShopItem) {
        val current = _mascot.value
        val updated = when (item.category) {
            "帽子", "头饰" -> current.copy(equippedHat = item.name)
            "道具" -> current.copy(equippedProp = item.name)
            "光环", "披风", "配饰" -> current.copy(equippedAura = item.name)
            else -> current.copy(equippedProp = item.name)
        }
        saveMascot(updated)
    }

    private fun saveMascot(m: Mascot) {
        prefs.edit()
            .putString("mascot_species", m.species.name)
            .putInt("mascot_level", m.level)
            .putInt("mascot_exp", m.exp)
            .putInt("mascot_max_exp", m.maxExp)
            .putString("mascot_hat", m.equippedHat ?: "")
            .putString("mascot_prop", m.equippedProp ?: "")
            .putString("mascot_aura", m.equippedAura ?: "")
            .putInt("mascot_mood", m.moodScore)
            .apply()
        _mascot.value = m
    }

    private fun loadMascot(): Mascot {
        val speciesStr = prefs.getString("mascot_species", MascotSpecies.RABBIT.name) ?: MascotSpecies.RABBIT.name
        val species = try { MascotSpecies.valueOf(speciesStr) } catch (_: Exception) { MascotSpecies.RABBIT }
        return Mascot(
            species = species,
            level = prefs.getInt("mascot_level", 1),
            exp = prefs.getInt("mascot_exp", 20),
            maxExp = prefs.getInt("mascot_max_exp", 100),
            equippedHat = prefs.getString("mascot_hat", "状元帽")?.ifEmpty { null },
            equippedProp = prefs.getString("mascot_prop", "羽毛笔")?.ifEmpty { null },
            equippedAura = prefs.getString("mascot_aura", null)?.ifEmpty { null },
            moodScore = prefs.getInt("mascot_mood", 85).coerceIn(0, 100)
        )
    }

    fun recordMistake(item: MistakeItem) {
        val now = System.currentTimeMillis()
        val current = _mistakes.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.questionId == item.questionId }
        val savedItem = if (existingIdx >= 0) {
            val prev = current.removeAt(existingIdx)
            item.copy(
                timestamp = now,
                isResolved = false,
                wrongCount = prev.wrongCount + 1,
                reviewStage = 0,
                nextReviewAt = now
            )
        } else {
            item.copy(
                timestamp = if (item.timestamp > 0) item.timestamp else now,
                reviewStage = 0,
                nextReviewAt = now
            )
        }
        current.add(0, savedItem)
        saveMistakes(current)
        mistakeDao?.let { dao ->
            ioScope.launch {
                try { dao.upsertMistake(savedItem.toEntity(profileId)) } catch (_: Exception) {}
            }
        }
        bumpProgressVersion()
    }

    fun resolveMistake(questionId: String) {
        val now = System.currentTimeMillis()
        val dayMs = 24L * 60L * 60L * 1000L
        var updatedItem: MistakeItem? = null
        val current = _mistakes.value.map {
            if (it.questionId == questionId) {
                val nextStage = (it.reviewStage + 1).coerceAtMost(4)
                val intervalDays = when (nextStage) {
                    1 -> 1L
                    2 -> 3L
                    3 -> 7L
                    else -> 30L
                }
                val nextItem = it.copy(
                    isResolved = true,
                    reviewStage = nextStage,
                    nextReviewAt = now + intervalDays * dayMs
                )
                updatedItem = nextItem
                nextItem
            } else it
        }
        saveMistakes(current)
        updatedItem?.let { item ->
            mistakeDao?.let { dao ->
                ioScope.launch {
                    try { dao.upsertMistake(item.toEntity(profileId)) } catch (_: Exception) {}
                }
            }
        }
        bumpProgressVersion()
    }

    fun getDueMistakesCount(nowMs: Long = System.currentTimeMillis()): Int {
        return _mistakes.value.count { !it.isResolved || (it.reviewStage in 1..3 && it.nextReviewAt <= nowMs) }
    }

    private fun saveMistakes(list: List<MistakeItem>) {
        val array = JSONArray()
        list.forEach {
            val obj = JSONObject().apply {
                put("questionId", it.questionId)
                put("questionText", it.questionText)
                put("textbookSource", it.textbookSource)
                put("studentWrongAnswer", it.studentWrongAnswer)
                put("correctAnswer", it.correctAnswer)
                put("explanation", it.explanation)
                put("timestamp", it.timestamp)
                put("isResolved", it.isResolved)
                put("subject", it.subject.name)
                val optArr = JSONArray()
                it.options.forEach { opt -> optArr.put(opt) }
                put("options", optArr)
                put("correctOptionIndex", it.correctOptionIndex)
                put("isMultipleChoice", it.isMultipleChoice)
                val correctIdxArr = JSONArray()
                it.correctOptionIndices.forEach { idx -> correctIdxArr.put(idx) }
                put("correctOptionIndices", correctIdxArr)
                put("wrongCount", it.wrongCount)
                put("reviewStage", it.reviewStage)
                put("nextReviewAt", it.nextReviewAt)
            }
            array.put(obj)
        }
        prefs.edit().putString("mistakes_json", array.toString()).apply()
        _mistakes.value = list
    }

    private fun loadMistakes(): List<MistakeItem> {
        val json = prefs.getString("mistakes_json", null) ?: return emptyList()
        val list = mutableListOf<MistakeItem>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val subjectStr = obj.optString("subject", Subject.CHINESE.name)
                val subj = try { Subject.valueOf(subjectStr) } catch (_: Exception) { Subject.CHINESE }
                val optArr = obj.optJSONArray("options")
                val optList = mutableListOf<String>()
                if (optArr != null) {
                    for (j in 0 until optArr.length()) {
                        optList.add(optArr.getString(j))
                    }
                }
                val correctOptIdx = obj.optInt("correctOptionIndex", 0)
                val isMulti = obj.optBoolean("isMultipleChoice", false)
                val correctIdxArr = obj.optJSONArray("correctOptionIndices")
                val correctIdxList = mutableListOf<Int>()
                if (correctIdxArr != null) {
                    for (j in 0 until correctIdxArr.length()) {
                        correctIdxList.add(correctIdxArr.getInt(j))
                    }
                }
                val ts = obj.optLong("timestamp")
                list.add(
                    MistakeItem(
                        questionId = obj.optString("questionId"),
                        questionText = obj.optString("questionText"),
                        textbookSource = obj.optString("textbookSource"),
                        studentWrongAnswer = obj.optString("studentWrongAnswer"),
                        correctAnswer = obj.optString("correctAnswer"),
                        explanation = obj.optString("explanation"),
                        timestamp = ts,
                        isResolved = obj.optBoolean("isResolved", false),
                        subject = subj,
                        options = optList,
                        correctOptionIndex = correctOptIdx,
                        isMultipleChoice = isMulti,
                        correctOptionIndices = if (correctIdxList.isNotEmpty()) correctIdxList else listOf(correctOptIdx),
                        wrongCount = obj.optInt("wrongCount", 1),
                        reviewStage = obj.optInt("reviewStage", 0),
                        nextReviewAt = obj.optLong("nextReviewAt", ts)
                    )
                )
            }
        } catch (e: Exception) {
            android.util.Log.w("ProgressManager", "Failed to parse mistakes JSON", e)
        }
        return list
    }

    fun buyShopItem(item: PetShopItem): Boolean {
        if (item.isOwned) return true
        val paid = if (item.currencyType == CurrencyType.DIAMONDS) {
            spendDiamonds(item.price)
        } else {
            spendCoins(item.price)
        }
        if (paid) {
            val ownedSet = (prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems).toMutableSet()
            ownedSet.add(item.id)
            prefs.edit().putStringSet("owned_shop_items", ownedSet).apply()

            val updated = _shopItems.value.map {
                if (it.id == item.id) it.copy(isOwned = true) else it
            }
            _shopItems.value = updated
            equipItem(item)
            return true
        }
        return false
    }

    private fun loadShopItems(): List<PetShopItem> {
        val ownedSet = prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems
        val baseItems = listOf(
            PetShopItem("item_hat_1", "状元帽", "帽子", "🎓", 0, "博学多才的状元标志", isOwned = true),
            PetShopItem("item_hat_2", "魔法巫师帽", "帽子", "🧙", 80, "充满智慧魔法的星芒帽", isOwned = ownedSet.contains("item_hat_2")),
            PetShopItem("item_hat_3", "小博士平顶帽", "帽子", "🎩", 120, "严谨求实的小绅士帽", isOwned = ownedSet.contains("item_hat_3")),
            PetShopItem("item_hat_4", "金色学霸皇冠", "帽子", "👑", 200, "闯关王者的荣耀王冠", isOwned = ownedSet.contains("item_hat_4")),
            PetShopItem("item_prop_1", "羽毛笔", "道具", "🪶", 0, "书写工整的书卷羽毛笔", isOwned = true),
            PetShopItem("item_prop_2", "魔法放大镜", "道具", "🔍", 60, "看穿错题的探秘放大镜", isOwned = ownedSet.contains("item_prop_2")),
            PetShopItem("item_prop_3", "智慧魔杖", "道具", "🪄", 150, "点亮知识灵感的闪亮魔杖", isOwned = ownedSet.contains("item_prop_3")),
            PetShopItem("item_prop_4", "黄金计算尺", "道具", "📐", 180, "数学神童的专属精密尺", isOwned = ownedSet.contains("item_prop_4")),
            PetShopItem("item_prop_checkin", "探险小指南针", "道具", "🧭", 0, "【签到限定】连续签到6天专属荣誉道具", isOwned = ownedSet.contains("item_prop_checkin")),
            PetShopItem("item_hat_checkin", "七日之星闪耀状元冠", "帽子", "👑", 0, "【签到限定】连续签到7天终极荣誉冠", isOwned = ownedSet.contains("item_hat_checkin"))
        )
        val diamondItems = listOf(
            PetShopItem("item_dia_cape", "星辰魔法披风", "披风", "🌌", 12, "【钻石臻选】闪烁银河星光的典藏披风", isOwned = ownedSet.contains("item_dia_cape"), isRare = true, currencyType = CurrencyType.DIAMONDS),
            PetShopItem("item_dia_crown", "王者金羽冠", "帽子", "👑", 15, "【钻石臻选】学霸荣耀象征的金色羽冠", isOwned = ownedSet.contains("item_dia_crown"), isRare = true, currencyType = CurrencyType.DIAMONDS),
            PetShopItem("item_dia_orb", "智慧水晶球", "道具", "🔮", 10, "【钻石臻选】能洞察解题思路的魔法水晶球", isOwned = ownedSet.contains("item_dia_orb"), isRare = true, currencyType = CurrencyType.DIAMONDS)
        )
        val rareItems = RareDressUpRewards.allRareItems.map {
            it.copy(isOwned = ownedSet.contains(it.id))
        }
        return baseItems + diamondItems + rareItems
    }

    fun recordMathBlitzResult(score: Int, correctCount: Int) {
        if (score > _mathBlitzBestScore.value) {
            prefs.edit().putInt("math_blitz_best_score", score).apply()
            _mathBlitzBestScore.value = score
        }
        val coinsEarned = (correctCount * 8).coerceIn(10, 120)
        val expEarned = (correctCount * 5).coerceIn(10, 80)
        addCoins(coinsEarned)
        addMascotExp(expEarned)
        bumpProgressVersion()
    }

    fun recordMatchingGameResult(correctPairs: Int) {
        val coinsEarned = (correctPairs * 10).coerceIn(15, 100)
        val expEarned = (correctPairs * 6).coerceIn(10, 60)
        addCoins(coinsEarned)
        addMascotExp(expEarned)
        bumpProgressVersion()
    }

    fun generateWeeklyReportText(): String {
        val stats = getLearningStats(_currentGrade.value)
        val weakest = stats.subjectStats.minByOrNull { it.clearedStages }?.subject?.displayName ?: "均衡"
        return buildString {
            appendLine("📊 【智趣闯关岛】学情周报（${stats.grade.displayName}）")
            appendLine("• 称号评级：${stats.scholarTitle}")
            appendLine("• 关卡进度：已通关 ${stats.clearedStagesCount}/${stats.totalStagesCount} 关（通过率 ${stats.overallPassRatePercentage.toInt()}%）")
            appendLine("• 累计获星：⭐ ${stats.totalStarsEarned}/${stats.maxPossibleStars}")
            appendLine("• 错题巩固：已掌握 ${stats.mistakesResolved}/${stats.totalMistakesRecorded} 题（巩固率 ${stats.mistakeMasteryRatePercentage.toInt()}%）")
            appendLine("• 口算闪电战最高分：${_mathBlitzBestScore.value} 分 | 最高连对：${_maxStreak.value} 题")
            appendLine("• 建议重点强化学科：$weakest")
        }
    }

    fun setDailyChallengeQuestionsOverride(questions: List<Question>) {
        if (questions.isNotEmpty()) {
            _dailyChallengeTask.value = _dailyChallengeTask.value.copy(questions = questions)
        }
    }

    fun loadDailyChallengeTask(): DailyChallengeTask {
        val today = getTodayDateString()
        val gradeNum = _currentGrade.value.gradeNumber
        val questions = QuestionRepository.getDailyChallengeQuestions(gradeNum, today)
        val isCompleted = prefs.getBoolean("daily_challenge_completed_$today", false)
        val score = prefs.getInt("daily_challenge_score_$today", 0)
        val correctCount = prefs.getInt("daily_challenge_correct_$today", 0)
        val streak = prefs.getInt("daily_challenge_streak", 0)

        val ownedSet = prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems
        val unownedRare = RareDressUpRewards.allRareItems.find { !ownedSet.contains(it.id) }
            ?: RareDressUpRewards.allRareItems[Math.abs(today.hashCode()) % RareDressUpRewards.allRareItems.size]

        return DailyChallengeTask(
            date = today,
            grade = gradeNum,
            questions = questions,
            isCompleted = isCompleted,
            score = score,
            correctCount = correctCount,
            rewardClaimed = isCompleted,
            rewardItem = unownedRare.copy(isOwned = ownedSet.contains(unownedRare.id)),
            streak = streak
        )
    }

    fun completeDailyChallenge(score: Int, correctCount: Int): DailyChallengeRewardResult {
        val today = getTodayDateString()
        val yesterday = getYesterdayDateString()
        val alreadyCompletedToday = prefs.getBoolean("daily_challenge_completed_$today", false)
        val currentStreak = prefs.getInt("daily_challenge_streak", 0)
        val totalQuestions = 6

        if (alreadyCompletedToday) {
            val existingScore = prefs.getInt("daily_challenge_score_$today", 0)
            if (score > existingScore) {
                prefs.edit()
                    .putInt("daily_challenge_score_$today", score)
                    .putInt("daily_challenge_correct_$today", correctCount)
                    .apply()
                _dailyChallengeTask.value = loadDailyChallengeTask()
            }
            val currentTask = _dailyChallengeTask.value
            return DailyChallengeRewardResult(
                score = score,
                correctCount = correctCount,
                totalCount = totalQuestions,
                earnedCoins = 0,
                earnedDiamonds = 0,
                earnedExp = 0,
                rareItem = currentTask.rewardItem,
                streak = currentStreak,
                isNewRareItemUnlocked = false
            )
        }

        val lastDate = prefs.getString("last_daily_challenge_date", null)
        val newStreak = if (lastDate == yesterday) currentStreak + 1 else 1

        val earnedCoins = 150
        val earnedDiamonds = 8
        val earnedExp = 100

        val ownedSet = (prefs.getStringSet("owned_shop_items", defaultOwnedShopItems) ?: defaultOwnedShopItems).toMutableSet()
        val unownedRare = RareDressUpRewards.allRareItems.find { !ownedSet.contains(it.id) }
        val awardedRare = unownedRare ?: RareDressUpRewards.allRareItems[Math.abs(today.hashCode()) % RareDressUpRewards.allRareItems.size]
        val isNewRare = unownedRare != null

        if (isNewRare) {
            ownedSet.add(awardedRare.id)
            prefs.edit().putStringSet("owned_shop_items", ownedSet).apply()
            _shopItems.value = loadShopItems()
            equipItem(awardedRare.copy(isOwned = true))
        }

        addCoins(earnedCoins)
        addDiamonds(earnedDiamonds)
        addMascotExp(earnedExp)

        prefs.edit()
            .putBoolean("daily_challenge_completed_$today", true)
            .putInt("daily_challenge_score_$today", score)
            .putInt("daily_challenge_correct_$today", correctCount)
            .putString("last_daily_challenge_date", today)
            .putInt("daily_challenge_streak", newStreak)
            .apply()

        updateBadgeProgress("daily_challenge", 1)

        _dailyChallengeTask.value = loadDailyChallengeTask()

        return DailyChallengeRewardResult(
            score = score,
            correctCount = correctCount,
            totalCount = totalQuestions,
            earnedCoins = earnedCoins,
            earnedDiamonds = earnedDiamonds,
            earnedExp = earnedExp,
            rareItem = awardedRare.copy(isOwned = true),
            streak = newStreak,
            isNewRareItemUnlocked = isNewRare
        )
    }

    private fun isBadgeUnlocked(id: String): Boolean {
        return prefs.getBoolean("badge_unlocked_$id", false)
    }

    private fun getBadgeUnlockDate(id: String): String? {
        return prefs.getString("badge_unlocked_date_$id", null)
    }

    private fun loadBadges(): List<AchievementBadge> {
        val gradeNum = _currentGrade.value.gradeNumber
        val mathStagesCleared = (1..5).count { getStageStars(gradeNum, Subject.MATH, it) > 0 }
        val chineseStagesCleared = (1..5).count { getStageStars(gradeNum, Subject.CHINESE, it) > 0 }
        val englishStagesCleared = (1..5).count { getStageStars(gradeNum, Subject.ENGLISH, it) > 0 }

        var totalStarsEarned = 0
        var threeStarsCount = 0
        var totalStagesCleared = 0
        for (g in 1..6) {
            for (subj in Subject.entries) {
                for (l in 1..5) {
                    val s = getStageStars(g, subj, l)
                    if (s > 0) {
                        totalStagesCleared++
                        totalStarsEarned += s
                        if (s == 3) threeStarsCount++
                    }
                }
            }
        }

        val hintUseCount = prefs.getInt("badge_use_hint", 0)
        val mistakeReviewCount = prefs.getInt("badge_review_mistake", 0)
        val dailyChallengeCount = prefs.getInt("badge_daily_challenge", 0)
        val checkInStreak = _checkInState.value.currentStreak
        val mascotLvl = _mascot.value.level
        val maxStreakVal = _maxStreak.value

        return listOf(
            // Streak
            AchievementBadge(
                id = "streak_10",
                title = "十全十美",
                description = "在闯关答题中连续答对10道题目",
                iconEmoji = "🏹",
                current = maxStreakVal,
                target = 10,
                isUnlocked = isBadgeUnlocked("streak_10") || maxStreakVal >= 10,
                rewardCoins = 200,
                rewardDiamonds = 5,
                tier = BadgeTier.DIAMOND,
                category = AchievementCategory.STREAK,
                unlockedDate = getBadgeUnlockDate("streak_10"),
                flavorQuote = "百步穿杨，十全十美！思维敏捷无可阻挡！"
            ),
            AchievementBadge(
                id = "streak_5",
                title = "势如破竹",
                description = "在闯关答题中连续答对5道题目",
                iconEmoji = "⚡",
                current = maxStreakVal.coerceAtMost(5),
                target = 5,
                isUnlocked = isBadgeUnlocked("streak_5") || maxStreakVal >= 5,
                rewardCoins = 80,
                rewardDiamonds = 2,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.STREAK,
                unlockedDate = getBadgeUnlockDate("streak_5"),
                flavorQuote = "势如破竹，渐入佳境！连胜势头锐不可当！"
            ),

            // Subject Completion
            AchievementBadge(
                id = "math_master",
                title = "数学小神童",
                description = "通关当前年级所有数学关卡",
                iconEmoji = "🧮",
                current = mathStagesCleared,
                target = 5,
                isUnlocked = isBadgeUnlocked("math_master") || mathStagesCleared >= 5,
                rewardCoins = 160,
                rewardDiamonds = 3,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.SUBJECT,
                unlockedDate = getBadgeUnlockDate("math_master"),
                flavorQuote = "口算速记图形推理样样精通，算无遗策！"
            ),
            AchievementBadge(
                id = "chinese_master",
                title = "诗书大状元",
                description = "通关当前年级所有语文关卡",
                iconEmoji = "📜",
                current = chineseStagesCleared,
                target = 5,
                isUnlocked = isBadgeUnlocked("chinese_master") || chineseStagesCleared >= 5,
                rewardCoins = 160,
                rewardDiamonds = 3,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.SUBJECT,
                unlockedDate = getBadgeUnlockDate("chinese_master"),
                flavorQuote = "腹有诗书气自华，词句篇章尽在笔端！"
            ),
            AchievementBadge(
                id = "english_master",
                title = "双语小百灵",
                description = "通关当前年级所有英语关卡",
                iconEmoji = "🌍",
                current = englishStagesCleared,
                target = 5,
                isUnlocked = isBadgeUnlocked("english_master") || englishStagesCleared >= 5,
                rewardCoins = 160,
                rewardDiamonds = 3,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.SUBJECT,
                unlockedDate = getBadgeUnlockDate("english_master"),
                flavorQuote = "发音纯正口语流利，探索更广阔的大世界！"
            ),

            // Stages & Stars
            AchievementBadge(
                id = "first_clear",
                title = "初出茅庐",
                description = "首次成功通关任意关卡",
                iconEmoji = "🌱",
                current = totalStagesCleared.coerceAtMost(1),
                target = 1,
                isUnlocked = isBadgeUnlocked("first_clear") || isBadgeUnlocked("b1") || totalStagesCleared >= 1,
                rewardCoins = 50,
                rewardDiamonds = 1,
                tier = BadgeTier.BRONZE,
                category = AchievementCategory.STAGES,
                unlockedDate = getBadgeUnlockDate("first_clear") ?: getBadgeUnlockDate("b1"),
                flavorQuote = "千里之行始于足下，开启属于你的状元之旅！"
            ),
            AchievementBadge(
                id = "three_stars_5",
                title = "三星大学霸",
                description = "获得5次三星满分通关评价",
                iconEmoji = "⭐",
                current = threeStarsCount.coerceAtMost(5),
                target = 5,
                isUnlocked = isBadgeUnlocked("three_stars_5") || isBadgeUnlocked("b2") || threeStarsCount >= 5,
                rewardCoins = 100,
                rewardDiamonds = 2,
                tier = BadgeTier.SILVER,
                category = AchievementCategory.STAGES,
                unlockedDate = getBadgeUnlockDate("three_stars_5") ?: getBadgeUnlockDate("b2"),
                flavorQuote = "精益求精追求极致，颗颗金星皆是汗水结晶！"
            ),
            AchievementBadge(
                id = "stars_15",
                title = "满星大赢家",
                description = "累计斩获15颗金色闯关星星",
                iconEmoji = "👑",
                current = totalStarsEarned.coerceAtMost(15),
                target = 15,
                isUnlocked = isBadgeUnlocked("stars_15") || totalStarsEarned >= 15,
                rewardCoins = 200,
                rewardDiamonds = 5,
                tier = BadgeTier.DIAMOND,
                category = AchievementCategory.STAGES,
                unlockedDate = getBadgeUnlockDate("stars_15"),
                flavorQuote = "满堂群星汇聚耀眼光芒，登顶知识宝座！"
            ),

            // Wisdom & Hints
            AchievementBadge(
                id = "use_hints_3",
                title = "善用锦囊",
                description = "在答题中主动使用提示求助3次",
                iconEmoji = "💡",
                current = hintUseCount.coerceAtMost(3),
                target = 3,
                isUnlocked = isBadgeUnlocked("use_hints_3") || isBadgeUnlocked("b3") || hintUseCount >= 3,
                rewardCoins = 60,
                rewardDiamonds = 1,
                tier = BadgeTier.BRONZE,
                category = AchievementCategory.WISDOM,
                unlockedDate = getBadgeUnlockDate("use_hints_3") ?: getBadgeUnlockDate("b3"),
                flavorQuote = "善于借助外力启发思考，也是一种了不起的智慧！"
            ),
            AchievementBadge(
                id = "mistake_master",
                title = "知错能改",
                description = "在错题本中复习并成功巩固错题",
                iconEmoji = "📖",
                current = mistakeReviewCount.coerceAtMost(1),
                target = 1,
                isUnlocked = isBadgeUnlocked("mistake_master") || isBadgeUnlocked("b5") || mistakeReviewCount >= 1,
                rewardCoins = 80,
                rewardDiamonds = 2,
                tier = BadgeTier.BRONZE,
                category = AchievementCategory.WISDOM,
                unlockedDate = getBadgeUnlockDate("mistake_master") ?: getBadgeUnlockDate("b5"),
                flavorQuote = "错题是最好的老师，查漏补缺才能不断超越！"
            ),

            // Companionship & Check-in
            AchievementBadge(
                id = "pet_level_3",
                title = "萌宠导师",
                description = "陪伴萌宠伙伴升级到3级",
                iconEmoji = "🐾",
                current = mascotLvl.coerceAtMost(3),
                target = 3,
                isUnlocked = isBadgeUnlocked("pet_level_3") || isBadgeUnlocked("b4") || mascotLvl >= 3,
                rewardCoins = 120,
                rewardDiamonds = 3,
                tier = BadgeTier.SILVER,
                category = AchievementCategory.COMPANION,
                unlockedDate = getBadgeUnlockDate("pet_level_3") ?: getBadgeUnlockDate("b4"),
                flavorQuote = "爱心陪伴共同进步，小萌宠是你最棒的书童伙伴！"
            ),
            AchievementBadge(
                id = "checkin_7",
                title = "持之以恒",
                description = "连续登录签到满7天",
                iconEmoji = "📅",
                current = checkInStreak.coerceAtMost(7),
                target = 7,
                isUnlocked = isBadgeUnlocked("checkin_7") || isBadgeUnlocked("b6") || checkInStreak >= 7,
                rewardCoins = 150,
                rewardDiamonds = 5,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.COMPANION,
                unlockedDate = getBadgeUnlockDate("checkin_7") ?: getBadgeUnlockDate("b6"),
                flavorQuote = "滴水穿石绳锯木断，坚持是通向状元的捷径！"
            ),
            AchievementBadge(
                id = "daily_challenge_1",
                title = "全科新星",
                description = "完成1次每日跨学科混合挑战任务",
                iconEmoji = "⚡",
                current = dailyChallengeCount.coerceAtMost(1),
                target = 1,
                isUnlocked = isBadgeUnlocked("daily_challenge_1") || dailyChallengeCount >= 1,
                rewardCoins = 100,
                rewardDiamonds = 2,
                tier = BadgeTier.BRONZE,
                category = AchievementCategory.WISDOM,
                unlockedDate = getBadgeUnlockDate("daily_challenge_1"),
                flavorQuote = "不偏科不退缩，语数英三科融会贯通！"
            ),
            AchievementBadge(
                id = "daily_challenge_3",
                title = "三科通才",
                description = "累计完成3次每日跨学科混合挑战",
                iconEmoji = "🌟",
                current = dailyChallengeCount.coerceAtMost(3),
                target = 3,
                isUnlocked = isBadgeUnlocked("daily_challenge_3") || dailyChallengeCount >= 3,
                rewardCoins = 200,
                rewardDiamonds = 5,
                tier = BadgeTier.GOLD,
                category = AchievementCategory.WISDOM,
                unlockedDate = getBadgeUnlockDate("daily_challenge_3"),
                flavorQuote = "每日勤勉砥砺前行，稀有装扮见证全能荣光！"
            )
        )
    }

    fun checkAndUnlockAchievements() {
        val badgesList = loadBadges()
        for (badge in badgesList) {
            val isAlreadyUnlocked = prefs.getBoolean("badge_unlocked_${badge.id}", false)
            if (!isAlreadyUnlocked && badge.current >= badge.target) {
                val today = getTodayDateString()
                prefs.edit()
                    .putBoolean("badge_unlocked_${badge.id}", true)
                    .putString("badge_unlocked_date_${badge.id}", today)
                    .apply()
                addCoins(badge.rewardCoins)
                if (badge.rewardDiamonds > 0) {
                    addDiamonds(badge.rewardDiamonds)
                }
                val freshUnlocked = badge.copy(isUnlocked = true, unlockedDate = today)
                if (_newlyUnlockedBadge.value == null) {
                    _newlyUnlockedBadge.value = freshUnlocked
                } else {
                    pendingBadgeQueue.addLast(freshUnlocked)
                }
            }
        }
        _badges.value = loadBadges()
    }

    fun updateBadgeProgress(key: String, increment: Int) {
        val currentVal = prefs.getInt("badge_$key", 0) + increment
        prefs.edit().putInt("badge_$key", currentVal).apply()
        checkAndUnlockAchievements()
        bumpProgressVersion()
    }
}
