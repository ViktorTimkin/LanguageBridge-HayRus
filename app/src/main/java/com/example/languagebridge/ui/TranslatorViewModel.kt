package com.example.languagebridge.ui

import com.example.languagebridge.R

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.languagebridge.data.ArmenianTransliterator
import com.example.languagebridge.data.ConversationTurn
import com.example.languagebridge.data.Language
import com.example.languagebridge.data.TranslationOutcome
import com.example.languagebridge.data.speech.SpeechRecognitionService
import com.example.languagebridge.data.speech.SpeechSynthesisService
import com.example.languagebridge.data.translation.TextTranslationService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.languagebridge.data.ConversationHistoryStore
data class LiveSpeech(
    val language: Language,
    val text: String
)
class TranslatorViewModel(
    private val speechRecognition: SpeechRecognitionService,
    private val speechSynthesis: SpeechSynthesisService,
    private val textTranslation: TextTranslationService,
    private val historyStore: ConversationHistoryStore,
) : ViewModel() {

    val conversation = mutableStateListOf<ConversationTurn>().apply {
        addAll(historyStore.load())
    }

    var liveSpeech by mutableStateOf<LiveSpeech?>(null)
        private set

    private var recognitionSessionId = 0L

    var state by mutableStateOf(TranslatorState.IDLE)
        private set

    val isBusy: Boolean
        get() = state != TranslatorState.IDLE

    var errorMessageRes by mutableStateOf<Int?>(null)
        private set

    var autoSpeakEnabled by mutableStateOf(true)
        private set

    private var startJob: Job? = null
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

        val sessionId = ++recognitionSessionId

        startJob = viewModelScope.launch {
            try {
                speechRecognition.startListening(
                    sourceLang = sourceLanguage.speechLocale,
                    targetLangShort =
                        sourceLanguage.other().translationCode,

                    onPartialText = { text ->
                        viewModelScope.launch {
                            if (
                                sessionId == recognitionSessionId &&
                                activeLanguage == sourceLanguage
                            ) {
                                liveSpeech = LiveSpeech(
                                    language = sourceLanguage,
                                    text = text
                                )
                            }
                        }
                    },
                )

                if (activeLanguage == sourceLanguage) {
                    state = TranslatorState.LISTENING
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_start

                if (activeLanguage == sourceLanguage) {
                    activeLanguage = null
                    liveSpeech = null
                    state = TranslatorState.IDLE
                }
            }
        }

        return true
    }

    fun stopListening(sourceLanguage: Language) {
        if (activeLanguage != sourceLanguage) return

        activeLanguage = null
        state = TranslatorState.TRANSLATING

        viewModelScope.launch {
            try {
                startJob?.join()

                val outcome = speechRecognition.stopListening()
                    ?: return@launch

                liveSpeech = null
                handleTranslationOutcome(sourceLanguage, outcome)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_speech
            } finally {
                liveSpeech = null
                startJob = null
                state = TranslatorState.IDLE
            }
        }
    }

    fun translateTyped(
        sourceLanguage: Language,
        text: String
    ): Boolean {
        if (text.isBlank() || isBusy) return false

        errorMessageRes = null
        state = TranslatorState.TRANSLATING

        viewModelScope.launch {
            try {
                val outcome = textTranslation.translateText(
                    text = text,
                    sourceLangShort = sourceLanguage.translationCode,
                    targetLangShort = sourceLanguage.other().translationCode,
                )

                handleTranslationOutcome(sourceLanguage, outcome)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessageRes = R.string.error_translate
            } finally {
                state = TranslatorState.IDLE
            }
        }

        return true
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
        outcome: TranslationOutcome
    ) {
        when (outcome) {
            is TranslationOutcome.Success -> {
                conversation.add(
                    createTurn(sourceLanguage, outcome)
                )

                historyStore.save(conversation)

                if (autoSpeakEnabled &&
                    outcome.translatedText.isNotBlank()
                ) {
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