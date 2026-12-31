package com.example.languagebridge.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import com.example.languagebridge.data.Language

class ConversationDrafts(private val savedState: SavedStateHandle) {
    private var russian by mutableStateOf(savedState.get<String>("draft_ru").orEmpty())
    private var armenian by mutableStateOf(savedState.get<String>("draft_hy").orEmpty())

    fun textFor(language: Language): String = when (language) {
        Language.RUSSIAN -> russian
        Language.ARMENIAN -> armenian
    }

    fun update(language: Language, text: String) {
        when (language) {
            Language.RUSSIAN -> {
                russian = text
                savedState["draft_ru"] = text
            }
            Language.ARMENIAN -> {
                armenian = text
                savedState["draft_hy"] = text
            }
        }
    }

    fun clearIfUnchanged(language: Language, sent: String) {
        if (textFor(language) == sent) update(language, "")
    }
}
