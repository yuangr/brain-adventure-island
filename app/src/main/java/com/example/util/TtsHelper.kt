package com.example.util

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

class TtsHelper(context: Context) {

    @Volatile
    var isEnabled: Boolean = true

    @Volatile
    private var isReady: Boolean = false

    private var tts: TextToSpeech? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isReady = (status == TextToSpeech.SUCCESS)
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    fun speak(rawText: String, isEnglish: Boolean = false) {
        if (!isEnabled || !isReady) return
        val clean = rawText
            .replace(Regex("【.*?】"), " ")
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .replace("( ? )", "空格")
            .replace("（ ？）", "括号")
            .trim()
        if (clean.isEmpty()) return

        try {
            val targetLocale = if (isEnglish) Locale.US else Locale.SIMPLIFIED_CHINESE
            val res = tts?.setLanguage(targetLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            tts?.setSpeechRate(if (isEnglish) 0.9f else 0.95f)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "quest_tts_${System.currentTimeMillis()}")
        } catch (_: Exception) {}
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
            isReady = false
        } catch (_: Exception) {}
    }
}
