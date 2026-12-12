package com.derechagav.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/** The app's source code on GitHub, going to [onSourceCode]. */
@Composable
fun OpenSourceCard(onSourceCode: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_open_source), modifier = modifier) {
        AboutRow(stringResource(R.string.about_source_code), onClick = onSourceCode)
    }
}
