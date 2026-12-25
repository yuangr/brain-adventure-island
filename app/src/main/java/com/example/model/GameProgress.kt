package com.example.model

enum class CurrencyType {
    COINS,
    DIAMONDS
}

enum class PowerUpType(
    val id: String,
    val displayName: String,
    val iconEmoji: String,
    val diamondPrice: Int,
    val description: String
) {
    TIME_EXTEND("powerup_time", "加时沙漏", "⏳", 3, "当前题目倒计时立即 +15 秒"),
    SHIELD("powerup_shield", "学霸护盾", "🛡️", 5, "抵消一次答错惩罚，保住连胜并可重选"),
    DOUBLE_REWARD("powerup_double", "双倍奖励卡", "✨", 4, "本关通关金币与萌宠经验翻倍")
}

data class ChildProfile(
    val id: String,
    val name: String,
    val avatarEmoji: String,
    val gradeNumber: Int
)

data class ParentSettings(
    val eyeCareMinutes: Int = 20,
    val dailyLimitMinutes: Int = 60,
    val autoExpandQuestionBank: Boolean = true
)

enum class MascotSpecies(
    val mascotName: String,
    val title: String,
    val avatarEmoji: String,
    val specialty: String,
    val perkSubject: Subject,
    val perkDescription: String
) {
    RABBIT(
        "聪聪兔",
        "语文大状元",
        "🐰",
        "擅长古诗词背诵与成语运用",
        Subject.CHINESE,
        "语文闯关经验 +20%"
    ),
    FAWN(
        "闪电鹿",
        "数学神算手",
        "🦌",
        "擅长快速心算与空间几何",
        Subject.MATH,
        "数学闯关金币 +20%"
    ),
    KITTY(
        "妙妙喵",
        "英语小探险家",
        "🐱",
        "擅长日常口语交流与单词联想",
        Subject.ENGLISH,
        "英语闯关自动免费开启第1层锦囊"
    )
}

data class Mascot(
    val species: MascotSpecies = MascotSpecies.RABBIT,
    val level: Int = 1,
    val exp: Int = 0,
    val maxExp: Int = 100,
    val equippedHat: String? = "状元帽",
    val equippedProp: String? = "羽毛笔",
    val equippedAura: String? = null,
    val moodScore: Int = 100
) {
    val levelTitle: String
        get() = when (level) {
            1 -> "萌新学徒"
            2 -> "求知少年"
            3 -> "闯关达人"
            4 -> "博学博士"
            else -> "大满贯学霸"
        }
}

data class PetShopItem(
    val id: String,
    val name: String,
    val category: String, // "帽子", "配饰", "道具", "光环", "披风"
    val iconEmoji: String,
    val price: Int,
    val description: String,
    val isOwned: Boolean = false,
    val isRare: Boolean = false,
    val exclusiveTag: String? = null,
    val currencyType: CurrencyType = CurrencyType.COINS
)

data class StageInfo(
    val grade: Int,
    val subject: Subject,
    val levelNumber: Int,
    val title: String,
    val description: String,
    val isUnlocked: Boolean,
    val stars: Int, // 0..3
    val bestScore: Int = 0
)

enum class BadgeTier(
    val displayName: String,
    val primaryColor: androidx.compose.ui.graphics.Color,
    val secondaryColor: androidx.compose.ui.graphics.Color,
    val badgeIconTag: String
) {
    BRONZE("铜牌勋章", androidx.compose.ui.graphics.Color(0xFFCD7F32), androidx.compose.ui.graphics.Color(0xFF8D6E63), "🥉"),
    SILVER("银牌勋章", androidx.compose.ui.graphics.Color(0xFFC0C0C0), androidx.compose.ui.graphics.Color(0xFF78909C), "🥈"),
    GOLD("金牌勋章", androidx.compose.ui.graphics.Color(0xFFFFD700), androidx.compose.ui.graphics.Color(0xFFFF8F00), "🥇"),
    DIAMOND("钻石勋章", androidx.compose.ui.graphics.Color(0xFF00E5FF), androidx.compose.ui.graphics.Color(0xFF0288D1), "💎")
}

enum class AchievementCategory(val displayName: String, val iconEmoji: String) {
    ALL("全部", "🌟"),
    STREAK("连击进阶", "⚡"),
    SUBJECT("学科通关", "🎓"),
    STAGES("关卡荣耀", "⭐"),
    WISDOM("勤学智慧", "💡"),
    COMPANION("萌宠伴读", "🐾")
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val current: Int,
    val target: Int,
    val isUnlocked: Boolean,
    val rewardCoins: Int,
    val rewardDiamonds: Int = 0,
    val tier: BadgeTier = BadgeTier.GOLD,
    val category: AchievementCategory = AchievementCategory.STAGES,
    val unlockedDate: String? = null,
    val flavorQuote: String = ""
)

data class MistakeItem(
    val questionId: String,
    val questionText: String,
    val textbookSource: String,
    val studentWrongAnswer: String,
    val correctAnswer: String,
    val explanation: String,
    val timestamp: Long,
    val isResolved: Boolean = false,
    val subject: Subject = Subject.CHINESE,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val isMultipleChoice: Boolean = false,
    val correctOptionIndices: List<Int> = listOf(correctOptionIndex),
    val wrongCount: Int = 1,
    val reviewStage: Int = 0, // 0=新错题, 1=1天后, 2=3天后, 3=7天后, 4=彻底掌握
    val nextReviewAt: Long = timestamp
)
