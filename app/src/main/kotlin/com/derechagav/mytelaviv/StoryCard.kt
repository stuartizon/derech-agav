package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.stories.Portrait
import com.derechagav.stories.Story
import com.derechagav.ui.theme.GoldLine
import com.derechagav.ui.theme.Steel

/**
 * How big a story's card is, and with it its [corner], its [nameSize] and, if it
 * has no image, its [initialsSize]. Each [nameSize] is the largest at which every story's name
 * fits on two lines.
 */
enum class CardSize(val corner: Dp, val nameSize: TextUnit, val initialsSize: TextUnit) {
    /** Two in a row, on a phone at least 360 dp wide. */
    Large(16.dp, 14.sp, 44.sp),

    /** Side by side in a row to swipe through, 132 dp wide. */
    Small(12.dp, 12.5.sp, 36.sp),
}

/**
 * A [story] you've heard, as a card to collect: its whole image up to the edges, a thin gold line,
 * and its name on the color of its group, or on steel if its stories file has no groups. Cards as
 * wide as each other are as high too. Tapping it calls [onOpen] with where it is on the screen, for
 * its story's page to grow from.
 */
@Composable
fun StoryCard(story: Story, modifier: Modifier = Modifier, size: CardSize = CardSize.Large, onOpen: (OpenedCard) -> Unit = {}) {
    val place = remember { CardPlace() }
    val shape = RoundedCornerShape(size.corner)
    Column(
        modifier
            .onGloballyPositioned { place.coordinates = it }
            .cardShadow(shape)
            .clip(shape)
            .background(story.color ?: Steel)
            .clickable(role = Role.Button) { onOpen(OpenedCard(story.id, place.bounds(), size.corner)) },
    ) {
        Portrait(story, RectangleShape, fontSize = size.initialsSize, modifier = Modifier.fillMaxWidth().aspectRatio(1f))
        Box(Modifier.fillMaxWidth().height(2.dp).background(GoldLine))
        CardName(story.name, size.nameSize, Modifier.fillMaxWidth())
    }
}
