package com.derechagav.stories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * The [MiniPlayer] for each of the walk's stories side by side, showing the one [nowPlaying].
 * Swiping it left plays the next story, through [onNext], and right the previous one, through
 * [onPrevious], with the card following the finger and springing back if there's no story that
 * way. When the player moves to another story by itself, the card slides to it the same way.
 * During a walk, its stop button goes to [onStop].
 */
@Composable
fun MiniPlayerPager(
    nowPlaying: NowPlaying,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onStop: (() -> Unit)? = null,
) {
    StoryPager(
        nowPlaying = nowPlaying,
        onNext = onNext,
        onPrevious = onPrevious,
        // The map's margins, which leave room for the card's shadow, with a gap between cards.
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 18.dp),
        pageSpacing = 20.dp,
        modifier = modifier.testTag("mini player"),
    ) { shown ->
        MiniPlayer(nowPlaying = shown, onPlayPause = onPlayPause, onOpen = onOpen, onStop = onStop)
    }
}
