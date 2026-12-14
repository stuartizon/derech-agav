package com.derechagav.stories



/** What the player's buttons do. */
class PlayerControls(
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onSeek: (progress: Float) -> Unit = {},
) {
    /**
     * What a Previous button does, as in music apps: more than 3 seconds into the story
     * [nowPlaying], or on the walk's first, it plays the story again from its start, and otherwise
     * it goes back a story.
     */
    fun pressPrevious(nowPlaying: NowPlaying) {
        if (nowPlaying.previousRestarts) {
            onSeek(0f)
            if (!nowPlaying.playing) onPlayPause()
        } else {
            onPrevious()
        }
    }

    /** What a Next button does: goes on a story, or on the walk's newest, skips to its end. */
    fun pressNext(nowPlaying: NowPlaying) {
        if (nowPlaying.hasNext) onNext() else onSeek(1f)
    }
}
