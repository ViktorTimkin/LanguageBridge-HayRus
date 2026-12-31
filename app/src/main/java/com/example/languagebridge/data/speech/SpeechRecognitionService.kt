package com.example.languagebridge.data.speech

import com.example.languagebridge.R
import com.example.languagebridge.data.TranslationOutcome
import com.microsoft.cognitiveservices.speech.CancellationReason
import com.microsoft.cognitiveservices.speech.PropertyId
import com.microsoft.cognitiveservices.speech.ResultReason
import com.microsoft.cognitiveservices.speech.audio.AudioConfig
import com.microsoft.cognitiveservices.speech.translation.SpeechTranslationConfig
import com.microsoft.cognitiveservices.speech.translation.TranslationRecognizer
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SpeechRecognitionService(
    private val speechKey: String,
    private val speechRegion: String,
) {
    suspend fun recognize(
        sourceLang: String,
        targetLangShort: String,
        released: CompletableDeferred<Unit>,
        onStarted: () -> Unit,
        onPartialText: (String) -> Unit,
    ): TranslationOutcome = withContext(Dispatchers.IO) {
        val result = RecognitionBuffer()
        var started = false

        try {
            SpeechTranslationConfig.fromSubscription(speechKey, speechRegion).use { config ->
                config.speechRecognitionLanguage = sourceLang
                config.addTargetLanguage(targetLangShort)
                config.setProperty(PropertyId.Speech_SegmentationSilenceTimeoutMs, "700")

                AudioConfig.fromDefaultMicrophoneInput().use { audio ->
                    TranslationRecognizer(config, audio).use { recognizer ->
                        recognizer.recognizing.addEventListener { _, event ->
                            onPartialText(result.preview(event.result.text))
                        }
                        recognizer.recognized.addEventListener { _, event ->
                            val segment = event.result
                            if (segment.reason == ResultReason.TranslatedSpeech) {
                                onPartialText(
                                    result.append(
                                        segment.text,
                                        segment.translations[targetLangShort].orEmpty()
                                    )
                                )
                            }
                        }
                        recognizer.canceled.addEventListener { _, event ->
                            if (event.reason == CancellationReason.Error) {
                                result.fail()
                                released.complete(Unit)
                            }
                        }

                        recognizer.startContinuousRecognitionAsync().get(20, TimeUnit.SECONDS)
                        started = true
                        onStarted()
                        // A quick release during startup must also stop this session.
                        released.await()
                        recognizer.stopContinuousRecognitionAsync().get(20, TimeUnit.SECONDS)
                        result.outcome()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutException) {
            TranslationOutcome.Error(R.string.error_timeout)
        } catch (e: Exception) {
            TranslationOutcome.Error(if (started) R.string.error_stop else R.string.error_start)
        }
    }
}

// The SDK delivers callbacks on worker threads. Each recording owns its own buffer.
internal class RecognitionBuffer {
    private val original = StringBuilder()
    private val translated = StringBuilder()
    private var failed = false
    private var missingTranslation = false

    @Synchronized
    fun preview(partial: String): String =
        listOf(original.toString(), partial.trim()).filter { it.isNotBlank() }.joinToString(" ")

    @Synchronized
    fun append(text: String, translation: String): String {
        if (text.isNotBlank()) {
            if (original.isNotEmpty()) original.append(' ')
            original.append(text.trim())
            if (translation.isBlank()) {
                missingTranslation = true
            } else {
                if (translated.isNotEmpty()) translated.append(' ')
                translated.append(translation.trim())
            }
        }
        return original.toString()
    }

    @Synchronized
    fun fail() {
        failed = true
    }

    @Synchronized
    fun outcome(): TranslationOutcome = when {
        failed -> TranslationOutcome.Error(R.string.error_azure)
        original.isEmpty() -> TranslationOutcome.Error(R.string.error_no_speech)
        missingTranslation -> TranslationOutcome.Error(R.string.error_translate)
        else -> TranslationOutcome.Success(original.toString(), translated.toString())
    }
}
