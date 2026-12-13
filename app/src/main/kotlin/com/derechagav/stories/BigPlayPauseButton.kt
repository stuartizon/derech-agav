package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R

/**
 * The big pink button, Material's filled icon button: pause while it's playing, and play
 * otherwise: play on once paused, or from the start once finished.
 */
@Composable
fun BigPlayPauseButton(nowPlaying: NowPlaying, onClick: () -> Unit) {
    val (icon, label) = if (nowPlaying.playing) {
        R.drawable.ic_pause to R.string.player_pause
    } else {
        R.drawable.ic_play to R.string.player_play
    }
    FilledIconButton(onClick = onClick, modifier = Modifier.size(76.dp)) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(38.dp))
    }
}
