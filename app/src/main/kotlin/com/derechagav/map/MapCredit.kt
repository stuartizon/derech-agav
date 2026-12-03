package com.derechagav.map

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sand

/** How long OpenStreetMap's credit stays on the map after it opens, before it fades. */
const val MAP_CREDIT_SHOWN_MILLIS = 5_000L

/**
 * OpenStreetMap's credit, on a sand tag so it reads over any part of the map. Once it's no
 * longer [shown] it fades away, but keeps its space so nothing around it moves, and screen
 * readers no longer find it.
 */
@Composable
fun MapCredit(shown: Boolean, modifier: Modifier = Modifier) {
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "map credit",
    )
    Text(
        text = stringResource(R.string.map_attribution),
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
        color = Ink,
        modifier = modifier
            .graphicsLayer { this.alpha = alpha }
            .then(if (shown) Modifier else Modifier.clearAndSetSemantics {})
            .background(Sand.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}
