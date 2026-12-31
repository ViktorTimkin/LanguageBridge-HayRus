package com.example.languagebridge.ui.components

import androidx.compose.ui.res.stringResource
import com.example.languagebridge.R

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.languagebridge.ui.theme.AppColors

@Composable
fun TranslatorSettingsMenu(
    canClearChat: Boolean,
    isBusy: Boolean,
    textScaleLabel: String,
    autoSpeakEnabled: Boolean,
    transcriptionEnabled: Boolean,
    onClearChat: () -> Unit,
    onTextScaleChange: () -> Unit,
    onAutoSpeakChanged: (Boolean) -> Unit,
    russianTranscriptionEnabled: Boolean,
    onRussianTranscriptionChanged: (Boolean) -> Unit,
    onTranscriptionChanged: (Boolean) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val clearColor = if (canClearChat) {
        AppColors.ErrorRed
    } else {
        AppColors.TextSecondary
    }

    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.menu),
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
                        text = stringResource(R.string.clear_chat),
                        color = clearColor
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = clearColor
                    )
                },
                onClick = {
                    menuExpanded = false
                    onClearChat()
                },
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.text_size, textScaleLabel),
                        color = AppColors.TextPrimary,
                    )
                },
                leadingIcon = {
                    Text("Aa", color = AppColors.AccentBlue)
                },
                onClick = onTextScaleChange,
            )

            SettingsSwitchItem(
                title = stringResource(R.string.auto_speak),
                checked = autoSpeakEnabled,
                enabled = !isBusy,
                onCheckedChange = { enabled ->
                    onAutoSpeakChanged(enabled)
                    menuExpanded = false
                },
            )

            SettingsSwitchItem(
                title = stringResource(R.string.hy_transcription),
                checked = transcriptionEnabled,
                onCheckedChange = { enabled ->
                    onTranscriptionChanged(enabled)
                    menuExpanded = false
                },
            )

            SettingsSwitchItem(
                title = stringResource(R.string.ru_transcription),
                checked = russianTranscriptionEnabled,
                onCheckedChange = { enabled ->
                    onRussianTranscriptionChanged(enabled)
                    menuExpanded = false
                },
            )
        }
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