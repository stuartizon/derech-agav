package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/** The progress bar, with how far in it is and how long the story is underneath. */
@Composable
fun StoryProgress(nowPlaying: NowPlaying, modifier: Modifier = Modifier) {
    val progress = nowPlaying.progress.coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(ProgressTrack, CircleShape),
            )
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .background(Bougainvillea, CircleShape),
            )
            Box(
                Modifier
                    .offset(x = (maxWidth - 14.dp) * progress)
                    .size(14.dp)
                    .background(Bougainvillea, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Time(nowPlaying.elapsedSeconds)
            Time(nowPlaying.durationSeconds)
        }
    }
}

/** The empty part of the progress bar, a little deeper than sand. */
private val ProgressTrack = Color(0xFFE6D6B5)

@Composable
private fun Time(seconds: Int) {
    Text(
        text = "%d:%02d".format(seconds / 60, seconds % 60),
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        color = InkMuted,
    )
}
