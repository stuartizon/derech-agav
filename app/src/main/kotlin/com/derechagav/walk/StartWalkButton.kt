package com.derechagav.walk

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.Ink

/** Start a walk: a pink Material extended floating action button. */
@Composable
fun StartWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = Bougainvillea,
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_walk), contentDescription = null)
        Text(
            text = stringResource(R.string.walk_start),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * End walk, at the bottom of the full player: a white extended floating action button with a pink
 * stop icon. While the walk is still [starting], before its first story, it's Cancel, with a cross.
 */
@Composable
fun EndWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier, starting: Boolean = false) {
    // No pink tint on the white button from Material's tonal elevation.
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(surfaceTint = Color.Transparent)) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            containerColor = Color.White,
            contentColor = Ink,
            modifier = modifier,
        ) {
            Icon(
                painterResource(if (starting) R.drawable.ic_close else R.drawable.ic_stop_circle),
                contentDescription = null,
                tint = Bougainvillea,
            )
            Text(
                text = stringResource(if (starting) R.string.walk_cancel else R.string.walk_end),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
