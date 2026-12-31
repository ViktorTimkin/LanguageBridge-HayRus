package com.example.languagebridge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.languagebridge.R
import com.example.languagebridge.data.AppPreferences
import com.example.languagebridge.data.Language
import com.example.languagebridge.ui.components.ClearChatDialog
import com.example.languagebridge.ui.components.TranslatorControlPanel
import com.example.languagebridge.ui.components.TranslatorSettingsMenu
import com.example.languagebridge.ui.theme.AppColors
import kotlinx.coroutines.launch

@Composable
fun TranslatorScreen(
    viewModel: TranslatorViewModel,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    initialTopLanguage: Language,
    onTopLanguageChanged: (Language) -> Unit,
    initialTextScaleIndex: Int,
    onTextScaleChanged: (Int) -> Unit,
    initialTopZoneFlipped: Boolean,
    onTopZoneFlippedChanged: (Boolean) -> Unit,
    onAutoSpeakChanged: (Boolean) -> Unit,
    initialTranscriptionEnabled: Boolean,
    onTranscriptionChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    initialRussianTranscriptionEnabled: Boolean,
    onRussianTranscriptionChanged: (Boolean) -> Unit
) {
    val drafts = viewModel.drafts

    var selectedTopLanguage by remember {
        mutableStateOf(initialTopLanguage)
    }

    val topLanguage = selectedTopLanguage
    val bottomLanguage = topLanguage.other()

    var topZoneFlipped by remember {
        mutableStateOf(initialTopZoneFlipped)
    }

    var showTyping by rememberSaveable {
        mutableStateOf(false)
    }

    var showClearDialog by remember {
        mutableStateOf(false)
    }

    var textScaleIndex by remember {
        mutableStateOf(initialTextScaleIndex)
    }

    var transcriptionEnabled by remember {
        mutableStateOf(initialTranscriptionEnabled)
    }

    var russianTranscriptionEnabled by remember {
        mutableStateOf(initialRussianTranscriptionEnabled)
    }

    val textScale = AppPreferences.TEXT_SCALES[textScaleIndex]
    val canClearChat =
        viewModel.conversation.isNotEmpty() && !viewModel.isBusy

    val topListState = rememberLazyListState()
    val bottomListState = rememberLazyListState()

    LaunchedEffect(viewModel.conversation.size) {
        val lastIndex = viewModel.conversation.size - 1

        if (lastIndex >= 0) {
            launch { topListState.animateScrollToItem(lastIndex) }
            launch { bottomListState.animateScrollToItem(lastIndex) }
        }
    }

    if (showClearDialog) {
        ClearChatDialog(
            canClearChat = canClearChat,
            onConfirm = {
                viewModel.clearConversation()
                showClearDialog = false
            },
            onDismiss = {
                showClearDialog = false
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding(),
    ) {
        ConversationZone(
            language = topLanguage,
            conversation = viewModel.conversation,
            listState = topListState,
            hasMicPermission = hasMicPermission,
            onRequestMicPermission = onRequestMicPermission,
            state = viewModel.state,
            onPressStart = viewModel::startListening,
            onPressEnd = viewModel::stopListening,
            onSpeakNormal = { turn ->
                viewModel.speakTurn(turn, topLanguage, slow = false)
            },
            onSpeakSlow = { turn ->
                viewModel.speakTurn(turn, topLanguage, slow = true)
            },
            flipped = true,
            contentFlippedExtra = topZoneFlipped,
            textScale = textScale,
            showTranscription = when (topLanguage) {
                Language.ARMENIAN -> transcriptionEnabled
                Language.RUSSIAN -> russianTranscriptionEnabled
            },
            modifier = Modifier.weight(1f),
            liveSpeechText = viewModel.liveSpeech
                ?.takeIf { it.language == topLanguage }
                ?.text.orEmpty(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.MiddlePanelBackground)
                .padding(vertical = 6.dp),
        ) {
            AnimatedVisibility(visible = showTyping) {
                TypedInputRow(
                    language = topLanguage,
                    typedText = drafts.textFor(topLanguage),
                    onTextChange = { text ->
                        drafts.update(topLanguage, text)
                    },
                    isBusy = viewModel.isBusy,
                    placeholderFlipped = !topZoneFlipped,
                    onSend = viewModel::translateTyped,
                )
            }

            TranslatorControlPanel(
                showTyping = showTyping,
                isBusy = viewModel.isBusy,
                onToggleTyping = {
                    showTyping = !showTyping
                },
                onSwapLanguages = {
                    selectedTopLanguage = selectedTopLanguage.other()
                    onTopLanguageChanged(selectedTopLanguage)
                },
                onFlipTopZone = {
                    topZoneFlipped = !topZoneFlipped
                    onTopZoneFlippedChanged(topZoneFlipped)
                },
                settingsMenu = {
                    TranslatorSettingsMenu(
                        canClearChat = canClearChat,
                        isBusy = viewModel.isBusy,
                        textScaleLabel =
                            stringArrayResource(R.array.text_scale_labels)[textScaleIndex],
                        autoSpeakEnabled = viewModel.autoSpeakEnabled,
                        transcriptionEnabled = transcriptionEnabled,
                        onClearChat = {
                            showClearDialog = true
                        },
                        onTextScaleChange = {
                            textScaleIndex =
                                (textScaleIndex + 1) %
                                        AppPreferences.TEXT_SCALES.size

                            onTextScaleChanged(textScaleIndex)
                        },
                        onAutoSpeakChanged = onAutoSpeakChanged,
                        onTranscriptionChanged = { enabled ->
                            transcriptionEnabled = enabled
                            onTranscriptionChanged(enabled)
                        },

                        russianTranscriptionEnabled = russianTranscriptionEnabled,
                        onRussianTranscriptionChanged = { enabled ->
                            russianTranscriptionEnabled = enabled
                            onRussianTranscriptionChanged(enabled)
                        },
                    )
                },
            )

            AnimatedVisibility(visible = showTyping) {
                TypedInputRow(
                    language = bottomLanguage,
                    typedText = drafts.textFor(bottomLanguage),
                    onTextChange = { text ->
                        drafts.update(bottomLanguage, text)
                    },
                    isBusy = viewModel.isBusy,
                    onSend = viewModel::translateTyped,
                )
            }

            viewModel.errorMessageRes?.let { messageRes ->
                Text(
                    text = stringResource(messageRes),
                    color = AppColors.ErrorRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        ConversationZone(
            language = bottomLanguage,
            conversation = viewModel.conversation,
            listState = bottomListState,
            hasMicPermission = hasMicPermission,
            onRequestMicPermission = onRequestMicPermission,
            state = viewModel.state,
            onPressStart = viewModel::startListening,
            onPressEnd = viewModel::stopListening,
            onSpeakNormal = { turn ->
                viewModel.speakTurn(turn, bottomLanguage, slow = false)
            },
            onSpeakSlow = { turn ->
                viewModel.speakTurn(turn, bottomLanguage, slow = true)
            },
            flipped = false,
            textScale = textScale,
            showTranscription = when (bottomLanguage) {
                Language.ARMENIAN -> transcriptionEnabled
                Language.RUSSIAN -> russianTranscriptionEnabled
            },
            modifier = Modifier.weight(1f),
            liveSpeechText = viewModel.liveSpeech
                ?.takeIf { it.language == bottomLanguage }
                ?.text.orEmpty(),
        )
    }
}
