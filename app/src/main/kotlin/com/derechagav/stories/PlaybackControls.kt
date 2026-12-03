package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.derechagav.R

/** Back 10 seconds, play/pause, and forward 10 seconds. */
@Composable
fun PlaybackControls(nowPlaying: NowPlaying, controls: PlayerControls, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth(),
    ) {
        SkipButton(R.drawable.ic_replay_10, R.string.player_back_10, controls.onSkipBack)
        BigPlayPauseButton(nowPlaying, controls.onPlayPause)
        SkipButton(R.drawable.ic_forward_10, R.string.player_forward_10, controls.onSkipForward)
    }
}
