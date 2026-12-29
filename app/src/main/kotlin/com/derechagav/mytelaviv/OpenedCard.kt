package com.derechagav.mytelaviv

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize

/**
 * A card that's been tapped: its story, by ID, and where it was on the screen, its [bounds] in
 * pixels, with its rounded [corner].
 */
class OpenedCard(val storyId: Int, val bounds: Rect, val corner: Dp)

/** Keeps track of where a card is, without drawing it again as it scrolls. */
internal class CardPlace {
    var coordinates: LayoutCoordinates? = null

    /** The whole card, even if part of it is scrolled off the screen. */
    fun bounds(): Rect = coordinates?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) } ?: Rect.Zero
}
