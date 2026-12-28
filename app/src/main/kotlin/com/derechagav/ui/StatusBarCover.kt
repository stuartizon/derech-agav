package com.derechagav.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.Sand

/**
 * Sand behind the phone's clock and icons, for a page whose image starts at the very top of the
 * screen. It's clear until the page [scroll]s, so the image shows, then fades in before any words
 * get there. It goes over the page.
 */
@Composable
fun StatusBarCover(scroll: ScrollState, modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            // Read only while drawing, so scrolling doesn't redo the page.
            .drawBehind { drawRect(Sand, alpha = (scroll.value / FADE.toPx()).coerceAtMost(1f)) },
    )
}

/** How far the page scrolls before the sand is solid: less than the space above its first words. */
private val FADE = 8.dp
