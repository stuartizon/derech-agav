package com.derechagav.walk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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

/** A few new stories, side by side, each as its face with its name under it. */
@Composable
fun NewStoriesNamed(stories: List<Story>, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        stories.forEach { story ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.width(80.dp),
            ) {
                Portrait(story, CircleShape, fontSize = 18.sp, modifier = Modifier.size(64.dp))
                Text(story.name, fontFamily = BrandFontFamily, fontSize = 13.sp, lineHeight = 16.sp, color = Ink, textAlign = TextAlign.Center)
            }
        }
    }
}
