package com.example.languagebridge.data

data class ConversationTurn(
    val russianText: String,
    val armenianText: String,
    val armenianTranscription: String? = null
) {
    fun textFor(language: Language): String {
        return when (language) {
            Language.RUSSIAN -> russianText
            Language.ARMENIAN -> armenianText
        }
    }
}