package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaLight
import com.derechagav.ui.theme.SeaMist

/**
 * A slim player floating over the map, as in a music app: the person's portrait, their name and
 * the street, a play/pause button and a thin progress line underneath. Once the story has
 * finished, the button plays it again.
 */
@Composable
fun MiniPlayer(nowPlaying: NowPlaying, onPlayPause: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(14.dp))
            .background(Sea, RoundedCornerShape(14.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 6.dp, bottom = 8.dp),
        ) {
            PortraitPlaceholder(nowPlaying.story.person)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = nowPlaying.story.person,
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = nowPlaying.street,
                    fontFamily = BrandFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    color = SeaMist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(48.dp)) {
                val (icon, label) = when {
                    nowPlaying.playing -> R.drawable.ic_pause to R.string.player_pause
                    nowPlaying.finished -> R.drawable.ic_replay to R.string.player_play_again
                    else -> R.drawable.ic_play to R.string.player_play
                }
                Icon(
                    painter = painterResource(icon),
                    contentDescription = stringResource(label),
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Box(
            Modifier
                .padding(start = 10.dp, end = 10.dp, bottom = 6.dp)
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.28f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(nowPlaying.progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White),
            )
        }
    }
}

/** Stands in for the person's portrait until there are portraits: their initials on light sea. */
@Composable
private fun PortraitPlaceholder(person: String) {
    val initials = person.split(' ').filter { it.isNotEmpty() }.let { listOf(it.first(), it.last()).distinct() }
        .joinToString("") { it.take(1).uppercase() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .background(SeaLight, RoundedCornerShape(10.dp)),
    ) {
        Text(
            text = initials,
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = Color.White,
        )
    }
}
