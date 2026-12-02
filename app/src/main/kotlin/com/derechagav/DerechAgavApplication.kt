package com.derechagav

import android.app.Application
import com.derechagav.stories.Playback
import com.derechagav.stories.TextToSpeechNarrator
import com.derechagav.stories.loadStories
import com.derechagav.streets.loadStreetShapes
import com.derechagav.walk.Walk

/** The app, which holds what lasts as long as its process, whether or not a screen is showing. */
class DerechAgavApplication : Application() {

    private var currentWalk: Walk? = null

    /**
     * The walk, shared by the app's screens and the walk service, so stories carry on with the
     * screen off. It reads stories aloud with the phone's own text to speech. Tests can swap in
     * one with stand-ins.
     */
    var walk: Walk
        get() = currentWalk ?: Walk(
            playback = Playback(TextToSpeechNarrator(this)),
            loadStreets = { loadStreetShapes(this) },
            loadStories = { loadStories(this) },
        ).also { currentWalk = it }
        set(value) {
            currentWalk = value
        }
}
