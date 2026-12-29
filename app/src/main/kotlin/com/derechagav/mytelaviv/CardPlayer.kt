package com.derechagav.mytelaviv

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls

/**
 * Plays the story opened from a card, floating at the bottom of its page: a white pill that says
 * Play story, which goes to [onPlay], and stretches into a small player once it's [nowPlaying].
 * What's on it is in the page's [color].
 */
@Composable
fun CardPlayer(nowPlaying: NowPlaying?, color: Color, onPlay: () -> Unit, controls: PlayerControls, modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = Color.White, shadowElevation = 6.dp, modifier = modifier) {
        AnimatedContent(nowPlaying, contentKey = { it != null }, contentAlignment = Alignment.Center, label = "card player") { playing ->
            if (playing == null) PlayStoryButton(onPlay, color) else CardPlayerControls(playing, controls, color)
        }
    }
}
