package com.derechagav.stories

import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink

/**
 * The name of who or what a story is about, as the full player's heading. It's always one line,
 * so the controls under it stay put from story to story; a name too long for the line scrolls
 * round and round, as in a music app, coming back after a gap. The line is tall enough for the
 * tails of letters like y and g, which the scrolling would otherwise cut off.
 *
 * It spans the screen, with the name [inset] from each side, and the scrolling name fades out
 * into that inset rather than stopping at a hard edge. At rest the name sits clear of the fade.
 */
@Composable
fun StoryName(name: String, modifier: Modifier = Modifier, inset: Dp = 28.dp) {
    Text(
        text = name,
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = Ink,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .fadeSides(inset)
            .basicMarquee(spacing = MarqueeSpacing(40.dp))
            .padding(horizontal = inset),
    )
}

/** Fades what's drawn to nothing over [width] at the left and right sides. */
private fun Modifier.fadeSides(width: Dp) = this
    // Drawn off screen first, so the fade takes away only the name, not the player behind it.
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val fade = width.toPx() / size.width
        drawRect(
            brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                fade to Color.Black,
                1f - fade to Color.Black,
                1f to Color.Transparent,
                startX = 0f,
                endX = size.width,
            ),
            topLeft = Offset.Zero,
            size = size,
            blendMode = BlendMode.DstIn,
        )
    }
