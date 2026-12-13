package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Previous or Next: a large bare icon in muted ink, as in music apps, greyed out unless [enabled]. */
@Composable
fun TrackButton(icon: Int, label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    // Material's standard icon button, with no container, in the muted ink of the street name and times.
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
        modifier = Modifier.size(64.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(44.dp))
    }
}
