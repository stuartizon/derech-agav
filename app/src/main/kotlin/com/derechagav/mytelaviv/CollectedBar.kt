package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/** A bar, [height] high, filled with [color] as far as the [share] you've collected, from 0 to 1. */
@Composable
fun CollectedBar(share: Float, color: Color, track: Color, height: Dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(height).background(track, CircleShape)) {
        Box(Modifier.fillMaxWidth(share).fillMaxHeight().background(color, CircleShape))
    }
}
