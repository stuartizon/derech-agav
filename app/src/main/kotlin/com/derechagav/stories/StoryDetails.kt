package com.derechagav.stories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * The portrait, with its picture's credit, and the name, street, progress, controls and text of
 * the story [nowPlaying]. The portrait
 * slides between the walk's stories, and swipes to them.
 */
@Composable
fun StoryDetails(nowPlaying: NowPlaying, controls: PlayerControls) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
    ) {
        val side = min(maxWidth - 56.dp, 300.dp)
        // Only the portrait swipes between the walk's stories; the rest changes with it.
        StoryPager(nowPlaying, controls.onNext, controls.onPrevious, Modifier.testTag("portrait")) { shown ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Portrait(
                    story = shown.story,
                    shape = RoundedCornerShape(24.dp),
                    fontSize = 96.sp,
                    modifier = Modifier
                        .size(side)
                        .shadow(12.dp, RoundedCornerShape(24.dp)),
                )
                // The same height with or without a credit, so the name doesn't move between stories.
                Box(contentAlignment = Alignment.Center, modifier = Modifier.width(side).height(24.dp)) {
                    shown.story.picture?.let { PictureCredit(it.credit) }
                }
            }
        }
    }
    Text(
        text = nowPlaying.story.name,
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 29.sp,
        color = Ink,
        modifier = Modifier.padding(start = 28.dp, top = 6.dp, end = 28.dp),
    )
    Text(
        text = nowPlaying.street,
        fontFamily = BrandFontFamily,
        fontSize = 14.sp,
        color = InkMuted,
        modifier = Modifier.padding(start = 28.dp, top = 3.dp, end = 28.dp),
    )
    StoryProgress(nowPlaying, controls.onSeek, Modifier.padding(start = 28.dp, top = 14.dp, end = 28.dp))
    PlaybackControls(nowPlaying, controls, Modifier.padding(start = 22.dp, top = 2.dp, end = 22.dp))
    StoryText(
        text = nowPlaying.story.text,
        modifier = Modifier.padding(start = 12.dp, top = 18.dp, end = 12.dp, bottom = 16.dp),
    )
}
