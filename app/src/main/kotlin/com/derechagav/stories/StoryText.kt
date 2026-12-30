package com.derechagav.stories

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily

/** The story's text, in white straight on the player's color. */
@Composable
fun StoryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = BrandFontFamily,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = Color.White,
        modifier = modifier.fillMaxWidth(),
    )
}
