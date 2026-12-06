package com.derechagav.walk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay

/**
 * How a walk in progress is going: the whole [minutes] since it started, the [storiesHeard], and
 * the streets you might be on, as [choices], while it can't tell which before its first story,
 * whether it's still [finding] where you are, whether it's found you, but [offStreet], and whether
 * the story playing has [justAdded] its street to your collection.
 */
data class WalkProgress(
    val minutes: Int,
    val storiesHeard: Int,
    val choices: List<StreetChoice> = emptyList(),
    val finding: Boolean = false,
    val offStreet: Boolean = false,
    val justAdded: Boolean = false,
)

/**
 * How [walk] is going, counting up the minutes as they pass, or null when no walk is in
 * progress.
 */
@Composable
fun rememberWalkProgress(walk: Walk): WalkProgress? {
    if (!walk.inProgress) return null
    val minutes by produceState(walk.minutes(), walk) {
        while (true) {
            value = walk.minutes()
            delay(TICK_MILLIS)
        }
    }
    return WalkProgress(minutes, walk.storiesHeard, walk.choices, walk.finding, walk.offStreet, walk.justAdded)
}

/** How often the minutes are checked, so the count goes up within a second of each minute. */
private const val TICK_MILLIS = 1_000L
