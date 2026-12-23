package com.derechagav.walk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The stop sign of a music player, in the play button's pink. It's taller than the words beside
 * it, so it isn't mistaken for a bullet point.
 */
@Composable
fun StopSquare(modifier: Modifier = Modifier) {
    Box(modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
}
