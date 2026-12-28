package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.derechagav.R
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.GoldLine

private val BandShape = RoundedCornerShape(12.dp)
private val BandHeight = 96.dp

/** The image is cropped at the top and bottom, but less at the top, where the faces are. */
private val NearTheTop = BiasAlignment(horizontalBias = 0f, verticalBias = -0.5f)

/**
 * A [group] on My Tel Aviv's main page: its name and how many of its stories you've heard, on its
 * color, beside its image, once that's on the phone. Tapping it opens the group.
 */
@Composable
fun GroupBand(group: CollectedGroup, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .cardShadow(BandShape)
            .clip(BandShape)
            .background(group.color)
            .clickable(role = Role.Button, onClick = onClick)
            .height(IntrinsicSize.Min),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
            modifier = Modifier.weight(1f).heightIn(min = BandHeight).padding(horizontal = 14.dp, vertical = 8.dp),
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
        group.image?.let {
            Box(Modifier.width(2.dp).fillMaxHeight().background(GoldLine))
            // Its height is the band's, so the image doesn't make the band taller.
            AsyncImage(
                model = it.uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = NearTheTop,
                modifier = Modifier.width(118.dp).fillMaxHeight(),
            )
        }
    }
}
