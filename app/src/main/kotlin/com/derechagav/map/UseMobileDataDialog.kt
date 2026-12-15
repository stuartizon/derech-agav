package com.derechagav.map

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/**
 * Asks "Use mobile data?" before downloading the stories, about 800 MB, without Wi-Fi: Wait
 * [onWait]s for Wi-Fi, and Download now [onDownload]s. A Material dialog with text buttons, short
 * enough to sit side by side on narrow phones.
 */
@Composable
fun UseMobileDataDialog(onWait: () -> Unit, onDownload: () -> Unit) {
    AlertDialog(
        onDismissRequest = onWait,
        title = { Text(stringResource(R.string.story_download_mobile_data_title)) },
        text = { Text(stringResource(R.string.story_download_mobile_data_body)) },
        dismissButton = { TextButton(onClick = onWait) { Text(stringResource(R.string.story_download_wait)) } },
        confirmButton = { TextButton(onClick = onDownload) { Text(stringResource(R.string.story_download_now)) } },
    )
}
