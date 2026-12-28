package com.derechagav.walk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Floats the [button] that ends or cancels the walk at the bottom of the player, with the page
 * fading out into the player's [color] behind it so it stands clear of the text going under it.
 */
@Composable
fun EndWalkBar(color: () -> Color, modifier: Modifier = Modifier, button: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val solid = color()
                drawRect(Brush.verticalGradient(0f to solid.copy(alpha = 0f), 0.45f to solid.copy(alpha = 0.92f), 0.7f to solid))
            }
            .navigationBarsPadding()
            .padding(top = 40.dp, bottom = 18.dp),
    ) {
        button()
    }
}
