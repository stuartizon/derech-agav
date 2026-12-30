package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The progress bar, with how far in it is and how long the story is underneath.
 *
 * Touching it thickens the bar, and dragging moves its dot and the time under it with the
 * finger, while the story plays on from where it was, and the page neither scrolls nor pulls
 * down. Letting go [onSeek]s to there, and the bar thins again.
 */
@Composable
fun StoryProgress(nowPlaying: NowPlaying, onSeek: (progress: Float) -> Unit, modifier: Modifier = Modifier) {
    val held = remember { mutableStateOf<Float?>(null) }
    val progress = (held.value ?: nowPlaying.progress).coerceIn(0f, 1f)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth().seekWithFinger(progress, held, onSeek),
    ) {
        SeekBar(progress, held = held.value != null, color = Color.White)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StoryTime(nowPlaying.secondsAt(held.value), Color.White)
            StoryTime(nowPlaying.durationSeconds, Color.White)
        }
    }
}
