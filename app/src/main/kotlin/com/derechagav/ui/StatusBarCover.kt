package com.derechagav.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * A see-through strip of [color] behind the phone's clock and icons, over a page that [scroll]s,
 * so they can be read with the page moving under them. There's nothing at the top of the page:
 * the strip fades in once it has scrolled a little, and out again back at the top.
 */
@Composable
fun StatusBarCover(scroll: ScrollState, color: () -> Color) {
    val start = with(LocalDensity.current) { 8.dp.roundToPx() }
    val scrolled by remember(scroll, start) { derivedStateOf { scroll.value > start } }
    val alpha by animateFloatAsState(if (scrolled) 0.8f else 0f, label = "status bar cover")
    Spacer(
        Modifier
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            // The color and fade are read only while drawing, so they don't redo the page.
            .drawBehind { drawRect(color(), alpha = alpha) },
    )
}
