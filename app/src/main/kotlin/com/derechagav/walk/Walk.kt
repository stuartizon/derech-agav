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
import com.derechagav.stories.WalkStory
import com.derechagav.streets.CityLimit
import com.derechagav.streets.Fix
import com.derechagav.streets.LatLon
import com.derechagav.streets.Street
import com.derechagav.streets.StreetDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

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
 * loads the street shapes with [loadStreets] the first time a walk needs them, and the stories
 * with [loadStories] as each walk starts, and between walks when asked to [refreshStories], so
 * stories updated since the last walk play on this one. They never change during a walk. It tells
 * the time with [clock], in milliseconds.
 *
 * The city limit comes with the street shapes, from [loadCityLimit]. Once a fix puts you
 * [outside] Tel Aviv, even allowing for how far off it could be, the story you're hearing plays
 * to the end but no new street is found, as there are none out there, until a fix puts you back
 * inside. A wild fix in another city counts the same, so it never moves you there.
 *
 * Each street whose story starts is saved in [walked], in [scope], so it stays colored in once
 * the app closes, unless you [resetProgress].
 *
 * A walk ends by itself, when asked to [endIfStill], once you've stayed in one place for
 * [Stillness.LIMIT_MILLIS] and not used the app for as long either, so one you've forgotten
 * doesn't run the battery down.
 *
 * Ending a walk after its first story sums it up in [summary], until it's dismissed or the next
 * walk starts. It's kept only while the app runs, so a summary never turns up later.
 */
class Walk(
    val playback: Playback,
    private val loadStreets: suspend () -> List<Street>,
    private val loadStories: suspend () -> Stories,
    private val walked: WalkedStreets,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val loadCityLimit: suspend () -> CityLimit? = { null },
    private val stillLimitMillis: Long = Stillness.LIMIT_MILLIS,
) {
    init {
        playback.onStart = ::saveWalked
    }

    /** Whether a walk is in progress. */
    var inProgress by mutableStateOf(false)
        private set

    private var startedBefore by mutableIntStateOf(0)

    /**
     * How many streets' stories have started on this walk, or on the last one once it's ended.
     * Playing a street's story again doesn't count it twice.
     */
    val storiesHeard: Int get() = playback.started.drop(startedBefore).map { it.story.id }.distinct().size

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

    /** What the last walk came to, from when it ends until it's dismissed, or null. */
    var summary: WalkSummary? by mutableStateOf(null)
        private set

    /** The streets walked before this walk, so the summary can tell which are new. */
    private var walkedBeforeWalk: Set<Int> = emptySet()

    /** The streets this walk has found you on, by ID, whether or not their stories have started. */
    private var streetsOnWalk: Set<Int> = emptySet()

    /** Whether the last fix put you outside Tel Aviv, while a walk is in progress. */
    var outside by mutableStateOf(false)
        private set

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

    /**
     * The stories on the phone, once they've loaded: the ones this walk tells, during a walk. The
     * app's screens show these too, as switching to newer ones deletes the files the old ones used.
     */
    var stories: Stories? by mutableStateOf(null)
        private set

    /** Held while the stories load, so a walk starting meanwhile waits, and then has the newest. */
    private val loadingStories = Mutex()

    /**
     * Loads the stories again, newer ones if they've downloaded. During a walk, or while its
     * [summary] still shows its stories, it does nothing, so they never change under it.
     */
    suspend fun refreshStories() = loadingStories.withLock {
        if (betweenWalks) stories = loadStories()
    }

    /** Whether there's no walk in progress, and the last one's [summary] has been dismissed. */
    val betweenWalks: Boolean get() = !inProgress && summary == null

    private var detector: StreetDetector? = null
    private var street: Street? = null

    /** How long you've stayed in one place on this walk. */
    private var stillness = Stillness(clock())

    /** When you last used the app, or its controls on the lock screen or earbuds. */
    private var lastInteractionAt = 0L

    /** Notes that you've just used the app, so the walk doesn't end by itself soon after. */
    fun onUserInteraction() {
        lastInteractionAt = clock()
    }

    /** The IDs of the streets walked before the app opened, once [loadWalked] has read them. */
    private var walkedBefore: Set<Int> by mutableStateOf(emptySet())

    /**
     * The streets you've walked, by ID: those whose stories have started on walks since
     * the app opened, and those walked before it, once [loadWalked] has read them. Playing a
     * street's story counts as walking it, so these are colored in on the map, the one you're on
     * included.
     */
    val visitedStreets: Set<Int>
        get() = walkedBefore + playback.started.drop(startedBeforeReset).mapNotNull { it.streetId }

    /** How many stories had started when progress was last reset, as those streets no longer count. */
    private var startedBeforeReset by mutableIntStateOf(0)

    /**
     * Forgets every street you've walked, on the phone too, so none is colored in on the map.
     * A walk in progress ends first, as its stories would otherwise stay in its list to go back to.
     */
    suspend fun resetProgress() {
        if (inProgress) end()
        summary = null
        walkedBefore = emptySet()
        startedBeforeReset = playback.started.size
        walked.clear()
    }

    /** Reads the streets walked before the app opened, by ID. */
    suspend fun loadWalked() {
        walkedBefore = walked.all().keys
    }

    /** Saves the street of [story], which has just started, as walked today. */
    private fun saveWalked(story: WalkStory) {
        val id = story.streetId ?: return
        val today = Instant.ofEpochMilli(clock()).atZone(ZoneId.systemDefault()).toLocalDate()
        scope.launch { walked.add(id, today) }
    }

    /** The streets, read from the street shapes the first time they're needed. */
    suspend fun streets(): List<Street> = streets ?: loadStreets().also { streets = it }

    private var city: CityLimit? = null
    private var cityLoaded = false

    /** The city limit, read the first time it's needed, or null if the street shapes have none. */
    suspend fun cityLimit(): CityLimit? {
        if (!cityLoaded) {
            city = loadCityLimit()
            cityLoaded = true
        }
        return city
    }

    /**
     * Starts a walk, which is in progress at once. It listens for streets once the street shapes
     * and stories have loaded, unless it has ended by then.
     */
    suspend fun start() {
        if (inProgress) return
        firstStoryAt = null
        summary = null
        walkedBeforeWalk = visitedStreets
        streetsOnWalk = emptySet()
        startedBefore = playback.started.size
        stillness = Stillness(clock())
        inProgress = true
        finding = true
        val streets = streets()
        cityLimit()
        loadingStories.withLock { stories = loadStories() }
        if (inProgress && detector == null) detector = StreetDetector(streets)
    }

    /** Takes the phone's next GPS fix, and plays the story of a street once you're on it. */
    fun onFix(fix: Fix) {
        stillness.onFix(fix, clock())
        val detector = detector ?: return
        if (isOutside(fix)) {
            choices = emptyList()
            return
        }
        val found = detector.update(fix)
        choices = choicesFrom(detector)
        if (fix.accuracy == null || fix.accuracy <= StreetDetector.MAX_ACCURACY) finding = false
        offStreet = !finding && detector.current == null && detector.nearby.isEmpty()
        if (found == null || found == street) return
        street = found
        streetsOnWalk = streetsOnWalk + listOfNotNull(found.id)
        playback.onStreet(stories?.forStreet(found), found.nameEn ?: found.name, found.id)
        noteFirstStory()
    }

    /**
     * Notes whether [fix] puts you outside the city. Only a fix that's further out than it could
     * be off by does, and only one inside the city brings you back, so a fix near the city limit
     * that could be either way leaves it as it was.
     */
    private fun isOutside(fix: Fix): Boolean {
        val city = city ?: return false
        val metres = city.metresOutside(LatLon(fix.latitude, fix.longitude))
        if (metres > (fix.accuracy ?: 0f)) outside = true else if (metres == 0.0) outside = false
        return outside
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
        streetsOnWalk = streetsOnWalk + listOfNotNull(choice.street.id)
        playback.play(choice.story, choice.street.nameEn ?: choice.street.name, choice.street.id)
        noteFirstStory()
    }

    /**
     * The streets to offer from those nearby, keeping the order of those already offered while
     * they're the same streets, so they don't move under your finger as the scores change.
     */
    private fun choicesFrom(detector: StreetDetector): List<StreetChoice> {
        if (detector.current != null || storiesHeard > 0) return emptyList()
        val nearby = detector.nearby.mapNotNull { street ->
            stories?.forStreet(street)?.let { StreetChoice(street, it) }
        }
        return if (nearby.toSet() == choices.toSet()) choices else nearby
    }

    /**
     * Ends the walk, stopping the story and emptying the player, as the walk is over, and sums it
     * up if any story started on it.
     */
    fun end() = end(byItself = false)

    /**
     * Ends the walk if you've stayed in one place, without using the app, for long enough, and
     * says whether it did. A story that's playing gets to finish first, as one can still start by
     * itself if you step onto another street nearby.
     */
    fun endIfStill(): Boolean {
        if (!inProgress || millisUntilStill() > 0) return false
        end(byItself = true)
        return true
    }

    /**
     * How long, in milliseconds, until it's worth asking the walk to [endIfStill], if you don't
     * move or use the app meanwhile. Once only a playing story keeps it going, that's a minute at
     * a time.
     */
    fun millisUntilStill(): Long {
        val left = maxOf(stillness.since, lastInteractionAt) + stillLimitMillis - clock()
        val playing = playback.nowPlaying?.playing == true
        return left.coerceAtLeast(if (playing) PLAYING_RECHECK_MILLIS else 0)
    }

    private fun end(byItself: Boolean) {
        if (inProgress && storiesHeard > 0) summary = summarize(byItself)
        inProgress = false
        detector = null
        street = null
        choices = emptyList()
        finding = false
        offStreet = false
        outside = false
        playback.stop()
    }

    /** Forgets the last walk's summary, once it's been seen. */
    fun dismissSummary() {
        summary = null
    }

    /**
     * Sums up this walk, which may have ended [byItself]: every street it found you on, even
     * those whose stories it skipped, and the stories met for the first time. A story is new only if none of its streets was walked before,
     * so walking a second street named after someone already met doesn't count as meeting them again.
     */
    private fun summarize(byItself: Boolean): WalkSummary {
        val heard = playback.started.drop(startedBefore)
        val heardStreets = heard.mapNotNull { it.streetId }.toSet()
        val newStreets = heardStreets.filter { it !in walkedBeforeWalk }.toSet()
        val newStories = heard.filter { it.streetId in newStreets }.map { it.story }.distinctBy { it.id }
            .filter { story -> stories?.streetsOf(story).orEmpty().none { it in walkedBeforeWalk } }
        return WalkSummary(minutes(), (streetsOnWalk + heardStreets).size, newStories, byItself)
    }

    private companion object {
        /** How often to see if a playing story has finished, once you've stopped moving. */
        const val PLAYING_RECHECK_MILLIS = 60_000L
    }
}

/** The app's [Walk]. */
@Composable
fun rememberWalk(): Walk = (LocalContext.current.applicationContext as DerechAgavApplication).walk
