package com.derechagav.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/**
 * The app's source code on GitHub, going to [onSourceCode], and the open-source licenses of the
 * libraries it's built with, going to [onLicenses], which stays in the app.
 */
@Composable
fun OpenSourceCard(onSourceCode: () -> Unit, onLicenses: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_open_source), modifier = modifier) {
        AboutRow(stringResource(R.string.about_source_code), onClick = onSourceCode)
        AboutRow(
            title = stringResource(R.string.about_licenses),
            body = stringResource(R.string.about_licenses_body),
            onClick = onLicenses,
            icon = R.drawable.ic_chevron_right,
        )
    }
}
