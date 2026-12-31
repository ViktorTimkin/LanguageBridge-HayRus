package com.example.languagebridge.ui.components

import androidx.compose.ui.res.stringResource
import com.example.languagebridge.R

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.example.languagebridge.ui.theme.AppColors

@Composable
fun ClearChatDialog(
    canClearChat: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.BubbleBackground,
        title = {
            Text(
                text = stringResource(R.string.clear_title),
                color = AppColors.TextPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.clear_message),
                color = AppColors.TextSecondary
            )
        },
        confirmButton = {
            TextButton(
                enabled = canClearChat,
                onClick = onConfirm
            ) {
                Text(
                    text = stringResource(R.string.clear_confirm),
                    color = AppColors.ErrorRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = AppColors.TextPrimary
                )
            }
        }
    )
}