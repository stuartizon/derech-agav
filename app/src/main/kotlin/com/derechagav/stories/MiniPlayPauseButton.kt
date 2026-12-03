package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R

/** Pause while it's playing, play when paused, and play again once finished. */
@Composable
fun MiniPlayPauseButton(nowPlaying: NowPlaying, onPlayPause: () -> Unit) {
    IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
        val (icon, label) = when {
            nowPlaying.playing -> R.drawable.ic_pause to R.string.player_pause
            nowPlaying.finished -> R.drawable.ic_replay to R.string.player_play_again
            else -> R.drawable.ic_play to R.string.player_play
        }
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = Color.White,
            modifier = Modifier.size(28.dp),
        )
    }
}
