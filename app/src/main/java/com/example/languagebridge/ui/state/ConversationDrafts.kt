package com.example.languagebridge.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.languagebridge.data.Language

class ConversationDrafts(
    private val russianDraft: MutableState<String>,
    private val armenianDraft: MutableState<String>,
) {
    fun textFor(language: Language): String {
        return stateFor(language).value
    }

    fun update(language: Language, text: String) {
        stateFor(language).value = text
    }

    private fun stateFor(language: Language): MutableState<String> {
        return when (language) {
            Language.RUSSIAN -> russianDraft
            Language.ARMENIAN -> armenianDraft
        }
    }
}

@Composable
fun rememberConversationDrafts(): ConversationDrafts {
    val russianDraft = rememberSaveable {
        mutableStateOf("")
    }

    val armenianDraft = rememberSaveable {
        mutableStateOf("")
    }

    return remember(russianDraft, armenianDraft) {
        ConversationDrafts(
            russianDraft = russianDraft,
            armenianDraft = armenianDraft,
        )
    }
}