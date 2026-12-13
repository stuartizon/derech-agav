package com.derechagav.stories



/** What the player's buttons do. */
class PlayerControls(
    val onPlayPause: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
    val onSeek: (progress: Float) -> Unit = {},
)
