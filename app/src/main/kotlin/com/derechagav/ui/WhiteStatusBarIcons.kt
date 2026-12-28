package com.derechagav.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

/**
 * Turns the phone's own icons at the top of the screen, such as the clock and battery, white while
 * this is on screen, so they can be read on a dark color, and then back to how they were.
 */
@Composable
fun WhiteStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val wereDark = bars.isAppearanceLightStatusBars
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = wereDark }
    }
}
