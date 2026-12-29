package com.derechagav.stories

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * How far through a story it is, [progress] from 0 to 1, as a bar in this [color] with a dot. The
 * rest of the bar is the same color, but faint. It thickens while it's [held] by a finger.
 */
@Composable
fun SeekBar(progress: Float, held: Boolean, color: Color, modifier: Modifier = Modifier) {
    val thickness by animateDpAsState(if (held) 10.dp else 6.dp, HOLD_EASING, label = "bar")
    val dot by animateDpAsState(if (held) 20.dp else 14.dp, HOLD_EASING, label = "dot")
    BoxWithConstraints(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .requiredHeight(thickness)
                .background(color.copy(alpha = 0.3f), CircleShape),
        )
        Box(
            Modifier
                .fillMaxWidth(progress)
                .requiredHeight(thickness)
                .background(color, CircleShape),
        )
        Box(
            Modifier
                // Held, the dot is bigger than the bar's height, so it spills over it rather
                // than pushing the times down.
                .offset { IntOffset(((maxWidth - 14.dp) * progress + (14.dp - dot) / 2).roundToPx(), 0) }
                .requiredSize(dot)
                .background(color, CircleShape),
        )
    }
}

/** How quickly the bar thickens when held, and thins again when let go: the same both ways. */
private val HOLD_EASING = tween<Dp>(durationMillis = 500)
