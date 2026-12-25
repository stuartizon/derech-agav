package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.InkMuted

/**
 * A few words under the portrait saying what the picture shows, such as "Pelted with etrogs in the
 * Temple at Sukkot", as the story itself may not mention it. They fit on one line, but wrap rather
 * than being cut short when the phone's text is larger.
 */
@Composable
fun PictureCaption(caption: String, modifier: Modifier = Modifier) {
    Text(
        text = caption,
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = InkMuted,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
