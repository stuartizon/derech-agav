package com.derechagav.walk

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/**
 * End walk, at the bottom of the full player: Material's elevated button, a white pill with a
 * stop square in the player's [color] before the words. While the walk is still [starting], before
 * its first story, it's Cancel, with no square because nothing is playing yet.
 */
@Composable
fun EndWalkButton(onClick: () -> Unit, color: () -> Color, modifier: Modifier = Modifier, starting: Boolean = false) {
    // Ink rather than Material's pink words, which are too faint on white.
    ElevatedButton(
        onClick = onClick,
        colors = ButtonDefaults.elevatedButtonColors(contentColor = Ink),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        if (!starting) StopSquare(color)
        Text(
            text = stringResource(if (starting) R.string.walk_cancel else R.string.walk_end),
            modifier = Modifier.padding(start = 12.dp, end = if (starting) 12.dp else 6.dp),
        )
    }
}
