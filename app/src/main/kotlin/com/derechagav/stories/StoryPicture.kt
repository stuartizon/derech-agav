package com.derechagav.stories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The [story]'s portrait on a page of its own, square and as wide as it's given, with its image's
 * caption under it. [portrait] is for the portrait alone.
 */
@Composable
fun StoryPicture(story: Story, modifier: Modifier = Modifier, portrait: Modifier = Modifier) {
    Column(modifier) {
        Portrait(
            story = story,
            shape = RoundedCornerShape(16.dp),
            fontSize = 96.sp,
            modifier = portrait.fillMaxWidth().aspectRatio(1f),
        )
        // The same height with or without a line in it, so the name doesn't move between stories.
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(24.dp)) {
            story.image?.let { ImageCaption(it) }
        }
    }
}
