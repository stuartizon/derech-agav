package com.derechagav.about

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.SandTonal

/**
 * The app's settings. There's only one so far, Permissions, going to [onPermissions], since the
 * app asks for location and notifications and Android's settings are where they change. What
 * stays on the phone sits under it: not a setting, but it belongs beside the permissions and
 * matters more than the credits below.
 */
@Composable
fun SettingsCard(onPermissions: () -> Unit, modifier: Modifier = Modifier) {
    AboutCard(title = stringResource(R.string.about_settings), modifier = modifier) {
        AboutRow(
            title = stringResource(R.string.about_permissions),
            body = stringResource(R.string.about_permissions_body),
            onClick = onPermissions,
        )
        HorizontalDivider(color = SandTonal)
        AboutRow(title = stringResource(R.string.about_privacy), body = stringResource(R.string.about_privacy_body))
    }
}
