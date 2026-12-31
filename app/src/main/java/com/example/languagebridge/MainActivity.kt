package com.example.languagebridge

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.languagebridge.data.AppPreferences
import com.example.languagebridge.data.ConversationHistoryStore
import com.example.languagebridge.data.UpdateChecker
import com.example.languagebridge.data.UpdateInfo
import com.example.languagebridge.data.UpdateInstaller
import com.example.languagebridge.data.speech.SpeechRecognitionService
import com.example.languagebridge.data.speech.SpeechSynthesisService
import com.example.languagebridge.data.translation.TextTranslationService
import com.example.languagebridge.ui.TranslatorScreen
import com.example.languagebridge.ui.TranslatorViewModel
import com.example.languagebridge.ui.TranslatorViewModelFactory
import com.example.languagebridge.ui.components.UpdateDialog
import com.example.languagebridge.ui.theme.LanguageBridgeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TranslatorViewModel
    private var micPermissionGranted by mutableStateOf(value = false)
    private var availableUpdate by mutableStateOf<UpdateInfo?>(null)
    private var updateProgress by mutableStateOf<Float?>(null)
    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionGranted = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        micPermissionGranted = hasMicAccess()
        if (!micPermissionGranted && savedInstanceState == null) {
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        val initialTranscriptionEnabled = AppPreferences.loadTranscriptionEnabled(this)
        val initialTopLanguage = AppPreferences.loadTopLanguage(this)
        val initialTextScaleIndex = AppPreferences.loadTextScaleIndex(this)
        val initialTopZoneFlipped = AppPreferences.loadTopZoneFlipped(this)
        val initialAutoSpeakEnabled = AppPreferences.loadAutoSpeakEnabled(this)
        val initialRussianTranscriptionEnabled =
            AppPreferences.loadRussianTranscriptionEnabled(this)
        val speechRecognition = SpeechRecognitionService(
            speechKey = BuildConfig.AZURE_SPEECH_KEY,
            speechRegion = BuildConfig.AZURE_SPEECH_REGION,
        )
        val speechSynthesis = SpeechSynthesisService(
            speechKey = BuildConfig.AZURE_SPEECH_KEY,
            speechRegion = BuildConfig.AZURE_SPEECH_REGION,
        )
        val textTranslation = TextTranslationService(
            translatorKey = BuildConfig.AZURE_TRANSLATOR_KEY,
        )
        viewModel = ViewModelProvider(
            this,
            TranslatorViewModelFactory(
                speechRecognition = speechRecognition,
                speechSynthesis = speechSynthesis,
                textTranslation = textTranslation,
                historyStore = ConversationHistoryStore(applicationContext)
            )
        )[TranslatorViewModel::class.java]

        viewModel.updateAutoSpeakEnabled(initialAutoSpeakEnabled)

        setContent {
            LanguageBridgeTheme {
                TranslatorScreen(
                    viewModel = viewModel,
                    hasMicPermission = micPermissionGranted,
                    onRequestMicPermission = ::requestMicAccess,
                    initialTopLanguage = initialTopLanguage,
                    onTopLanguageChanged = { language ->
                        AppPreferences.saveTopLanguage(
                            this@MainActivity,
                            language
                        )
                    },
                    initialTranscriptionEnabled = initialTranscriptionEnabled,
                    onTranscriptionChanged = { enabled ->
                        AppPreferences.saveTranscriptionEnabled(
                            this@MainActivity,
                            enabled
                        )
                    },
                    onAutoSpeakChanged = { enabled ->
                        viewModel.updateAutoSpeakEnabled(enabled)

                        AppPreferences.saveAutoSpeakEnabled(
                            this@MainActivity,
                            enabled
                        )
                    },
                    initialTextScaleIndex = initialTextScaleIndex,
                    onTextScaleChanged = { index ->
                        AppPreferences.saveTextScaleIndex(
                            this@MainActivity,
                            index
                        )
                    },
                    initialTopZoneFlipped = initialTopZoneFlipped,
                    onTopZoneFlippedChanged = { flipped ->
                        AppPreferences.saveTopZoneFlipped(
                            this@MainActivity,
                            flipped
                        )
                    },
                    initialRussianTranscriptionEnabled =
                        initialRussianTranscriptionEnabled,

                    onRussianTranscriptionChanged = { enabled ->
                        AppPreferences.saveRussianTranscriptionEnabled(
                            this@MainActivity,
                            enabled
                        )
                    }
                )

                availableUpdate?.let { update ->
                    UpdateDialog(
                        update = update,
                        progress = updateProgress,
                        onUpdate = { startUpdate(update) },
                        onDismiss = { availableUpdate = null },
                    )
                }
            }
        }

        lifecycleScope.launch {
            availableUpdate = UpdateChecker.check(
                BuildConfig.VERSION_NAME
            )
        }
    }

    override fun onResume() {
        super.onResume()
        micPermissionGranted = hasMicAccess()
    }

    override fun onPause() {
        viewModel.stopActiveRecording()
        super.onPause()
    }

    private fun hasMicAccess(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun requestMicAccess() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            openExternal(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
            )
        }
    }

    private fun openExternal(intent: Intent): Boolean {
        return try {
            startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_LONG).show()
            false
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_LONG).show()
            false
        }
    }

    private fun startUpdate(update: UpdateInfo) {
        if (updateProgress != null) return
        val apkUrl = update.apkUrl
        if (apkUrl == null) {
            openExternal(Intent(Intent.ACTION_VIEW, update.pageUrl.toUri()))
            return
        }

        if (!packageManager.canRequestPackageInstalls()) {
            val settings = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:$packageName".toUri()
            )
            if (openExternal(settings)) {
                Toast.makeText(this, R.string.allow_install, Toast.LENGTH_LONG).show()
            }
            return
        }

        updateProgress = 0f
        lifecycleScope.launch {
            try {
                val error = UpdateInstaller.downloadAndInstall(
                    applicationContext, apkUrl, update.version
                ) { updateProgress = it }
                if (error == null) {
                    availableUpdate = null
                } else {
                    Toast.makeText(this@MainActivity, error, Toast.LENGTH_LONG).show()
                }
            } finally {
                updateProgress = null
            }
        }
    }
}
