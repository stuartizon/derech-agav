package com.derechagav.mytelaviv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.dp

/** How far the folds slide across the card for each step it moves on the screen. */
private const val SLIDE = 0.35f

/**
 * A card's satin, with two soft folds of light across it. As the card moves up or down
 * the screen, the folds slide a little the other way, as if the light stayed where it was.
 */
@Composable
fun Modifier.satin(colors: CardColors): Modifier {
    var y by remember { mutableFloatStateOf(0f) }
    return onGloballyPositioned { y = it.positionInWindow().y }.drawBehind {
        val across = Offset(size.width, size.height)
        val slide = across / across.getDistance() * (-y * SLIDE)
        // Repeats without a seam, as it's dark at both ends.
        val folds = Brush.linearGradient(
            0f to colors.dark,
            0.26f to colors.bright,
            0.52f to colors.dark,
            0.76f to colors.bright,
            1f to colors.dark,
            start = slide,
            end = slide + across,
            tileMode = TileMode.Repeated,
        )
        drawRoundRect(folds, cornerRadius = CornerRadius(4.5.dp.toPx()))
    }
}
