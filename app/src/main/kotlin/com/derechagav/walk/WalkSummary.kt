package com.derechagav.walk

import com.derechagav.stories.Story

/**
 * What a walk came to, summed up as it ends: how many [minutes] it took from its first story,
 * how many [streets] were walked, how many of those were [newStreets], colored in for the first
 * time, and the [newStories], those met for the first time, in the order they were met. It says
 * whether the walk [endedByItself], as you'd stopped moving.
 */
data class WalkSummary(
    val minutes: Int,
    val streets: Int,
    val newStreets: Int,
    val newStories: List<Story>,
    val endedByItself: Boolean = false,
) {

    /** The new stories, those with a picture first, so the faces shown are faces where they can be. */
    val faces: List<Story> get() = newStories.sortedBy { it.picture == null }
}
