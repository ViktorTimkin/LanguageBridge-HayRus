package com.example.languagebridge.data

import androidx.annotation.StringRes

sealed class TranslationOutcome {
    data class Success(val recognizedText: String, val translatedText: String) : TranslationOutcome()
    data class Error(@StringRes val messageRes: Int) : TranslationOutcome()
}
