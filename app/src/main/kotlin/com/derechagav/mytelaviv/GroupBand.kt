package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily

private val BandShape = RoundedCornerShape(12.dp)

/** How high a band is, unless the phone's text is large. */
private val BandHeight = 80.dp

/** The image's size. Its left side is mostly empty, so the text may cover a little of it. */
private val ImageSize = DpSize(120.dp, BandHeight)

/** The room the text leaves for the image, so each name fits on one line on a phone 360 dp wide. */
private val ImageRoom = 100.dp

/**
 * A [group] on My Tel Aviv's main page: its name and how many of its stories you've heard, on its
 * color. Its image has a transparent background, so it stands on the same color. Tapping it opens
 * the group.
 */
@Composable
fun GroupBand(group: CollectedGroup, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .cardShadow(BandShape)
            .clip(BandShape)
            .background(group.color)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        AsyncImage(
            model = group.image.uri,
            contentDescription = null,
            modifier = Modifier.align(Alignment.BottomEnd).size(ImageSize),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            modifier = Modifier
                .heightIn(min = BandHeight)
                .padding(end = ImageRoom)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = group.name,
                style = TextStyle(
                    fontFamily = BrandFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    lineBreak = LineBreak.Heading,
                    color = Color.White,
                ),
            )
            Text(
                text = stringResource(R.string.my_tel_aviv_count_of, group.heard, group.all),
                fontFamily = BrandFontFamily,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = Color.White,
            )
            CollectedBar(group.share, color = Color.White, track = Color.White.copy(alpha = 0.35f), height = 5.dp)
        }
    }
}
