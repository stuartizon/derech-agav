package com.derechagav.stories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * The [MiniPlayer] for each of the walk's stories side by side, showing the one [nowPlaying], at
 * [playingAt] in [walkStories]. Swiping it left plays the next story, through [onNext], and right
 * the previous one, through [onPrevious], with the card following the finger and springing back if
 * there's no story that way. When the player moves to another story by itself, the card slides to
 * it the same way.
 */
@Composable
fun MiniPlayerPager(
    nowPlaying: NowPlaying,
    walkStories: List<WalkStory>,
    playingAt: Int,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = walkStories.size.coerceAtLeast(1)
    val current = playingAt.coerceIn(0, count - 1)
    val pager = rememberPagerState(initialPage = current) { count }

    // Slides to the story the player has moved to, from the one beside it, so a jump over
    // several stories is still a single slide.
    var following by remember { mutableStateOf(false) }
    LaunchedEffect(current) {
        val from = pager.currentPage
        if (from == current) return@LaunchedEffect
        following = true
        try {
            if (from < current - 1) pager.scrollToPage(current - 1)
            if (from > current + 1) pager.scrollToPage(current + 1)
            pager.animateScrollToPage(current)
        } finally {
            following = false
        }
    }

    // Plays the story a swipe settles on.
    val playing by rememberUpdatedState(current)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            if (following) return@collect
            if (page > playing) next()
            if (page < playing) previous()
        }
    }

    HorizontalPager(
        state = pager,
        // The map's margins, which leave room for the card's shadow, with a gap between cards.
        contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 18.dp),
        pageSpacing = 20.dp,
        modifier = modifier.testTag("mini player"),
    ) { page ->
        val shown = if (page == current || page !in walkStories.indices) {
            nowPlaying
        } else {
            val story = walkStories[page]
            NowPlaying(story.story, story.street, playing = false, progress = 0f, streetName = story.streetName)
        }
        MiniPlayer(nowPlaying = shown, onPlayPause = onPlayPause, onOpen = onOpen)
    }
}
