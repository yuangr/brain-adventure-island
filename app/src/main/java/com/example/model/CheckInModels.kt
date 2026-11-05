package com.example.model

enum class RewardType {
    COINS,
    DIAMONDS,
    EXP,
    EXCLUSIVE_PROP,
    EXCLUSIVE_HAT
}

data class DailyReward(
    val dayNumber: Int, // 1..7
    val title: String,
    val rewardType: RewardType,
    val amount: Int,
    val iconEmoji: String,
    val description: String,
    val exclusiveItemName: String? = null
)

data class CheckInState(
    val currentStreak: Int, // 1..7
    val hasCheckedInToday: Boolean,
    val lastCheckInDate: String?, // yyyy-MM-dd
    val totalCheckInDays: Int,
    val currentCycleDay: Int // 1..7
)

data class CheckInClaimResult(
    val dayClaimed: Int,
    val reward: DailyReward,
    val streakCount: Int
)

object CheckInRewards {
    val sevenDayRewards = listOf(
        DailyReward(
            dayNumber = 1,
            title = "启程礼包",
            rewardType = RewardType.COINS,
            amount = 60,
            iconEmoji = "🪙",
            description = "金币 +60"
        ),
        DailyReward(
            dayNumber = 2,
            title = "智慧之星",
            rewardType = RewardType.DIAMONDS,
            amount = 6,
            iconEmoji = "💎",
            description = "钻石 +6"
        ),
        DailyReward(
            dayNumber = 3,
            title = "锦囊助力",
            rewardType = RewardType.COINS,
            amount = 100,
            iconEmoji = "💡",
            description = "金币 +100"
        ),
        DailyReward(
            dayNumber = 4,
            title = "伙伴加餐",
            rewardType = RewardType.EXP,
            amount = 80,
            iconEmoji = "🐾",
            description = "萌宠经验 +80"
        ),
        DailyReward(
            dayNumber = 5,
            title = "学霸补给",
            rewardType = RewardType.DIAMONDS,
            amount = 12,
            iconEmoji = "💎",
            description = "钻石 +12 & 金币 +80"
        ),
        DailyReward(
            dayNumber = 6,
            title = "限定道具",
            rewardType = RewardType.EXCLUSIVE_PROP,
            amount = 1,
            iconEmoji = "🧭",
            description = "萌宠道具【探险小指南针】",
            exclusiveItemName = "探险小指南针"
        ),
        DailyReward(
            dayNumber = 7,
            title = "七日终极冠",
            rewardType = RewardType.EXCLUSIVE_HAT,
            amount = 1,
            iconEmoji = "👑",
            description = "限定装扮【七日之星闪耀状元冠】",
            exclusiveItemName = "七日之星闪耀状元冠"
        )
    )
}
