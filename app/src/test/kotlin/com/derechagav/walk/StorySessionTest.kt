package com.derechagav.walk

import android.content.Intent
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.Looper
import android.view.KeyEvent
import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Story
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorySessionTest {

    private val dizengoff = Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv, ".repeat(20))

    /** Where a stand-in for text to speech was last asked to start reading. */
    private var spokenFrom: Int? = null
    private var stopped = false

    private val narrator = object : Narrator {
        override fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spokenFrom = from
            stopped = false
        }

        override fun stop() {
            stopped = true
        }
    }

    private val playback = Playback(narrator)
    private var walkEnded = false
    private val session = StorySession(RuntimeEnvironment.getApplication(), playback, onEndWalk = { walkEnded = true })

    @After
    fun tearDown() = session.release()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Plays Dizengoff's story, as walking onto Dizengoff would. */
    private fun playDizengoff() {
        playback.onStreet(dizengoff, "Dizengoff Street")
        idle()
    }

    private fun press(keyCode: Int) {
        val event = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        session.callback.onMediaButtonEvent(Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(Intent.EXTRA_KEY_EVENT, event))
        idle()
    }

    private fun customAction(action: String) {
        session.callback.onCustomAction(action, null)
        idle()
    }

    @Test
    fun `before a story, the lock screen has nothing to show`() {
        idle()

        assertEquals(PlaybackState.STATE_NONE, session.state.state)
    }

    @Test
    fun `while a story plays, the lock screen shows the person, the street and how long it is`() {
        playDizengoff()

        assertEquals(PlaybackState.STATE_PLAYING, session.state.state)
        val metadata = session.metadata!!
        assertEquals("Meir Dizengoff", metadata.getString(MediaMetadata.METADATA_KEY_TITLE))
        assertEquals("Dizengoff Street", metadata.getString(MediaMetadata.METADATA_KEY_ARTIST))
        assertEquals(playback.nowPlaying!!.durationSeconds * 1000L, metadata.getLong(MediaMetadata.METADATA_KEY_DURATION))
        assertNotNull(metadata.getBitmap(MediaMetadata.METADATA_KEY_ART))
    }

    @Test
    fun `the lock screen has back and forward 10 seconds and End walk`() {
        playDizengoff()

        assertEquals(
            listOf("Back 10 seconds", "Forward 10 seconds", "End walk"),
            session.state.customActions.map { it.name.toString() },
        )
    }

    @Test
    fun `pausing from the lock screen pauses the story, and play carries on`() {
        playDizengoff()

        session.callback.onPause()
        idle()

        assertTrue(stopped)
        assertEquals(PlaybackState.STATE_PAUSED, session.state.state)

        session.callback.onPlay()
        idle()

        assertEquals(PlaybackState.STATE_PLAYING, session.state.state)
    }

    @Test
    fun `the earbuds' button pauses the story and plays it again`() {
        playDizengoff()

        press(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        assertFalse(playback.nowPlaying!!.playing)

        press(KeyEvent.KEYCODE_HEADSETHOOK)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `forward 10 seconds moves the story and where the lock screen shows it`() {
        playDizengoff()

        customAction(StorySession.ACTION_FORWARD)

        assertEquals(149, spokenFrom) // The start of the word 150 characters in.
        assertEquals(playback.nowPlaying!!.elapsedSeconds * 1000L, session.state.position)
        assertTrue(session.state.position > 0)
    }

    @Test
    fun `back 10 seconds moves the story back`() {
        playDizengoff()
        customAction(StorySession.ACTION_FORWARD)

        customAction(StorySession.ACTION_BACK)

        assertEquals(0, spokenFrom)
    }

    @Test
    fun `End walk on the lock screen ends the walk`() {
        playDizengoff()

        customAction(StorySession.ACTION_END_WALK)

        assertTrue(walkEnded)
    }
}
