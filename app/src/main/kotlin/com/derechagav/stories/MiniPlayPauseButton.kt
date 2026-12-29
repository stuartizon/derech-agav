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

/** Pause while it's playing, and play otherwise: play on once paused, or from the start once finished. */
@Composable
fun MiniPlayPauseButton(nowPlaying: NowPlaying, onPlayPause: () -> Unit, color: Color = Color.White) {
    IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
        val (icon, label) = if (nowPlaying.playing) {
            R.drawable.ic_pause to R.string.player_pause
        } else {
            R.drawable.ic_play to R.string.player_play
        }
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = color,
            modifier = Modifier.size(28.dp),
        )
    }
}
