package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Previous or Next, greyed out unless [enabled]. */
@Composable
fun TrackButton(icon: Int, label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    // Material's tonal icon button, sand from the theme.
    FilledTonalIconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(52.dp)) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(28.dp))
    }
}
