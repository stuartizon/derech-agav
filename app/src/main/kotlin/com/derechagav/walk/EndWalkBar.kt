package com.derechagav.walk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.Sand

/**
 * End walk, floating at the bottom of the player, with the page fading out behind it so the
 * button stands clear of the text going under it. It's Cancel while the walk is [starting].
 */
@Composable
fun EndWalkBar(onEndWalk: () -> Unit, starting: Boolean, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Sand.copy(alpha = 0f), 0.45f to Sand.copy(alpha = 0.92f), 0.7f to Sand))
            .navigationBarsPadding()
            .padding(top = 40.dp, bottom = 18.dp),
    ) {
        EndWalkButton(onClick = onEndWalk, starting = starting)
    }
}
