package com.derechagav.stories

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily

/** The [street] a story is told on, under the story's name. */
@Composable
fun StreetName(street: String, modifier: Modifier = Modifier) {
    Text(text = street, fontFamily = BrandFontFamily, fontSize = 14.sp, color = Color.White, modifier = modifier)
}
