package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.stories.PlayerHeader
import com.derechagav.stories.PlayerSheet
import com.derechagav.stories.Story
import com.derechagav.stories.StoryName
import com.derechagav.stories.StoryPicture
import com.derechagav.stories.StoryText
import com.derechagav.stories.StreetName
import com.derechagav.stories.playerColor
import com.derechagav.ui.StatusBarCover

/**
 * A [story] you've heard, opened from its [card] in My Tel Aviv: its large picture with the
 * caption, its name, the [streets] you heard it on and its text, in white on its group's color, as
 * in the full player. It grows out of the card as the [sheet] opens, and shrinks back into it as
 * it closes, which the arrow at the top left does, or pulling the page down.
 */
@Composable
fun StoryPage(story: Story, streets: List<String>, card: OpenedCard, sheet: PlayerSheet, modifier: Modifier = Modifier) {
    val color = story.playerColor
    val scroll = rememberScrollState()
    var page by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var picture by remember { mutableStateOf(Rect.Zero) }
    // Back to the top as it closes, so the picture is there to shrink into the card.
    LaunchedEffect(sheet.isOpen) { if (!sheet.isOpen) scroll.animateScrollTo(0) }
    Box(
        modifier
            .fillMaxSize()
            .growFrom(card, picture = { picture }, fraction = { sheet.fraction })
            .onPlaced { page = it }
            .background(color)
            .nestedScroll(sheet.pullDown)
            .testTag("story page"),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            PlayerHeader(onMinimize = sheet::minimize, label = stringResource(R.string.story_page_close))
            StoryPicture(
                story,
                Modifier.padding(start = 28.dp, top = 15.dp, end = 28.dp),
                portrait = Modifier
                    .onGloballyPositioned { at -> page?.let { picture = it.localBoundingBoxOf(at, clipBounds = false) } }
                    .testTag("story page image"),
            )
            StoryName(story.name, Modifier.padding(top = 16.dp))
            StreetName(streets.joinToString(), Modifier.padding(start = 28.dp, top = 3.dp, end = 28.dp))
            StoryText(story.text, Modifier.padding(start = 28.dp, top = 22.dp, end = 28.dp, bottom = 16.dp))
        }
        StatusBarCover(scroll) { color }
    }
}
