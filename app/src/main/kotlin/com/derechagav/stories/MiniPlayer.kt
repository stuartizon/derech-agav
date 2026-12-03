package com.derechagav.stories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.walk.WalkerTile

/**
 * A slim player floating over the map, as in a music app: the person's portrait, their name and
 * the street, a play/pause button and a thin progress line underneath. Once the story has
 * finished, the button plays it again. Tapping anywhere else opens the full player.
 *
 * During a walk, before its first story, there's nothing [nowPlaying]: it says the walk is in
 * progress, with a walker in place of the portrait, and no button or progress line. So there's
 * always a way back to the full player, and its End walk, during a walk.
 */
@Composable
fun MiniPlayer(nowPlaying: NowPlaying?, onPlayPause: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Sea,
        contentColor = Color.White,
        shape = RoundedCornerShape(14.dp),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.clickable(onClickLabel = stringResource(R.string.player_open), onClick = onOpen)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
            ) {
                if (nowPlaying != null) {
                    PortraitPlaceholder(
                        person = nowPlaying.story.person,
                        shape = RoundedCornerShape(10.dp),
                        fontSize = 18.sp,
                        modifier = Modifier.size(48.dp),
                    )
                } else {
                    WalkerTile()
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = nowPlaying?.story?.person ?: stringResource(R.string.walk_in_progress),
                        fontFamily = BrandFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 19.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = nowPlaying?.street ?: stringResource(R.string.walk_first_story_title),
                        fontFamily = BrandFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = SeaMist,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (nowPlaying != null) MiniPlayPauseButton(nowPlaying, onPlayPause)
            }
            if (nowPlaying != null) MiniProgressLine(nowPlaying)
        }
    }
}
