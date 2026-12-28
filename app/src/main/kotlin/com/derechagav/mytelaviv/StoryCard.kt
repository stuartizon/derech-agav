package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.stories.Portrait
import com.derechagav.stories.Story
import com.derechagav.ui.theme.GoldLine
import com.derechagav.ui.theme.Steel

private val CardShape = RoundedCornerShape(16.dp)

/**
 * A [story] you've heard, as a card to collect: its whole image up to the edges, a thin gold line,
 * and its name on the color of its group, or on steel if its stories file has no groups. Cards as
 * wide as each other are as high too.
 */
@Composable
fun StoryCard(story: Story, modifier: Modifier = Modifier) {
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .cardShadow(CardShape)
            .clip(CardShape)
            .background(story.color ?: Steel),
    ) {
        Portrait(story, RectangleShape, fontSize = 44.sp, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Box(Modifier.fillMaxWidth().height(2.dp).background(GoldLine))
        CardName(story.name, Modifier.fillMaxWidth())
    }
}
