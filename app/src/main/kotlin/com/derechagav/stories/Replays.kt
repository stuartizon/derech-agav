package com.derechagav.stories

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.derechagav.DerechAgavApplication

/** The app's player for stories opened from their cards in My Tel Aviv, away from a walk. */
@Composable
fun rememberReplays(): Playback = (LocalContext.current.applicationContext as DerechAgavApplication).replays
