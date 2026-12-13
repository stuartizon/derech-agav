package com.derechagav.stories



/** What the player's buttons do. */
class PlayerControls(
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onPlayAt: (Int) -> Unit = {},
    val onSeek: (progress: Float) -> Unit = {},
)
