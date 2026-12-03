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
 * A story plays only once the [StreetDetector] is sure of your street, as playing one unlocks its
 * street. Starting mid-block, that's within seconds. At a corner it can take much longer, so if
 * it still isn't sure [CHOICE_DELAY_MILLIS] after the first fix near a street, the walk offers the
 * streets you might be on as [choices], until you [choose] one or it becomes sure.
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
        val detector = detector ?: return
        val found = detector.update(fix)
        choices = choicesFrom(detector)
        if (found == null || found.name == street?.name) return
        street = found
        playback.onStreet(stories?.forStreet(found.name), found.nameEn ?: found.name)
    }

    /**
     * The streets with a story you might be on, the likeliest first, while the walk can't tell
     * which before its first story. Otherwise empty.
     */
    var choices: List<StreetChoice> by mutableStateOf(emptyList())
        private set

    private var firstFixNearStreetAt: Long? = null

    /** Plays the story of the street in [choice], as you've said you're on it. */
    fun choose(choice: StreetChoice) {
        choices = emptyList()
        street = choice.street
        playback.play(choice.story, choice.street.nameEn ?: choice.street.name)
    }

    /**
     * The streets to offer from those nearby, keeping the order of those already offered while
     * they're the same streets, so they don't move under your finger as the scores change.
     */
    private fun choicesFrom(detector: StreetDetector): List<StreetChoice> {
        if (detector.current != null || storiesHeard > 0 || detector.nearby.isEmpty()) return emptyList()
        val since = firstFixNearStreetAt ?: clock().also { firstFixNearStreetAt = it }
        if (clock() - since < CHOICE_DELAY_MILLIS) return emptyList()
        val nearby = detector.nearby.mapNotNull { street ->
            stories?.forStreet(street.name)?.let { StreetChoice(street, it) }
        }.take(MAX_CHOICES)
        return if (nearby.toSet() == choices.toSet()) choices else nearby
    }

    /** Ends the walk, stopping the story and emptying the player, as the walk is over. */
    fun end() {
        inProgress = false
        detector = null
        street = null
        choices = emptyList()
        firstFixNearStreetAt = null
        playback.stop()
    }
}

/**
 * How long, in milliseconds, the walk waits to be sure of your street before offering choices.
 * Replaying the recorded walks from each point, a start mid-block is sure in about 7 seconds, so
 * this offers choices at corners without flashing them up on most starts.
 */
const val CHOICE_DELAY_MILLIS = 10_000L

/** The most streets offered to choose from. */
private const val MAX_CHOICES = 3

/** The app's [Walk]. */
@Composable
fun rememberWalk(): Walk = (LocalContext.current.applicationContext as DerechAgavApplication).walk
