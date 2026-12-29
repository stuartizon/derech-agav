package com.derechagav.map

import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.Ink

/**
 * My location: a white Material floating action button with Android's usual crosshair, in the pink
 * of the location dot, which moves the map to where you are. While the app can't find you, as
 * before location is allowed or while it's turned off, it isn't [enabled]: the crosshair is
 * crossed out and greyed, and tapping it does nothing.
 */
@Composable
fun MyLocationButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    // Material's floating action buttons can't be disabled, so this one ignores taps and uses
    // Material's disabled content color, the text color at 38%.
    FloatingActionButton(
        onClick = { if (enabled) onClick() },
        containerColor = Color.White,
        contentColor = if (enabled) Bougainvillea else Ink.copy(alpha = 0.38f),
        modifier = if (enabled) modifier else modifier.semantics { disabled() },
    ) {
        Icon(
            painterResource(if (enabled) R.drawable.ic_my_location else R.drawable.ic_location_disabled),
            contentDescription = stringResource(R.string.map_my_location),
        )
    }
}
