package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.stories.Portrait
import com.derechagav.stories.Story

/** The gold of a card's edge, the lines round its image and its name plate, as if lit from the top left. */
internal val CardGold = Brush.linearGradient(
    0f to Color(0xFFB07F2C),
    0.25f to Color(0xFFEBCB79),
    0.5f to Color(0xFFB8862F),
    0.75f to Color(0xFFF0D48A),
    1f to Color(0xFFA87525),
)

private val CardShape = RoundedCornerShape(6.dp)
private val CardShadow = Shadow(radius = 8.dp, color = Color(0x591E2A3A), offset = DpOffset(0.dp, 2.dp))

/**
 * A [story] you've heard, as a card to collect: satin with a gold edge, its whole image in a double
 * gold line, and its name on a plate underneath. Cards as wide as each other are as high too.
 */
@Composable
fun StoryCard(story: Story, modifier: Modifier = Modifier) {
    val colors = cardColors(story.id)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .dropShadow(CardShape, CardShadow)
            .clip(CardShape)
            .background(CardGold)
            .padding(1.8.dp)
            .background(satin(colors), RoundedCornerShape(4.5.dp))
            .padding(8.dp),
    ) {
        Portrait(
            story = story,
            shape = RectangleShape,
            fontSize = 44.sp,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).doubleGoldLine(colors.dark).fillMaxSize(),
        )
        CardName(story.name, colors.dark, Modifier.fillMaxWidth().padding(horizontal = 1.5.dp))
    }
}

/** Two soft folds of light across the card. */
private fun satin(colors: CardColors) = Brush.linearGradient(
    0f to colors.dark,
    0.26f to colors.bright,
    0.52f to colors.dark,
    0.76f to colors.bright,
    1f to colors.dark,
)

/** Two gold lines round what's inside, with a [gap] colored one between them. */
private fun Modifier.doubleGoldLine(gap: Color) = this
    .background(CardGold)
    .padding(1.8.dp)
    .background(gap)
    .padding(1.3.dp)
    .background(CardGold)
    .padding(2.dp)
