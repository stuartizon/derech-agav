package com.derechagav.walk

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.stories.Portrait
import com.derechagav.stories.Story
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink

private val FACE = 56.dp
private val OVERLAP = 14.dp

/**
 * Many new stories: a row of overlapping faces, as many as fit across the screen, so it never
 * scrolls, with the first two names and how many others under it.
 */
@Composable
fun NewStoriesRow(stories: List<Story>, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        BoxWithConstraints {
            val fit = 1 + ((maxWidth - FACE) / (FACE - OVERLAP)).toInt()
            Row(horizontalArrangement = Arrangement.spacedBy(-OVERLAP)) {
                stories.take(fit).forEach { story ->
                    Portrait(
                        story,
                        CircleShape,
                        fontSize = 15.sp,
                        modifier = Modifier.size(FACE).border(3.dp, Color.White, CircleShape),
                    )
                }
            }
        }
        Text(
            text = pluralStringResource(R.plurals.walk_summary_others, stories.size - 2, stories[0].name, stories[1].name, stories.size - 2),
            fontFamily = BrandFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Ink,
        )
    }
}
