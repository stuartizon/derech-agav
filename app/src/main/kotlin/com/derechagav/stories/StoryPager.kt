package com.derechagav.stories

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The walk's stories side by side, each drawn by [content], showing the one [nowPlaying], as in
 * a music app. Swiping left plays the next story, through [onNext], and right the previous one,
 * through [onPrevious], with the page following the finger and springing back if there's no
 * story that way. When the player moves to another story by itself, the page slides to it the
 * same way. The [pager] can come from outside, for something else to keep pace with it.
 */
@Composable
fun StoryPager(
    nowPlaying: NowPlaying,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    pager: PagerState = rememberStoryPagerState(nowPlaying),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    pageSpacing: Dp = 0.dp,
    content: @Composable (NowPlaying) -> Unit,
) {
    val walkStories = nowPlaying.walkStories
    val current = nowPlaying.page

    // Slides to the story the player has moved to. Jumping ahead, as when a story ends and the
    // newest street's starts, it slides past the last few stories skipped, in about the time of
    // one slide, so they're seen to still be there.
    var following by remember { mutableStateOf(false) }
    LaunchedEffect(current) {
        if (pager.currentPage == current) return@LaunchedEffect
        following = true
        try {
            pager.scrollToPage(slideFrom(pager.currentPage, current))
            val pages = current - pager.currentPage
            if (pages > 1) {
                val pageWidth = pager.layoutInfo.pageSize + pager.layoutInfo.pageSpacing
                pager.animateScrollBy(pages * pageWidth.toFloat(), tween(slideMillis(pages), easing = FastOutSlowInEasing))
            }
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
        contentPadding = contentPadding,
        pageSpacing = pageSpacing,
        modifier = modifier,
    ) { page ->
        val shown = if (page == current || page !in walkStories.indices) {
            nowPlaying
        } else {
            val story = walkStories[page]
            NowPlaying(story.story, story.street, playing = false, progress = 0f, streetId = story.streetId)
        }
        content(shown)
    }
}

/** Where a [StoryPager] is among the walk's stories, starting at the one [nowPlaying]. */
@Composable
fun rememberStoryPagerState(nowPlaying: NowPlaying): PagerState =
    rememberPagerState(initialPage = nowPlaying.page) { nowPlaying.pages }

/** How many pages the walk's stories take: always one, for the story playing. */
private val NowPlaying.pages: Int get() = walkStories.size.coerceAtLeast(1)

/** The page of the story playing. */
private val NowPlaying.page: Int get() = playingAt.coerceIn(0, pages - 1)

/** How long a slide past one story takes, in milliseconds. */
internal const val SLIDE_MILLIS = 400

/** The most skipped stories a slide passes on its way to the new one. */
private const val MOST_SKIPPED_SHOWN = 3

/**
 * The page a slide [from] one story [to] another starts from: going ahead, from just before the
 * last few stories it skips, and going back, from the story beside the new one.
 */
internal fun slideFrom(from: Int, to: Int): Int =
    if (to > from) maxOf(from, to - MOST_SKIPPED_SHOWN - 1) else minOf(from, to + 1)

/** How long a slide past [pages] stories takes: a little longer than one, however many. */
internal fun slideMillis(pages: Int): Int = SLIDE_MILLIS + (pages - 1) * SLIDE_MILLIS / 6
