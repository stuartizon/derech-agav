package com.derechagav.ui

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

/** How far a page scrolls on past its end under a [FloatingBar], so it covers none of the page. */
val FLOATING_BAR_CLEARANCE = 88.dp

/**
 * Floats the [content], such as End walk, at the bottom of a story's page, with the page fading
 * out into its [color] behind it so it stands clear of the text going under it.
 */
@Composable
fun FloatingBar(color: () -> Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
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
        content()
    }
}
