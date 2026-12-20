package com.derechagav.stories

import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink

/**
 * The name of who or what a story is about, as the full player's heading. It's always one line,
 * so the controls under it stay put from story to story; a name too long for the line scrolls
 * round and round, as in a music app, coming back after a gap. The line is tall enough for the
 * tails of letters like y and g, which the scrolling would otherwise cut off.
 */
@Composable
fun StoryName(name: String, modifier: Modifier = Modifier) {
    Text(
        text = name,
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = Ink,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.basicMarquee(spacing = MarqueeSpacing(40.dp)),
    )
}
