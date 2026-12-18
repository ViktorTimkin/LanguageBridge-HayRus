package com.example.languagebridge.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.languagebridge.ui.theme.AppColors

@Composable
fun TranslatorControlPanel(
    showTyping: Boolean,
    isBusy: Boolean,
    onToggleTyping: () -> Unit,
    onSwapLanguages: () -> Unit,
    onFlipTopZone: () -> Unit,
    settingsMenu: @Composable () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleTyping,
            modifier = Modifier.size(40.dp),
        ) {
            Text(
                text = "⌨",
                fontSize = 24.sp,
                color = if (showTyping) {
                    AppColors.AccentBlue
                } else {
                    AppColors.TextSecondary
                },
            )
        }

        ControlButton(
            text = "⇅ Поменять стороны",
            enabled = !isBusy,
            onClick = onSwapLanguages,
        )

        ControlButton(
            text = "🔄 Верхний чат",
            enabled = !isBusy,
            onClick = onFlipTopZone,
        )

        settingsMenu()
    }
}

@Composable
private fun ControlButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        enabled = enabled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = Modifier.height(36.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.AccentBlue
        ),
    ) {
        Text(
            text = text,
            color = AppColors.TextPrimary,
            fontSize = 13.sp
        )
    }
}