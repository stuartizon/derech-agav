package com.derechagav.walk

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The stop sign of a music player, in the player's [color], like the pause icon. It's taller than
 * the words beside it, so it isn't mistaken for a bullet point.
 */
@Composable
fun StopSquare(color: () -> Color, modifier: Modifier = Modifier) {
    Box(modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).drawBehind { drawRect(color()) })
}
