package com.derechagav.about

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink

/** Space between a card's edges and what it holds. */
private val CardPadding = 16.dp

/** One of About's white cards, with its [title] at the top. */
@Composable
fun AboutCard(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = CardPadding, vertical = 14.dp),
    ) {
        Text(
            text = title,
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = Ink,
            modifier = Modifier.padding(bottom = 6.dp).semantics { heading() },
        )
        content()
    }
}

/**
 * Stretches a row of a card across the card's padding to its edges, with the padding back inside,
 * so the ripple of a tap fills the card's width while the row's text lines up with the rest.
 * Use it before the row's clickable.
 */
fun Modifier.toCardEdges(): Modifier = layout { measurable, constraints ->
    val bleed = CardPadding.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = constraints.minWidth + 2 * bleed,
            maxWidth = constraints.maxWidth + 2 * bleed,
        ),
    )
    layout(placeable.width - 2 * bleed, placeable.height) { placeable.place(-bleed, 0) }
}

/** The card's padding inside a row stretched [toCardEdges]. */
fun Modifier.insideCardEdges(): Modifier = padding(horizontal = CardPadding)
