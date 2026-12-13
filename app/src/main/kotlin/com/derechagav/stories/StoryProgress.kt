package com.derechagav.stories

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/**
 * The progress bar, with how far in it is and how long the story is underneath.
 *
 * Touching it thickens the bar, and dragging moves its dot and the time under it with the
 * finger, while the story plays on from where it was, and the page neither scrolls nor pulls
 * down. Letting go [onSeek]s to there, and the bar thins again. A tap jumps straight there. A drag that turns out to be scrolling the page leaves
 * the story where it is.
 */
@Composable
fun StoryProgress(nowPlaying: NowPlaying, onSeek: (progress: Float) -> Unit, modifier: Modifier = Modifier) {
    /** Where the finger is along the bar, from 0 to 1, while it's held, or null. */
    var held by remember { mutableStateOf<Float?>(null) }
    val progress = (held ?: nowPlaying.progress).coerceIn(0f, 1f)
    val thickness by animateDpAsState(if (held != null) 10.dp else 6.dp, HOLD_EASING, label = "bar")
    val dot by animateDpAsState(if (held != null) 20.dp else 14.dp, HOLD_EASING, label = "dot")
    val currentOnSeek by rememberUpdatedState(onSeek)
    Column(
        modifier
            .fillMaxWidth()
            .testTag("story progress")
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                setProgress { currentOnSeek(it); true }
            }
            .pointerInput(Unit) {
                fun along(x: Float) = (x / size.width).coerceIn(0f, 1f)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    held = along(down.position.x)
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    }
                    if (drag == null) {
                        // Lifted without moving is a tap; taken by the page's scroll is not.
                        val change = currentEvent.changes.firstOrNull { it.id == down.id }
                        val tapped = change != null && !change.pressed && !change.isConsumed
                        if (tapped) held?.let(currentOnSeek)
                        held = null
                        return@awaitEachGesture
                    }
                    // From here the bar keeps the finger until it lifts, wherever it goes, so
                    // moving up or down doesn't scroll the page or pull the player down.
                    held = along(drag.position.x)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == drag.id } ?: break
                        if (!change.pressed) {
                            held?.let(currentOnSeek)
                            break
                        }
                        held = along(change.position.x)
                        change.consume()
                    }
                    held = null
                }
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .requiredHeight(thickness)
                    .background(ProgressTrack, CircleShape),
            )
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .requiredHeight(thickness)
                    .background(Bougainvillea, CircleShape),
            )
            Box(
                Modifier
                    // Held, the dot is bigger than the bar's height, so it spills over it rather
                    // than pushing the times down.
                    .offset { IntOffset(((maxWidth - 14.dp) * progress + (14.dp - dot) / 2).roundToPx(), 0) }
                    .requiredSize(dot)
                    .background(Bougainvillea, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Time(held?.let { (it * nowPlaying.story.recording.seconds).toInt() } ?: nowPlaying.elapsedSeconds)
            Time(nowPlaying.durationSeconds)
        }
    }
}

/** How quickly the bar thickens when held, and thins again when let go: the same both ways. */
private val HOLD_EASING = tween<Dp>(durationMillis = 500)

/** The empty part of the progress bar, a little deeper than sand. */
private val ProgressTrack = Color(0xFFE6D6B5)

@Composable
private fun Time(seconds: Int) {
    Text(
        text = "%d:%02d".format(seconds / 60, seconds % 60),
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        color = InkMuted,
    )
}
