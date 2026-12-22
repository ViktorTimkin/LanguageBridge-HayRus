package com.example.languagebridge.data

import android.content.Context
import androidx.core.content.edit

object AppPreferences {
    private const val PREFS_NAME = "hayrus_prefs"
    private const val KEY_TOP_LANGUAGE = "top_language"
    private const val KEY_TEXT_SCALE = "text_scale_index"
    private const val KEY_TOP_ZONE_FLIPPED = "top_zone_flipped"
    val TEXT_SCALES = listOf(1.0f, 1.3f, 1.6f)
    val TEXT_SCALE_LABELS = listOf("Обычный", "Крупный", "Очень крупный")

    private const val KEY_TRANSCRIPTION_ENABLED = "transcription_enabled"
    private const val KEY_RUSSIAN_TRANSCRIPTION_ENABLED = "russian_transcription_enabled"
    private const val KEY_AUTO_SPEAK_ENABLED = "auto_speak_enabled"
    fun saveTopLanguage(context: Context, language: Language) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_TOP_LANGUAGE, language.name)
            }
    }

    fun loadTopLanguage(context: Context): Language {
        val saved = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TOP_LANGUAGE, null)
        return saved
            ?.let { runCatching { Language.valueOf(it) }.getOrNull() }
            ?: Language.ARMENIAN
    }

    fun saveTextScaleIndex(context: Context, index: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putInt(KEY_TEXT_SCALE, index)
            }
    }

    fun loadTextScaleIndex(context: Context): Int {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_TEXT_SCALE, 0)
            .coerceIn(0, TEXT_SCALES.lastIndex)
    }

    fun saveTopZoneFlipped(context: Context, flipped: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_TOP_ZONE_FLIPPED, flipped)
            }
    }

    fun loadTopZoneFlipped(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TOP_ZONE_FLIPPED, true)
    }

    fun saveAutoSpeakEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_AUTO_SPEAK_ENABLED, enabled)
            }
    }

    fun loadAutoSpeakEnabled(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SPEAK_ENABLED, true)
    }

    fun saveTranscriptionEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_TRANSCRIPTION_ENABLED, enabled)
            }
    }

    fun loadTranscriptionEnabled(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TRANSCRIPTION_ENABLED, true)
    }

    fun saveRussianTranscriptionEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_RUSSIAN_TRANSCRIPTION_ENABLED, enabled)
            }
    }

    fun loadRussianTranscriptionEnabled(context: Context): Boolean {
        return context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_RUSSIAN_TRANSCRIPTION_ENABLED, false)
    }
}
