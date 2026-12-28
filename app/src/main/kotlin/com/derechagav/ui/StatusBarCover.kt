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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.SkyTop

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

/**
 * The [StatusBarCover] of a page on sand with the beach image at its top, [imageHeight] pixels
 * high. It starts as the image's sky, so it can't be seen, and blends into sand as the page
 * [scroll]s the image away.
 */
@Composable
fun BeachStatusBarCover(scroll: ScrollState, imageHeight: () -> Int, modifier: Modifier = Modifier) {
    val stripHeight = WindowInsets.statusBars.getTop(LocalDensity.current)
    StatusBarCover(modifier) {
        // Sand by the time the image's own sand, at its bottom edge, reaches the strip.
        val distance = (imageHeight() - stripHeight).coerceAtLeast(1)
        lerp(SkyTop, Sand, (scroll.value / distance.toFloat()).coerceAtMost(1f))
    }
}

/** Solid enough to read the clock over words and pictures. */
private const val COVER_ALPHA = 0.8f
