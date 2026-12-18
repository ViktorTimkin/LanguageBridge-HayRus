package com.example.languagebridge.ui.components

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
                onClick = onConfirm
            ) {
                Text(
                    text = "Очистить",
                    color = AppColors.ErrorRed
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Отмена",
                    color = AppColors.TextPrimary
                )
            }
        }
    )
}