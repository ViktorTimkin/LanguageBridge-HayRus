package com.example.languagebridge.data

data class ConversationTurn(
    val russianText: String,
    val armenianText: String,
    val armenianTranscription: String? = null
) {
    val russianTranscription: String by lazy {
        RussianTransliterator.transliterate(russianText)
    }

    fun textFor(language: Language): String {
        return when (language) {
            Language.RUSSIAN -> russianText
            Language.ARMENIAN -> armenianText
        }
    }

    fun transcriptionFor(language: Language): String? {
        return when (language) {
            Language.RUSSIAN -> russianTranscription
            Language.ARMENIAN -> armenianTranscription
        }
    }
}