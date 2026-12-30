package com.derechagav.walk

/**
 * How a walk in progress is going: the [storiesHeard], and the streets you might be on, as
 * [choices], while it can't tell which before its first story, whether it's still [finding] where
 * you are, and whether it's found you, but [offStreet].
 */
data class WalkProgress(
    val storiesHeard: Int,
    val choices: List<StreetChoice> = emptyList(),
    val finding: Boolean = false,
    val offStreet: Boolean = false,
)

/** How this walk is going, or null when it isn't in progress. */
val Walk.progress: WalkProgress?
    get() = if (inProgress) WalkProgress(storiesHeard, choices, finding, offStreet) else null
