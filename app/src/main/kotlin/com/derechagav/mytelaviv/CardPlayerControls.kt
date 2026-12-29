package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.derechagav.stories.MiniPlayPauseButton
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.SeekBar
import com.derechagav.stories.StoryTime
import com.derechagav.stories.seekWithFinger

/**
 * What's in the [CardPlayer]'s white pill once the story plays: play/pause, and the progress bar
 * to drag between how far in it is and how long it is, all in the page's [color].
 */
@Composable
fun CardPlayerControls(nowPlaying: NowPlaying, controls: PlayerControls, color: Color) {
    val held = remember { mutableStateOf<Float?>(null) }
    val progress = (held.value ?: nowPlaying.progress).coerceIn(0f, 1f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 8.dp, end = 20.dp),
    ) {
        MiniPlayPauseButton(nowPlaying, controls.onPlayPause, color)
        StoryTime(nowPlaying.secondsAt(held.value), color)
        // Taller than the bar, so it's easy to touch.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f).height(48.dp).seekWithFinger(progress, held, controls.onSeek),
        ) {
            SeekBar(progress, held = held.value != null, color = color)
        }
        StoryTime(nowPlaying.durationSeconds, color)
    }
}
