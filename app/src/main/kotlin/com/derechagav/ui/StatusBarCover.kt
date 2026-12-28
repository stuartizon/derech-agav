package com.derechagav.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color

/**
 * A see-through strip of [color] behind the phone's clock and icons. It goes over a page that
 * scrolls, so you can see the page moving under it and still read them. [color] is read only
 * while drawing, so changing it doesn't redo the page.
 */
@Composable
fun StatusBarCover(modifier: Modifier = Modifier, color: () -> Color) {
    Spacer(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .drawBehind { drawRect(color(), alpha = COVER_ALPHA) },
    )
}

/** Solid enough to read the clock over words and pictures. */
private const val COVER_ALPHA = 0.8f
