package com.derechagav.stories

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** How far through the story it is, as a thin line along the bottom, starting in line with the picture. */
@Composable
fun MiniProgressLine(nowPlaying: NowPlaying) {
    LinearProgressIndicator(
        progress = { nowPlaying.progress.coerceIn(0f, 1f) },
        color = Color.White,
        trackColor = Color.White.copy(alpha = 0.28f),
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = Modifier
            .padding(start = 8.dp, end = 8.dp, bottom = 6.dp)
            .fillMaxWidth()
            .height(3.dp),
    )
}
