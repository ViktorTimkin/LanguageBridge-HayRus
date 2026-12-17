package com.example.languagebridge.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.languagebridge.data.AppPreferences
import com.example.languagebridge.data.Language
import com.example.languagebridge.ui.theme.AppColors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun TranslatorScreen(
    viewModel: TranslatorViewModel,
    hasMicPermission: Boolean,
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
) {
    var russianDraft by rememberSaveable { mutableStateOf("") }
    var armenianDraft by rememberSaveable { mutableStateOf("") }
    var topLanguage by remember { mutableStateOf(initialTopLanguage) }
    val bottomLanguage = topLanguage.other()
    var topZoneFlipped by remember { mutableStateOf(initialTopZoneFlipped) }
    var showTyping by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    val canClearChat = viewModel.conversation.isNotEmpty() && !viewModel.isBusy
    var textScaleIndex by remember { mutableStateOf(initialTextScaleIndex) }
    val textScale = AppPreferences.TEXT_SCALES[textScaleIndex]
    var transcriptionEnabled by remember {
        mutableStateOf(initialTranscriptionEnabled)
    }
    val topListState = rememberLazyListState()
    val bottomListState = rememberLazyListState()

    fun draftFor(language: Language): String {
        return when (language) {
            Language.RUSSIAN -> russianDraft
            Language.ARMENIAN -> armenianDraft
        }
    }

    fun updateDraft(language: Language, text: String) {
        when (language) {
            Language.RUSSIAN -> russianDraft = text
            Language.ARMENIAN -> armenianDraft = text
        }
    }

    LaunchedEffect(viewModel.conversation.size) {
        val lastIndex = viewModel.conversation.size - 1
        if (lastIndex >= 0) {
            topListState.animateScrollToItem(lastIndex)
            bottomListState.animateScrollToItem(lastIndex)
        }
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = {
                showClearDialog = false
            },
            containerColor = AppColors.BubbleBackground,
            title = {
                Text(
                    text = "Очистить чат?",
                    color = AppColors.TextPrimary
                )
            },
            text = {
                Text(
                    text = "Все сообщения текущего разговора будут удалены.",
                    color = AppColors.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    enabled = canClearChat,
                    onClick = {
                        viewModel.clearConversation()
                        showClearDialog = false
                    }
                ) {
                    Text(
                        text = "Очистить",
                        color = AppColors.ErrorRed
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                    }
                ) {
                    Text(
                        text = "Отмена",
                        color = AppColors.TextPrimary
                    )
                }
            }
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
            isBusy = viewModel.isBusy,
            onPressStart = { lang -> viewModel.startListening(lang) },
            onPressEnd = { lang -> viewModel.stopListening(lang) },
            onSpeakNormal = { turn -> viewModel.speakTurn(turn, topLanguage, slow = false) },
            onSpeakSlow = { turn -> viewModel.speakTurn(turn, topLanguage, slow = true) },
            flipped = true,
            contentFlippedExtra = topZoneFlipped,
            textScale = textScale,
            modifier = Modifier.weight(1f),
            showTranscription = transcriptionEnabled,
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
                    typedText = draftFor(topLanguage),
                    onTextChange = { text ->
                        updateDraft(topLanguage, text)
                    },
                    isBusy = viewModel.isBusy,
                    placeholderFlipped = !topZoneFlipped,
                    onSend = viewModel::translateTyped,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { showTyping = !showTyping },
                    modifier = Modifier.size(40.dp),
                ) {
                    Text(
                        text = "⌨",
                        fontSize = 24.sp,
                        color = if (showTyping) AppColors.AccentBlue else AppColors.TextSecondary,
                    )
                }
                Button(
                    enabled = !viewModel.isBusy,
                    onClick = {
                        topLanguage = topLanguage.other()
                        onTopLanguageChanged(topLanguage)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.AccentBlue
                    ),
                ) {
                    Text(
                        "⇅ Поменять стороны",
                        color = AppColors.TextPrimary,
                        fontSize = 13.sp
                    )
                }

                Button(
                    enabled = !viewModel.isBusy,
                    onClick = {
                        topZoneFlipped = !topZoneFlipped
                        onTopZoneFlippedChanged(topZoneFlipped)
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.AccentBlue
                    ),
                ) {
                    Text(
                        "🔄 Верхний чат",
                        color = AppColors.TextPrimary,
                        fontSize = 13.sp
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Меню",
                            tint = AppColors.TextPrimary,
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = AppColors.BubbleBackground,
                    ) {
                        DropdownMenuItem(
                            enabled = canClearChat,
                            text = {
                                Text(
                                    text = "Очистить чат",
                                    color = if (canClearChat) {
                                        AppColors.ErrorRed
                                    } else {
                                        AppColors.TextSecondary
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = if (canClearChat) {
                                        AppColors.ErrorRed
                                    } else {
                                        AppColors.TextSecondary
                                    }
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                showClearDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Размер текста: ${AppPreferences.TEXT_SCALE_LABELS[textScaleIndex]}",
                                    color = AppColors.TextPrimary,
                                )
                            },
                            leadingIcon = { Text("Aa", color = AppColors.AccentBlue) },
                            onClick = {
                                textScaleIndex =
                                    (textScaleIndex + 1) % AppPreferences.TEXT_SCALES.size
                                onTextScaleChanged(textScaleIndex)
                            },
                        )
                        SettingsSwitchItem(
                            title = "Автоматическая озвучка",
                            checked = viewModel.autoSpeakEnabled,
                            enabled = !viewModel.isBusy,
                            onCheckedChange = { enabled ->
                                onAutoSpeakChanged(enabled)
                                menuExpanded = false
                            },
                        )
                        SettingsSwitchItem(
                            title = "Армянская транскрипция",
                            checked = transcriptionEnabled,
                            onCheckedChange = { enabled ->
                                transcriptionEnabled = enabled
                                onTranscriptionChanged(enabled)
                                menuExpanded = false
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showTyping) {
                TypedInputRow(
                    language = bottomLanguage,
                    typedText = draftFor(bottomLanguage),
                    onTextChange = { text ->
                        updateDraft(bottomLanguage, text)
                    },
                    isBusy = viewModel.isBusy,
                    onSend = viewModel::translateTyped,
                )
            }
            viewModel.errorMessage?.let {
                Text(
                    text = "Ошибка: $it",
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
            isBusy = viewModel.isBusy,
            onPressStart = { lang -> viewModel.startListening(lang) },
            onPressEnd = { lang -> viewModel.stopListening(lang) },
            onSpeakNormal = { turn -> viewModel.speakTurn(turn, bottomLanguage, slow = false) },
            onSpeakSlow = { turn -> viewModel.speakTurn(turn, bottomLanguage, slow = true) },
            flipped = false,
            textScale = textScale,
            modifier = Modifier.weight(1f),
            showTranscription = transcriptionEnabled,
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    DropdownMenuItem(
        enabled = enabled,
        text = {
            Text(
                text = title,
                color = if (enabled) {
                    AppColors.TextPrimary
                } else {
                    AppColors.TextSecondary
                }
            )
        },
        trailingIcon = {
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = null,
            )
        },
        onClick = {
            onCheckedChange(!checked)
        },
    )
}
