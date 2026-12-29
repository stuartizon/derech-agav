package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily

/** A time in a story's recording, or how long it is, in minutes and [seconds]. */
@Composable
fun StoryTime(seconds: Int, color: Color) {
    Text(text = "%d:%02d".format(seconds / 60, seconds % 60), fontFamily = BrandFontFamily, fontSize = 12.sp, color = color)
}
