package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/** The small line under the portrait: the [picture]'s caption, if its scene needs explaining. */
@Composable
fun PictureCaption(picture: Picture, modifier: Modifier = Modifier) {
    val text = picture.caption ?: return
    Text(
        text = text,
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = InkMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
