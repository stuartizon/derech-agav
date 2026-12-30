package com.derechagav.stories

import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Ink

/**
 * The big white button, Material's filled icon button: pause while it's playing, and play
 * otherwise: play on once paused, or from the start once finished. Its icon is in the player's
 * [color].
 */
@Composable
fun BigPlayPauseButton(nowPlaying: NowPlaying, color: () -> Color, onClick: () -> Unit) {
    val (icon, label) = if (nowPlaying.playing) {
        R.drawable.ic_pause to R.string.player_pause
    } else {
        R.drawable.ic_play to R.string.player_play
    }
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White, contentColor = Ink),
        modifier = Modifier.size(76.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = color(),
            modifier = Modifier.size(38.dp),
        )
    }
}
