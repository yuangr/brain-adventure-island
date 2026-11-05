package com.example.model

data class DailyChallengeTask(
    val date: String, // "yyyy-MM-dd"
    val grade: Int,
    val questions: List<Question>,
    val isCompleted: Boolean,
    val score: Int, // 0..100
    val correctCount: Int,
    val rewardClaimed: Boolean,
    val rewardItem: PetShopItem,
    val streak: Int = 0
)

data class DailyChallengeRewardResult(
    val score: Int,
    val correctCount: Int,
    val totalCount: Int,
    val earnedCoins: Int,
    val earnedDiamonds: Int,
    val earnedExp: Int,
    val rareItem: PetShopItem,
    val streak: Int,
    val isNewRareItemUnlocked: Boolean
)

object RareDressUpRewards {
    val allRareItems = listOf(
        PetShopItem(
            id = "item_aura_scholar",
            name = "璀璨智慧光环",
            category = "光环",
            iconEmoji = "💫",
            price = 0,
            description = "【每日挑战限定】凝聚语数英三科灵气的神圣金色光环，专属顶级稀有装扮",
            isOwned = false,
            isRare = true,
            exclusiveTag = "每日挑战专属"
        ),
        PetShopItem(
            id = "item_cape_galaxy",
            name = "星河幻彩斗篷",
            category = "披风",
            iconEmoji = "🌌",
            price = 0,
            description = "【每日挑战限定】汇聚知识星河与微光的梦幻魔法披风，专属顶级稀有装扮",
            isOwned = false,
            isRare = true,
            exclusiveTag = "每日挑战专属"
        ),
        PetShopItem(
            id = "item_scepter_wisdom",
            name = "真理智慧权杖",
            category = "道具",
            iconEmoji = "🪄",
            price = 0,
            description = "【每日挑战限定】象征三科学科融会贯通的大状元宝杖，专属顶级稀有装扮",
            isOwned = false,
            isRare = true,
            exclusiveTag = "每日挑战专属"
        ),
        PetShopItem(
            id = "item_crown_laurel",
            name = "三科全能金桂冠",
            category = "帽子",
            iconEmoji = "🌿",
            price = 0,
            description = "【每日挑战限定】跨学科综合素养全能满分的黄金桂冠，专属顶级稀有装扮",
            isOwned = false,
            isRare = true,
            exclusiveTag = "每日挑战专属"
        ),
        PetShopItem(
            id = "item_badge_star",
            name = "星辰守护徽饰",
            category = "配饰",
            iconEmoji = "✨",
            price = 0,
            description = "【每日挑战限定】每日坚持答题挑战学霸的闪亮勋饰，专属顶级稀有装扮",
            isOwned = false,
            isRare = true,
            exclusiveTag = "每日挑战专属"
        )
    )
}
