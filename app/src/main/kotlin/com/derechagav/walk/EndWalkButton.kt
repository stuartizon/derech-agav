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
 * stop square before the words, both in the player's [color]. Before the walk's first story, the
 * [CancelWalkButton] is there instead.
 */
@Composable
fun EndWalkButton(onClick: () -> Unit, color: () -> Color, modifier: Modifier = Modifier) {
    ElevatedButton(
        onClick = onClick,
        // For the ripple. Material's own is pink.
        colors = ButtonDefaults.elevatedButtonColors(contentColor = Ink),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        StopSquare(color)
        Text(
            text = stringResource(R.string.walk_end),
            color = color(),
            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
        )
    }
}
