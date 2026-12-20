package com.derechagav.mytelaviv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.stories.Portrait
import com.derechagav.stories.Story
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink

/** A [story] you've heard, in My Tel Aviv: its picture in a circle, with its name under it. */
@Composable
fun StoryHeard(story: Story, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Portrait(story, CircleShape, fontSize = 24.sp, modifier = Modifier.size(88.dp))
        Text(
            text = story.name,
            fontFamily = BrandFontFamily,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
            color = Ink,
        )
    }
}
