package com.derechagav.mytelaviv

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/** The cog at the top right of My Tel Aviv, which opens About with its settings. */
@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painterResource(R.drawable.ic_settings), contentDescription = stringResource(R.string.settings_and_about), tint = Ink)
    }
}
