package com.derechagav.walk

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.derechagav.DerechAgavApplication
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.streets.Fix
import com.derechagav.streets.Street
import com.derechagav.streets.StreetDetector

/**
 * A walk. While one is [inProgress], each street you walk onto plays its story through
 * [playback], following the rules of [Playback]. Outside a walk nothing plays by itself.
 *
 * The [WalkService] runs it, feeding it the phone's GPS, so it carries on with the screen off.
 * The app's screens share the same one, to show what's playing and to start and end walks. It
 * loads the street shapes and the stories with [loadStreets] and [loadStories] the first time a
 * walk needs them, and tells the time with [clock], in milliseconds.
 */
class Walk(
    val playback: Playback,
    private val loadStreets: suspend () -> List<Street>,
    private val loadStories: suspend () -> Stories,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /** Whether a walk is in progress. */
    var inProgress by mutableStateOf(false)
        private set

    private var startedAt = 0L
    private var storiesBefore by mutableIntStateOf(0)

    /** How many stories have started on this walk, or on the last one once it's ended. */
    val storiesHeard: Int get() = playback.storiesStarted - storiesBefore

    /** How many whole minutes it's been since this walk started. */
    fun minutes(): Int = ((clock() - startedAt) / 60_000L).toInt()

    private var streets: List<Street>? = null
    private var stories: Stories? = null
    private var detector: StreetDetector? = null
    private var street: Street? = null

    /**
     * Starts a walk, which is in progress at once. It listens for streets once the street shapes
     * and stories have loaded, unless it has ended by then.
     */
    suspend fun start() {
        if (inProgress) return
        startedAt = clock()
        storiesBefore = playback.storiesStarted
        inProgress = true
        val streets = streets ?: loadStreets().also { streets = it }
        if (stories == null) stories = loadStories()
        if (inProgress && detector == null) detector = StreetDetector(streets)
    }

    /** Takes the phone's next GPS fix, and plays the story of a street once you're on it. */
    fun onFix(fix: Fix) {
        val found = detector?.update(fix) ?: return
        if (found.name == street?.name) return
        street = found
        playback.onStreet(stories?.forStreet(found.name), found.nameEn ?: found.name)
    }

    /** The streets to choose from. */
    val choices: List<StreetChoice> = emptyList()

    /** Plays the story of the street in [choice]. */
    fun choose(choice: StreetChoice) {}

    /** Ends the walk, stopping the story and emptying the player, as the walk is over. */
    fun end() {
        inProgress = false
        detector = null
        street = null
        playback.stop()
    }
}

/** The app's [Walk]. */
@Composable
fun rememberWalk(): Walk = (LocalContext.current.applicationContext as DerechAgavApplication).walk
