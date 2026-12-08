package com.example.model

enum class BgmTrack(
    val id: String,
    val displayName: String,
    val emoji: String,
    val moodDesc: String,
    val bpm: Int
) {
    SUNNY_ISLAND("sunny_island", "阳光海岛", "🏝️", "明快轻盈的马林巴与清脆和弦，活力闯关", 118),
    STARRY_STUDY("starry_study", "星空伴读", "🌙", "温柔八音盒与温暖垫音，专注思考", 86),
    FOREST_ADVENTURE("forest_adventure", "森林探险", "🌲", "欢快拨弦与跳动低音，趣味探索", 126),
    CLASSICAL_STUDY("classical_study", "书院雅韵", "🎋", "古风五声清雅竹笛旋律，诗词国学", 96),
    ARCADE_BLITZ("arcade_blitz", "闪电冲刺", "⚡", "动感电子芯片风节奏，适合口算闪电战", 142);

    companion object {
        fun fromId(id: String?): BgmTrack = entries.find { it.id == id } ?: SUNNY_ISLAND
    }
}

data class AudioSettings(
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.8f,
    val bgmEnabled: Boolean = true,
    val bgmVolume: Float = 0.5f,
    val vibrationEnabled: Boolean = true,
    val bgmTrackId: String = BgmTrack.SUNNY_ISLAND.id,
    val ttsEnabled: Boolean = true
)
