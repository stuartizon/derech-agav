package com.derechagav.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R

/** A [library]'s licenses in full, in a Material dialog that Close or tapping outside [onClose]s. */
@Composable
fun LicenseDialog(library: OpenSourceLibrary, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(library.name) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                library.licenses.forEach { Text(it.text.unwrapped(), fontSize = 12.sp, lineHeight = 16.sp) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.about_licenses_close)) } },
    )
}

/**
 * The text with each paragraph's lines joined, since license files are wrapped to fit a terminal
 * and their lines would break again on a phone.
 */
internal fun String.unwrapped(): String =
    split(Regex("\n\\s*\n")).joinToString("\n\n") { paragraph ->
        paragraph.lines().joinToString(" ") { it.trim() }.trim()
    }.trim()
