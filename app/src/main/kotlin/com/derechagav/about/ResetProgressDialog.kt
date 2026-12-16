package com.derechagav.about

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/**
 * Asks "Reset progress?", as clearing every street walked can't be undone, saying the walk will
 * end too if [walking]: Cancel [onCancel]s, and Reset [onReset]s. A Material dialog with text
 * buttons.
 */
@Composable
fun ResetProgressDialog(walking: Boolean, onCancel: () -> Unit, onReset: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.about_reset_progress_title)) },
        text = {
            Text(
                stringResource(
                    if (walking) R.string.about_reset_progress_dialog_body_walking else R.string.about_reset_progress_dialog_body,
                ),
            )
        },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.about_reset_progress_cancel)) } },
        confirmButton = { TextButton(onClick = onReset) { Text(stringResource(R.string.about_reset_progress_confirm)) } },
    )
}
