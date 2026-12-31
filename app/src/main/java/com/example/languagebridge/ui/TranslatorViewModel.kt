package com.example.languagebridge.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.languagebridge.R
import com.example.languagebridge.data.ArmenianTransliterator
import com.example.languagebridge.data.ConversationHistoryStore
import com.example.languagebridge.data.ConversationTurn
import com.example.languagebridge.data.Language
import com.example.languagebridge.data.TranslationOutcome
import com.example.languagebridge.data.speech.SpeechRecognitionService
import com.example.languagebridge.data.speech.SpeechSynthesisService
import com.example.languagebridge.data.translation.TextTranslationService
import com.example.languagebridge.ui.state.ConversationDrafts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

data class LiveSpeech(
    val language: Language,
    val text: String
)

class TranslatorViewModel(
    private val speechRecognition: SpeechRecognitionService,
    private val speechSynthesis: SpeechSynthesisService,
    private val textTranslation: TextTranslationService,
    private val historyStore: ConversationHistoryStore,
    savedState: SavedStateHandle,
) : ViewModel() {

    val drafts = ConversationDrafts(savedState)

    val conversation = mutableStateListOf<ConversationTurn>().apply {
        addAll(historyStore.load())
    }

    var liveSpeech by mutableStateOf<LiveSpeech?>(null)
        private set

    var state by mutableStateOf(TranslatorState.IDLE)
        private set

    val isBusy: Boolean
        get() = state != TranslatorState.IDLE

    var errorMessageRes by mutableStateOf<Int?>(null)
        private set

    var autoSpeakEnabled by mutableStateOf(true)
        private set

    private var releaseSignal: CompletableDeferred<Unit>? = null
    private var activeLanguage: Language? = null

    fun clearConversation() {
        if (isBusy) return

        conversation.clear()
        historyStore.clear()
        errorMessageRes = null
    }

    fun updateAutoSpeakEnabled(enabled: Boolean) {
        autoSpeakEnabled = enabled
    }

    fun startListening(sourceLanguage: Language): Boolean {
        if (isBusy) return false

        errorMessageRes = null
        liveSpeech = null
        state = TranslatorState.STARTING
        activeLanguage = sourceLanguage

        val released = CompletableDeferred<Unit>()
        releaseSignal = released

        viewModelScope.launch {
            try {
                val outcome = speechRecognition.recognize(
                    sourceLang = sourceLanguage.speechLocale,
                    targetLangShort = sourceLanguage.other().translationCode,
                    released = released,
                    onStarted = {
                        viewModelScope.launch {
                            if (releaseSignal === released && !released.isCompleted) {
                                state = TranslatorState.LISTENING
                            }
                        }
                    },
                    onPartialText = { text ->
                        viewModelScope.launch {
                            if (releaseSignal === released && !released.isCompleted) {
                                liveSpeech = LiveSpeech(sourceLanguage, text)
                            }
                        }
                    },
                )
                activeLanguage = null
                releaseSignal = null
                liveSpeech = null
                handleTranslationOutcome(sourceLanguage, outcome)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_speech
            } finally {
                releaseSignal = null
                activeLanguage = null
                liveSpeech = null
                state = TranslatorState.IDLE
            }
        }
        return true
    }

    fun stopListening(sourceLanguage: Language) {
        if (activeLanguage != sourceLanguage) return
        activeLanguage = null
        state = TranslatorState.TRANSLATING
        releaseSignal?.complete(Unit)
    }

    fun stopActiveRecording() {
        activeLanguage?.let { stopListening(it) }
    }

    fun translateTyped(
        sourceLanguage: Language,
        text: String
    ) {
        if (text.isBlank() || isBusy) return

        errorMessageRes = null
        state = TranslatorState.TRANSLATING

        viewModelScope.launch {
            try {
                val outcome = textTranslation.translateText(
                    text = text,
                    sourceLangShort = sourceLanguage.translationCode,
                    targetLangShort = sourceLanguage.other().translationCode,
                )

                handleTranslationOutcome(sourceLanguage, outcome, sentDraft = text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_translate
            } finally {
                state = TranslatorState.IDLE
            }
        }
    }

    fun speakTurn(
        turn: ConversationTurn,
        language: Language,
        slow: Boolean
    ) {
        if (isBusy) return

        val text = turn.textFor(language)

        if (text.isBlank()) return

        errorMessageRes = null
        state = TranslatorState.SPEAKING

        viewModelScope.launch {
            try {
                if (slow) {
                    speechSynthesis.speakSlow(
                        text,
                        language.voiceName,
                        language.speechLocale
                    )
                } else {
                    speechSynthesis.speak(
                        text,
                        language.voiceName
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_speak
            } finally {
                state = TranslatorState.IDLE
            }
        }
    }

    private fun createTurn(
        sourceLanguage: Language,
        outcome: TranslationOutcome.Success
    ): ConversationTurn {

        val russianText =
            if (sourceLanguage == Language.RUSSIAN) {
                outcome.recognizedText
            } else {
                outcome.translatedText
            }

        val armenianText =
            if (sourceLanguage == Language.ARMENIAN) {
                outcome.recognizedText
            } else {
                outcome.translatedText
            }

        return ConversationTurn(
            russianText = russianText,
            armenianText = armenianText,
            armenianTranscription =
                ArmenianTransliterator.transliterate(armenianText),
        )
    }

    private suspend fun handleTranslationOutcome(
        sourceLanguage: Language,
        outcome: TranslationOutcome,
        sentDraft: String? = null,
    ) {
        when (outcome) {
            is TranslationOutcome.Success -> {
                if (outcome.translatedText.isBlank()) {
                    errorMessageRes = R.string.error_translate
                    return
                }
                conversation.add(
                    createTurn(sourceLanguage, outcome)
                )

                historyStore.save(conversation)

                if (sentDraft != null) {
                    drafts.clearIfUnchanged(sourceLanguage, sentDraft)
                }

                if (autoSpeakEnabled) {
                    state = TranslatorState.SPEAKING

                    try {
                        speechSynthesis.speak(
                            outcome.translatedText,
                            sourceLanguage.other().voiceName
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorMessageRes = R.string.error_speak
                    }
                }
            }

            is TranslationOutcome.Error -> {
                errorMessageRes = outcome.messageRes
            }
        }
    }
}
