package com.derechagav.stories

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress

/**
 * Lets a finger move through a story along a bar as wide as this, which is [progress] of the way
 * through, from 0 to 1. [held] is where the finger is along it, from 0 to 1, while there's one.
 * Letting go [onSeek]s to there, and a tap jumps straight there. A drag that turns out to be
 * scrolling the page leaves the story where it is.
 */
@Composable
fun Modifier.seekWithFinger(progress: Float, held: MutableState<Float?>, onSeek: (progress: Float) -> Unit): Modifier {
    val currentOnSeek by rememberUpdatedState(onSeek)
    return this
        .testTag("story progress")
        .semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
            setProgress { currentOnSeek(it); true }
        }
        .pointerInput(Unit) {
            fun along(x: Float) = (x / size.width).coerceIn(0f, 1f)
            awaitEachGesture {
                val down = awaitFirstDown()
                held.value = along(down.position.x)
                val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                    change.consume()
                }
                if (drag == null) {
                    // Lifted without moving is a tap; taken by the page's scroll is not.
                    val change = currentEvent.changes.firstOrNull { it.id == down.id }
                    val tapped = change != null && !change.pressed && !change.isConsumed
                    if (tapped) held.value?.let(currentOnSeek)
                    held.value = null
                    return@awaitEachGesture
                }
                // From here the bar keeps the finger until it lifts, wherever it goes, so
                // moving up or down doesn't scroll the page or pull the player down.
                held.value = along(drag.position.x)
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == drag.id } ?: break
                    if (!change.pressed) {
                        held.value?.let(currentOnSeek)
                        break
                    }
                    held.value = along(change.position.x)
                    change.consume()
                }
                held.value = null
            }
        }
}
