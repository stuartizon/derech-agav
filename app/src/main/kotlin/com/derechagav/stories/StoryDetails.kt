package com.derechagav.stories

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily

/**
 * The portrait, with its image's caption, and the name, street, progress, controls and text of the
 * story [nowPlaying], in white on the player's [color]. The portrait slides between the walk's
 * stories, on the [pager], and swipes to them.
 */
@Composable
fun StoryDetails(nowPlaying: NowPlaying, controls: PlayerControls, pager: PagerState, color: () -> Color) {
    // Only the portrait swipes between the walk's stories; the rest changes with it.
    StoryPager(nowPlaying, controls.onNext, controls.onPrevious, Modifier.padding(top = 15.dp).testTag("portrait"), pager) { shown ->
        // As wide as the name and controls below.
        StoryPicture(shown.story, Modifier.padding(horizontal = 28.dp))
    }
    StoryName(nowPlaying.story.name, Modifier.padding(top = 16.dp))
    Text(
        text = nowPlaying.street,
        fontFamily = BrandFontFamily,
        fontSize = 14.sp,
        color = Color.White,
        modifier = Modifier.padding(start = 28.dp, top = 3.dp, end = 28.dp),
    )
    StoryProgress(nowPlaying, controls.onSeek, Modifier.padding(start = 28.dp, top = 14.dp, end = 28.dp))
    PlaybackControls(nowPlaying, controls, color, Modifier.padding(start = 22.dp, top = 2.dp, end = 22.dp))
    StoryText(
        text = nowPlaying.story.text,
        modifier = Modifier.padding(start = 28.dp, top = 22.dp, end = 28.dp, bottom = 16.dp),
    )
}
