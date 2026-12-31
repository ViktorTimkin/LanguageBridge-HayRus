package com.example.languagebridge.data

import androidx.annotation.StringRes

sealed class TranslationOutcome {
    data class Success(val recognizedText: String, val translatedText: String) : TranslationOutcome()
    data class Error(@param:StringRes @get:StringRes val messageRes: Int) : TranslationOutcome()
}
