package com.example.languagebridge.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.languagebridge.R
import com.example.languagebridge.data.UpdateInfo

@Composable
fun UpdateDialog(
    update: UpdateInfo,
    progress: Float?,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        title = { Text(stringResource(R.string.update_title, update.version)) },
        text = {
            Column {
                val fallback = stringResource(R.string.update_default)
                Text(
                    text = update.notes.replace("* ", "• ").ifBlank { fallback },
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                )
                progress?.let {
                    Text(
                        text = stringResource(R.string.downloading, (it * 100).toInt()),
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    LinearProgressIndicator(
                        progress = { it },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onUpdate, enabled = progress == null) { Text(stringResource(R.string.update)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = progress == null) { Text(stringResource(R.string.later)) }
        },
    )
}
