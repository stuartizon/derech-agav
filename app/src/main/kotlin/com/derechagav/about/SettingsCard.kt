package com.derechagav.about

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R

/**
 * The app's settings. There's only one so far, Permissions, going to [onPermissions], since the
 * app asks for location and notifications and Android's settings are where they change.
 */
@Composable
fun SettingsCard(onPermissions: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_settings), modifier = modifier) {
        AboutRow(
            title = stringResource(R.string.about_permissions),
            body = stringResource(R.string.about_permissions_body),
            onClick = onPermissions,
        )
    }
}
