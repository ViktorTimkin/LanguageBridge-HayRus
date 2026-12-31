package com.example.languagebridge.ui.components

import androidx.compose.ui.res.stringResource
import com.example.languagebridge.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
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
    val typingLabel = stringResource(R.string.typing)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleTyping,
            modifier = Modifier.size(40.dp).semantics { contentDescription = typingLabel },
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
            text = stringResource(R.string.swap_sides),
            modifier = Modifier.weight(1f),
            enabled = !isBusy,
            onClick = onSwapLanguages,
        )

        ControlButton(
            text = stringResource(R.string.flip_top),
            modifier = Modifier.weight(1f),
            enabled = !isBusy,
            onClick = onFlipTopZone,
        )

        settingsMenu()
    }
}

@Composable
private fun ControlButton(
    text: String,
    modifier: Modifier,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        enabled = enabled,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        modifier = modifier.heightIn(min = 36.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = AppColors.AccentBlue
        ),
    ) {
        Text(
            text = text,
            color = AppColors.TextPrimary,
            textAlign = TextAlign.Center,
            lineHeight = 16.sp,
            fontSize = 13.sp
        )
    }
}