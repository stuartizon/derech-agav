package com.derechagav.walk

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * What Start a walk does: it [start]s the walk. The button only shows once location is allowed,
 * and the walk service checks it again. Notifications are asked for by the map's banner, not here.
 */
@Composable
fun rememberStartWalk(start: (Context) -> Unit = WalkService::start): () -> Unit {
    val context = LocalContext.current
    return remember(context) { { start(context) } }
}
