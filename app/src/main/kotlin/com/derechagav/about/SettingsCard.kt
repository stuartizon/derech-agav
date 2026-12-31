package com.derechagav.about

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.SandTonal

/**
 * The app's settings: whether to [useMobileData] for the stories, and Permissions, going to
 * [onPermissions], since the app asks for location and notifications and Android's settings are
 * where they change. Privacy sits under it, saying what stays on the phone and going to the privacy
 * policy with [onPrivacy]: not a setting, but it belongs beside the permissions and matters more
 * than the credits below. Reset progress comes last, out of the way as Android's settings keep what
 * can't be undone, going to [onResetProgress]. Like every row you can tap, it has an icon at its
 * end, a clock turning back for what it does.
 */
@Composable
fun SettingsCard(
    useMobileData: Boolean,
    onUseMobileDataChange: (Boolean) -> Unit,
    onPermissions: () -> Unit,
    onPrivacy: () -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AboutCard(title = stringResource(R.string.about_settings), modifier = modifier) {
        MobileDataRow(checked = useMobileData, onCheckedChange = onUseMobileDataChange)
        HorizontalDivider(color = SandTonal)
        AboutRow(
            title = stringResource(R.string.about_permissions),
            body = stringResource(R.string.about_permissions_body),
            onClick = onPermissions,
        )
        HorizontalDivider(color = SandTonal)
        AboutRow(
            title = stringResource(R.string.about_privacy),
            body = stringResource(R.string.about_privacy_body),
            onClick = onPrivacy,
        )
        HorizontalDivider(color = SandTonal)
        AboutRow(
            title = stringResource(R.string.about_reset_progress),
            body = stringResource(R.string.about_reset_progress_body),
            onClick = onResetProgress,
            icon = R.drawable.ic_history,
        )
    }
}
