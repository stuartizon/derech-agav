package com.derechagav.stories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted

/**
 * The portrait, name, street, progress, controls and text of the story [nowPlaying], saying when
 * its street has [justAdded] to your collection.
 */
@Composable
fun StoryDetails(nowPlaying: NowPlaying, controls: PlayerControls, justAdded: Boolean = false) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
    ) {
        val side = min(maxWidth - 56.dp, 300.dp)
        PortraitPlaceholder(
            person = nowPlaying.story.person,
            shape = RoundedCornerShape(24.dp),
            fontSize = 96.sp,
            modifier = Modifier
                .size(side)
                .shadow(12.dp, RoundedCornerShape(24.dp)),
        )
    }
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(start = 28.dp, top = 18.dp, end = 28.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = nowPlaying.story.person,
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                lineHeight = 29.sp,
                color = Ink,
            )
            Text(
                text = nowPlaying.street,
                fontFamily = BrandFontFamily,
                fontSize = 14.sp,
                color = InkMuted,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        if (justAdded) AddedToCollectionChip(Modifier.padding(bottom = 1.dp))
    }
    StoryProgress(nowPlaying, Modifier.padding(start = 28.dp, top = 14.dp, end = 28.dp))
    PlaybackControls(nowPlaying, controls, Modifier.padding(start = 22.dp, top = 2.dp, end = 22.dp))
    StoryText(
        text = nowPlaying.story.text,
        modifier = Modifier.padding(start = 12.dp, top = 18.dp, end = 12.dp, bottom = 16.dp),
    )
}
