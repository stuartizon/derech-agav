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
import com.derechagav.stories.Story
import com.derechagav.streets.Fix
import com.derechagav.streets.Street
import com.derechagav.streets.StreetDetector

/**
 * A walk. While one is [inProgress], each street you walk onto plays its story through
 * [playback], following the rules of [Playback]. Outside a walk nothing plays by itself.
 *
 * A story plays only once the [StreetDetector] is sure of your street, as playing one unlocks its
 * street. Until then, before the walk's first story, it offers the streets you might be on as
 * [choices], until you [choose] one or it becomes sure. People usually start a walk standing
 * still, and standing still the detector never becomes sure, so they'd otherwise wait for nothing.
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

    private var startedBefore by mutableIntStateOf(0)

    /**
     * How many streets' stories have started on this walk, or on the last one once it's ended.
     * Playing a street's story again doesn't count it twice.
     */
    val storiesHeard: Int get() = playback.started.drop(startedBefore).distinct().size

    /**
     * How many whole minutes it's been since this walk's first story started, as the walk only
     * really begins then. None before it.
     */
    fun minutes(): Int = firstStoryAt?.let { ((clock() - it) / 60_000L).toInt() } ?: 0

    private var firstStoryAt: Long? = null

    /** Notes when the first story starts. */
    private fun noteFirstStory() {
        if (firstStoryAt == null && storiesHeard > 0) firstStoryAt = clock()
    }

    /** Whether the walk is still finding where you are: it has had no fix accurate enough to use. */
    var finding by mutableStateOf(false)
        private set

    /**
     * Whether the walk has found you, but not near a street yet, so it has no streets to offer:
     * in the middle of a park, say.
     */
    var offStreet by mutableStateOf(false)
        private set

    private var streets: List<Street>? = null
    private var stories: Stories? = null
    private var detector: StreetDetector? = null
    private var street: Street? by mutableStateOf(null)

    /**
     * The streets whose stories have started since the app opened, on walks or not, by Hebrew
     * name. Playing a street's story unlocks it, so these are colored in on the map. They aren't
     * kept once the app closes yet.
     */
    val heardStreets: Set<String> get() = playback.started.toSet()

    /** The street you're on, by Hebrew name, while a walk is in progress and knows it. */
    val currentStreet: String? get() = street?.takeIf { inProgress }?.name

    /**
     * Whether the story playing is its street's first, so the street has just been added to your
     * collection.
     */
    val justAdded: Boolean get() {
        val id = playback.nowPlaying?.streetId ?: return false
        return playback.started.lastOrNull() == id && playback.started.indexOf(id) == playback.started.lastIndex
    }

    /** Plays the story of a [street] picked on the map, at once, which colors it in too. */
    fun playFromMap(street: Street, story: Story) = playback.play(story, street.nameEn ?: street.name, street.name)

    /**
     * Starts a walk, which is in progress at once. It listens for streets once the street shapes
     * and stories have loaded, unless it has ended by then.
     */
    suspend fun start() {
        if (inProgress) return
        firstStoryAt = null
        startedBefore = playback.started.size
        inProgress = true
        finding = true
        val streets = streets ?: loadStreets().also { streets = it }
        if (stories == null) stories = loadStories()
        if (inProgress && detector == null) detector = StreetDetector(streets)
    }

    /** Takes the phone's next GPS fix, and plays the story of a street once you're on it. */
    fun onFix(fix: Fix) {
        val detector = detector ?: return
        val found = detector.update(fix)
        choices = choicesFrom(detector)
        if (fix.accuracy == null || fix.accuracy <= StreetDetector.MAX_ACCURACY) finding = false
        offStreet = !finding && detector.current == null && detector.nearby.isEmpty()
        if (found == null || found.name == street?.name) return
        street = found
        playback.onStreet(stories?.forStreet(found.name), found.nameEn ?: found.name, found.name)
        noteFirstStory()
    }

    /**
     * The streets with a story you might be on, the likeliest first, while the walk can't tell
     * which before its first story. Otherwise empty.
     */
    var choices: List<StreetChoice> by mutableStateOf(emptyList())
        private set

    /** Plays the story of the street in [choice], as you've said you're on it. */
    fun choose(choice: StreetChoice) {
        choices = emptyList()
        street = choice.street
        playback.play(choice.story, choice.street.nameEn ?: choice.street.name, choice.street.name)
        noteFirstStory()
    }

    /**
     * The streets to offer from those nearby, keeping the order of those already offered while
     * they're the same streets, so they don't move under your finger as the scores change.
     */
    private fun choicesFrom(detector: StreetDetector): List<StreetChoice> {
        if (detector.current != null || storiesHeard > 0) return emptyList()
        val nearby = detector.nearby.mapNotNull { street ->
            stories?.forStreet(street.name)?.let { StreetChoice(street, it) }
        }
        return if (nearby.toSet() == choices.toSet()) choices else nearby
    }

    /** Ends the walk, stopping the story and emptying the player, as the walk is over. */
    fun end() {
        inProgress = false
        detector = null
        street = null
        choices = emptyList()
        finding = false
        offStreet = false
        playback.stop()
    }
}

/** The app's [Walk]. */
@Composable
fun rememberWalk(): Walk = (LocalContext.current.applicationContext as DerechAgavApplication).walk
