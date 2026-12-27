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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far the light slides across a card for each step the card moves on the screen. */
private const val SLIDE = 0.8f

/** A card's satin, with two soft folds of light across it. */
@Composable
fun Modifier.satin(colors: CardColors): Modifier = shine(
    0f to colors.dark,
    0.26f to colors.bright,
    0.52f to colors.dark,
    0.76f to colors.bright,
    1f to colors.dark,
    corners = 4.5.dp,
)

/** The gold of a card's edge, the lines round its image and its name plate, as if lit from the top left. */
@Composable
fun Modifier.gold(): Modifier = shine(
    0f to Color(0xFFB07F2C),
    0.25f to Color(0xFFEBCB79),
    0.5f to Color(0xFFB8862F),
    0.75f to Color(0xFFF0D48A),
    1f to Color(0xFFB07F2C),
)

/**
 * Fills the background from corner to corner with [colors], which start and end alike so they
 * repeat without a seam. As the card moves up or down the screen they slide the other way, as if
 * the light stayed where it was.
 */
@Composable
private fun Modifier.shine(vararg colors: Pair<Float, Color>, corners: Dp = 0.dp): Modifier {
    var y by remember { mutableFloatStateOf(0f) }
    return onGloballyPositioned { y = it.positionInWindow().y }.drawBehind {
        val across = Offset(size.width, size.height)
        val slide = across / across.getDistance() * (-y * SLIDE)
        val brush = Brush.linearGradient(*colors, start = slide, end = slide + across, tileMode = TileMode.Repeated)
        drawRoundRect(brush, cornerRadius = CornerRadius(corners.toPx()))
    }
}
