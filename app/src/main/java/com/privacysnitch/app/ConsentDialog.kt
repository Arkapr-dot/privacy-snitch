package com.privacysnitch.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

internal fun Context.showNotice(text: Int) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

@Composable
internal fun ClearDialog(title: Int, text: Int, onClear: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = onClear) { Text(stringResource(R.string.timeline_clear_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.timeline_cancel)) } }
    )
}

/** Says what a feature records before it starts. Dismissing in any way counts as a refusal. */
@Composable
internal fun ConsentDialog(title: Int, paragraphs: List<Int>, onAgree: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (paragraph in paragraphs) Text(stringResource(paragraph))
            }
        },
        confirmButton = { TextButton(onClick = onAgree) { Text(stringResource(R.string.consent_agree)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.consent_refuse)) } }
    )
}
