package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics

/**
 * The foot of the [card] a page grew from, with the story's [name], under the page's [picture] and
 * as much larger as the picture is. It covers the page's own words, on the same [color], while the
 * page is about as small as the card, so the page looks just like the card as it leaves it and
 * lands on it. As the page opens, and [fraction] goes from 0 to 1, it fades out before the page's
 * words fade in, so the two names are never seen together.
 */
@Composable
fun CardFootOnPage(name: String, card: OpenedCard, color: Color, picture: () -> Rect, fraction: () -> Float) {
    CardFoot(
        name,
        card.size,
        Modifier
            .graphicsLayer {
                val place = picture()
                val scale = place.width / card.bounds.width
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
                translationX = place.left
                translationY = place.bottom
            }
            .width(with(LocalDensity.current) { card.bounds.width.toDp() })
            .fillMaxHeight()
            .drawBehind { drawRect(color, alpha = shown(fraction(), wholeUntil = 0.3f, goneBy = 0.45f)) }
            .graphicsLayer { alpha = shown(fraction(), wholeUntil = 0.15f, goneBy = 0.3f) }
            // The page has the name already.
            .clearAndSetSemantics {},
    )
}

/** How much shows of something that's whole until the page is [wholeUntil] open, and gone by [goneBy]. */
private fun shown(open: Float, wholeUntil: Float, goneBy: Float): Float =
    ((goneBy - open) / (goneBy - wholeUntil)).coerceIn(0f, 1f)
