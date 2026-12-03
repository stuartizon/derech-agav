package com.derechagav.walk

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/**
 * End walk, at the bottom of the full player: Material's elevated button, a white pill with words
 * and no icon, so it isn't mistaken for the player's controls. While the walk is still [starting],
 * before its first story, it's Cancel.
 */
@Composable
fun EndWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier, starting: Boolean = false) {
    // Ink rather than Material's pink words: pink is for the main action, and pink on white is too faint.
    ElevatedButton(
        onClick = onClick,
        colors = ButtonDefaults.elevatedButtonColors(contentColor = Ink),
        modifier = modifier.heightIn(min = 56.dp),
    ) {
        Text(
            text = stringResource(if (starting) R.string.walk_cancel else R.string.walk_end),
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
