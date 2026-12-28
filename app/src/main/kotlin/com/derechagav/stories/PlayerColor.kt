package com.derechagav.stories

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.derechagav.ui.theme.Sea

/** The color of the players while this story plays: its group's, or sea blue if its stories file has no groups. */
val Story.playerColor: Color get() = color ?: Sea

/**
 * The full player's color while the [pager] shows the walk's stories: the color of the story it's
 * on, or on the way between two, a blend of theirs that keeps pace with the picture, whether it's
 * sliding by itself or following a finger.
 */
fun playerColor(nowPlaying: NowPlaying, pager: PagerState): Color {
    val position = pager.currentPage + pager.currentPageOffsetFraction
    val before = position.toInt()
    return lerp(nowPlaying.storyAt(before).playerColor, nowPlaying.storyAt(before + 1).playerColor, position - before)
}

/** The story on a [page] of the pager, which is the one playing if the walk has no story there. */
private fun NowPlaying.storyAt(page: Int): Story = walkStories.getOrNull(page)?.story ?: story
