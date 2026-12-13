
package com.example.languagebridge.ui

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

class TranslatorViewModel(
    private val speechRecognition: SpeechRecognitionService,
    private val speechSynthesis: SpeechSynthesisService,
    private val textTranslation: TextTranslationService,
) : ViewModel() {

    val conversation = mutableStateListOf<ConversationTurn>()

    var isBusy by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var autoSpeakEnabled by mutableStateOf(true)
        private set
    private var startJob: Job? = null
    private var activeLanguage: Language? = null

    fun clearConversation() {
        if (isBusy) return

        conversation.clear()
        errorMessage = null
    }

    fun updateAutoSpeakEnabled(enabled: Boolean) {
        autoSpeakEnabled = enabled
    }
    fun startListening(sourceLanguage: Language): Boolean {
        if (isBusy) return false

        errorMessage = null
        isBusy = true
        activeLanguage = sourceLanguage

        startJob = viewModelScope.launch {
            try {
                speechRecognition.startListening(
                    sourceLang = sourceLanguage.speechLocale,
                    targetLangShort = sourceLanguage.other().translationCode,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Ошибка запуска микрофона: ${e.message}"

                if (activeLanguage == sourceLanguage) {
                    activeLanguage = null
                    isBusy = false
                }
            }
        }
        return true
    }

    fun stopListening(sourceLanguage: Language) {
        if (activeLanguage != sourceLanguage) return

        activeLanguage = null
        val targetLanguage = sourceLanguage.other()

        viewModelScope.launch {
            try {
                startJob?.join()

                val outcome = speechRecognition.stopListening()
                    ?: return@launch

                when (outcome) {
                    is TranslationOutcome.Success -> {
                        conversation.add(
                            createTurn(sourceLanguage, outcome)
                        )

                        if (autoSpeakEnabled) {
                            try {
                                speechSynthesis.speak(
                                    outcome.translatedText,
                                    targetLanguage.voiceName
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                errorMessage = "Ошибка озвучки: ${e.message}"
                            }
                        }
                    }

                    is TranslationOutcome.Error -> {
                        errorMessage = outcome.message
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Ошибка обработки речи: ${e.message}"
            } finally {
                startJob = null
                isBusy = false
            }
        }
    }

    fun translateTyped(sourceLanguage: Language, text: String): Boolean {
        if (text.isBlank() || isBusy) return false

        errorMessage = null
        isBusy = true

        val targetLanguage = sourceLanguage.other()

        viewModelScope.launch {
            try {
                when (
                    val outcome = textTranslation.translateText(
                        text = text,
                        sourceLangShort = sourceLanguage.translationCode,
                        targetLangShort = targetLanguage.translationCode,
                    )
                ) {
                    is TranslationOutcome.Success -> {
                        conversation.add(
                            createTurn(sourceLanguage, outcome)
                        )

                        if (autoSpeakEnabled) {
                            try {
                                speechSynthesis.speak(
                                    outcome.translatedText,
                                    targetLanguage.voiceName
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                errorMessage = "Ошибка озвучки: ${e.message}"
                            }
                        }
                    }

                    is TranslationOutcome.Error -> {
                        errorMessage = outcome.message
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Ошибка перевода: ${e.message}"
            } finally {
                isBusy = false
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

        val text = if (language == Language.ARMENIAN) {
            turn.armenianText
        } else {
            turn.russianText
        }

        if (text.isBlank()) return

        errorMessage = null
        isBusy = true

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
                errorMessage = "Ошибка озвучки: ${e.message}"
            } finally {
                isBusy = false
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
}
