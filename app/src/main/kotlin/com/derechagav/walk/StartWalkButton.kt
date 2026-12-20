package com.derechagav.walk

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.Ink

/**
 * Start a walk: a pink Material floating action button stretched into a bar as wide as the mini
 * player, which takes its place once a walk is under way. While a walk can't start, as without
 * location, it isn't [enabled]: it turns white with greyed words, like My location above it, and
 * tapping it does nothing.
 */
@Composable
fun StartWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    // Material's floating action buttons can't be disabled, so this one ignores taps and uses
    // Material's disabled content color, the text color at 38%.
    FloatingActionButton(
        onClick = { if (enabled) onClick() },
        containerColor = if (enabled) Bougainvillea else Color.White,
        contentColor = if (enabled) Color.White else Ink.copy(alpha = 0.38f),
        modifier = (if (enabled) modifier else modifier.semantics { disabled() }).fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_walk), contentDescription = null)
            Text(
                text = stringResource(R.string.walk_start),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}
