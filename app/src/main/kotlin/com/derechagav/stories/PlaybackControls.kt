package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.derechagav.R

/**
 * Previous, play/pause and Next. Previous goes back a story, or restarts this one when it's more
 * than 3 seconds in or the walk's first. Next goes on a story, or skips to the end of this one
 * when it's the walk's newest. Play/pause has its icon in the player's [color].
 */
@Composable
fun PlaybackControls(nowPlaying: NowPlaying, controls: PlayerControls, color: () -> Color, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth(),
    ) {
        TrackButton(R.drawable.ic_skip_previous, R.string.player_previous, { controls.pressPrevious(nowPlaying) })
        BigPlayPauseButton(nowPlaying, color, controls.onPlayPause)
        TrackButton(R.drawable.ic_skip_next, R.string.player_next, { controls.pressNext(nowPlaying) })
    }
}
