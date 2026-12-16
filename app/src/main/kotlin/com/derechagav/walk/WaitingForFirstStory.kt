package com.derechagav.walk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.derechagav.R

/**
 * The full player when the walk knows your street but has no story to play yet: a walker, and
 * what happens next.
 */
@Composable
fun WaitingForFirstStory(modifier: Modifier = Modifier) {
    StartingWalkMessage(
        icon = R.drawable.ic_walk,
        title = R.string.walk_first_story_title,
        text = R.string.walk_first_story_body,
        modifier = modifier,
    )
}
