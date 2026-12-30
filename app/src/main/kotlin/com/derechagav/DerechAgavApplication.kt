package com.derechagav

import android.app.Application
import com.derechagav.settings.Settings
import com.derechagav.stories.Playback
import com.derechagav.stories.RecordingPlayer
import com.derechagav.stories.StoryDownloads
import com.derechagav.stories.WorkStoryDownloads
import com.derechagav.stories.checkStoriesAfterAppUpdate
import com.derechagav.stories.loadStories
import com.derechagav.streets.loadCityLimit
import com.derechagav.streets.loadStreetShapes
import com.derechagav.walk.PastWalks
import com.derechagav.walk.Walk
import com.derechagav.walk.WalkedStreets
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** The app, which holds what lasts as long as its process, whether or not a screen is showing. */
class DerechAgavApplication : Application() {

    /** Checks the stories first, before anything can read them. */
    override fun onCreate() {
        super.onCreate()
        checkStoriesAfterAppUpdate(this)
    }

    private var currentWalk: Walk? = null

    /** Work that lasts as long as the app, such as saving the streets you've walked. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The download of the stories' recordings, which carries on in the background. */
    val storyDownloads: StoryDownloads by lazy { WorkStoryDownloads(this, settings, scope) }

    /** The app's settings, kept on the phone. */
    val settings: Settings by lazy { Settings(dataStoreFile("settings.json"), scope) }

    /**
     * Plays stories again from their cards in My Tel Aviv. It's apart from the walk's player, so
     * they don't count as walking their streets, or show on the map or the lock screen.
     */
    val replays: Playback by lazy { Playback(RecordingPlayer(this)) }

    /**
     * The walk, shared by the app's screens and the walk service, so stories carry on with the
     * screen off. It plays stories' recordings, and keeps the streets you've walked and the walks
     * you've finished in files of the app's own. Tests can swap in one with stand-ins.
     */
    var walk: Walk
        get() = currentWalk ?: Walk(
            playback = Playback(RecordingPlayer(this)),
            loadStreets = { loadStreetShapes(this) },
            loadStories = { loadStories(this) },
            walked = WalkedStreets(dataStoreFile("walked-streets.json"), scope),
            pastWalks = PastWalks(dataStoreFile("past-walks.json"), scope),
            scope = scope,
            loadCityLimit = { loadCityLimit(this) },
        ).also { currentWalk = it }
        set(value) {
            currentWalk = value
        }
}
