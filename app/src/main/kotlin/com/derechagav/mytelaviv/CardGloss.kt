package com.derechagav.mytelaviv

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val BEFORE_FIRST_MILLIS = 800L
private const val CROSSING_MILLIS = 2_200
private const val BETWEEN_MILLIS = 45_000L

/** How far behind the first card's the last one's gloss runs, as a part of the crossing. */
private const val STAGGER = 0.25f

/** How far the band leans over for each step down. */
private const val LEAN = 0.45f

/**
 * How far a gloss has crossed the cards, from 0 to 1: once soon after they show, and again only
 * after a long while. With animations turned off on the phone, it goes straight to 1 and never shows.
 */
@Composable
fun rememberCardGloss(): State<Float> {
    val crossed = remember { Animatable(0f) }
    LaunchedEffect(crossed) {
        delay(BEFORE_FIRST_MILLIS)
        while (true) {
            crossed.snapTo(0f)
            crossed.animateTo(1f, tween(CROSSING_MILLIS, easing = LinearEasing))
            delay(BETWEEN_MILLIS)
        }
    }
    return crossed.asState()
}

/**
 * Draws the gloss over a card, a slanting band of light that's off the card before and after it
 * has [crossed]. The card at [index] in the grid gets it a little after the one before.
 */
fun Modifier.cardGloss(crossed: State<Float>, index: Int): Modifier = drawWithContent {
    drawContent()
    val behind = STAGGER * (index % 4) / 3
    val mine = (crossed.value - behind) / (1 - STAGGER)
    if (mine <= 0f || mine >= 1f) return@drawWithContent
    // The band leans to the left on its way down, so it's off the card only once its foot is.
    val band = size.width * 0.45f
    val from = -band * (1 + LEAN * LEAN)
    val to = size.width + size.height * LEAN
    val x = from + (to - from) * mine
    drawRoundRect(
        Brush.linearGradient(
            0f to Color.Transparent,
            0.45f to Color.White.copy(alpha = 0.6f),
            0.55f to Color.White.copy(alpha = 0.6f),
            1f to Color.Transparent,
            start = Offset(x, 0f),
            end = Offset(x + band, band * LEAN),
        ),
        cornerRadius = CornerRadius(6.dp.toPx()),
    )
}
