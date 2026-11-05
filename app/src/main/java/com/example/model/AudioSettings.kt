package com.example.model

data class AudioSettings(
    val sfxEnabled: Boolean = true,
    val sfxVolume: Float = 0.8f,
    val bgmEnabled: Boolean = true,
    val bgmVolume: Float = 0.5f,
    val vibrationEnabled: Boolean = true
)
