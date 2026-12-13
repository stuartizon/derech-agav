package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.derechagav.R

/**
 * Previous, which plays the story again from its start instead more than 3 seconds in or on the
 * walk's first story, play/pause, and Next, greyed out on the walk's newest story.
 */
@Composable
fun PlaybackControls(nowPlaying: NowPlaying, controls: PlayerControls, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth(),
    ) {
        TrackButton(
            R.drawable.ic_skip_previous,
            R.string.player_previous,
            onClick = {
                if (nowPlaying.previousRestarts) {
                    controls.onSeek(0f)
                    if (!nowPlaying.playing) controls.onPlayPause()
                } else {
                    controls.onPrevious()
                }
            },
        )
        BigPlayPauseButton(nowPlaying, controls.onPlayPause)
        TrackButton(R.drawable.ic_skip_next, R.string.player_next, controls.onNext, enabled = nowPlaying.hasNext)
    }
}
