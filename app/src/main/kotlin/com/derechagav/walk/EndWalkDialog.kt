package com.derechagav.walk

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/**
 * Asks "End this walk?", as ending can't be undone: Keep walking [onKeepWalking]s, and End walk
 * [onEnd]s it. A Material dialog with text buttons.
 */
@Composable
fun EndWalkDialog(onKeepWalking: () -> Unit, onEnd: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepWalking,
        title = { Text(stringResource(R.string.walk_end_title)) },
        text = { Text(stringResource(R.string.walk_end_body)) },
        dismissButton = { TextButton(onClick = onKeepWalking) { Text(stringResource(R.string.walk_keep_walking)) } },
        confirmButton = { TextButton(onClick = onEnd) { Text(stringResource(R.string.walk_end)) } },
    )
}
