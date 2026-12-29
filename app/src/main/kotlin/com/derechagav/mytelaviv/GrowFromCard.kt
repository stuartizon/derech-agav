package com.derechagav.mytelaviv

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Grows a page out of the [card] it was opened from, as [fraction] goes from 0, where it covers
 * just the card, to 1, where it fills the screen, and back again. The page's [picture], where it
 * is on the page, starts exactly over the card's, and moves and grows to its own place, with the
 * rest of the page around it at the same scale. At first it fades in over the card, so the card's
 * name doesn't vanish at once.
 *
 * It's all done while drawing, so the page is laid out only once.
 */
fun Modifier.growFrom(card: OpenedCard, picture: () -> Rect, fraction: () -> Float): Modifier = graphicsLayer {
    val open = fraction()
    val place = picture()
    if (open >= 1f || place.width == 0f) {
        if (open < 1f) alpha = 0f
        return@graphicsLayer
    }
    val scale = lerp(card.bounds.width / place.width, 1f, open)
    val shift = lerp(card.bounds.topLeft, place.topLeft, open) - place.topLeft * scale
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = scale
    scaleY = scale
    translationX = shift.x
    translationY = shift.y
    alpha = (open / FADED_IN_BY).coerceAtMost(1f)
    clip = true
    val corner = lerp(card.corner.toPx(), OPEN_CORNER.toPx(), open)
    // Where it shows on the screen, put in the page's own terms, before it's scaled and moved.
    val shown = lerp(card.bounds, Rect(Offset.Zero, size), open)
    val onPage = Rect((shown.topLeft - shift) / scale, (shown.bottomRight - shift) / scale)
    shape = GenericShape { _, _ -> addRoundRect(RoundRect(onPage, CornerRadius(corner / scale))) }
}

/** How far open the page is once it has faded in over the card. */
private const val FADED_IN_BY = 0.15f

/** As round as the full player's corners as it slides, which sit under the phone's own once open. */
private val OPEN_CORNER = 24.dp
