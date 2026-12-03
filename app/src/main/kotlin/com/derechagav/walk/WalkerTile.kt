package com.derechagav.walk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea

/** A walker on pink, in place of a portrait while the walk waits for its first story. */
@Composable
fun WalkerTile() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .background(Bougainvillea, RoundedCornerShape(10.dp)),
    ) {
        Icon(painterResource(R.drawable.ic_walk), contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
    }
}
