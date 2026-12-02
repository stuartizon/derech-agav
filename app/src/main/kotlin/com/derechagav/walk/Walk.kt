package com.derechagav.walk

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.streets.Fix
import com.derechagav.streets.Street

class Walk(
    val playback: Playback,
    private val loadStreets: suspend () -> List<Street>,
    private val loadStories: suspend () -> Stories,
) {
    var inProgress by mutableStateOf(false)
        private set

    suspend fun start() {}

    fun onFix(fix: Fix) {}

    fun end() {}
}

@androidx.compose.runtime.Composable
fun rememberWalk(): Walk =
    (androidx.compose.ui.platform.LocalContext.current.applicationContext as com.derechagav.DerechAgavApplication).walk
