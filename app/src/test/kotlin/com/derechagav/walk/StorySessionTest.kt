package com.derechagav.walk

import android.content.Intent
import android.media.MediaMetadata
import android.media.session.PlaybackState
import android.os.Looper
import android.view.KeyEvent
import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Story
import com.derechagav.stories.recordedStory
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StorySessionTest {

    private val dizengoff = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv, ".repeat(20))

    private var stopped = false
    private var onPosition: (Long) -> Unit = {}

    private val narrator = object : Narrator {
        override fun speak(
            story: Story,
            fromMillis: Long,
            onPosition: (Long) -> Unit,
            onPaused: () -> Unit,
            onDone: () -> Unit,
        ) {
            stopped = false
            this@StorySessionTest.onPosition = onPosition
        }

        override fun stop() {
            stopped = true
        }
    }

    private val playback = Playback(narrator)
    private var interactions = 0
    private val session = StorySession(RuntimeEnvironment.getApplication(), playback, onUserInteraction = { interactions++ })

    @After
    fun tearDown() = session.release()

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Plays Dizengoff's story, as walking onto Dizengoff would. */
    private fun playDizengoff() {
        playback.onStreet(dizengoff, "Dizengoff Street")
        idle()
    }

    @Test
    fun `reports lock screen and earbud buttons as user interactions, but not for a story starting by itself`() {
        playDizengoff()
        assertEquals(0, interactions)

        press(KeyEvent.KEYCODE_HEADSETHOOK)
        assertEquals(1, interactions)

        for (button in listOf<() -> Unit>(
            { session.callback.onPlay() },
            { session.callback.onPause() },
            { session.callback.onSkipToNext() },
            { session.callback.onSkipToPrevious() },
            { session.callback.onSeekTo(1_000) },
        )) {
            val before = interactions
            button()
            assertTrue(interactions > before)
        }
    }

    /** A long story for a street walked onto after Dizengoff. */
    private val lassalle = recordedStory(id = 1148, name = "Ferdinand Lassalle", text = "A German socialist, ".repeat(20))

    /** Walks onto Lassalle, adding its story to the walk's. */
    private fun walkOntoLassalle() {
        playback.onStreet(lassalle, "Lassalle")
        idle()
    }

    private fun press(keyCode: Int) {
        val event = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        session.callback.onMediaButtonEvent(Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(Intent.EXTRA_KEY_EVENT, event))
        idle()
    }

    @Test
    fun `before a story, the lock screen has nothing to show`() {
        idle()

        assertEquals(PlaybackState.STATE_NONE, session.state.state)
    }

    @Test
    fun `while a story plays, the lock screen shows the street over the app's name, and how long the story is`() {
        playDizengoff()

        assertEquals(PlaybackState.STATE_PLAYING, session.state.state)
        val metadata = session.metadata!!
        assertEquals("Dizengoff Street", metadata.getString(MediaMetadata.METADATA_KEY_TITLE))
        // The phone shows "Unknown" on the lock screen if there's no second line.
        assertEquals("Derech Agav", metadata.getString(MediaMetadata.METADATA_KEY_ARTIST))
        assertEquals(playback.nowPlaying!!.durationSeconds * 1000L, metadata.getLong(MediaMetadata.METADATA_KEY_DURATION))
        assertNotNull(metadata.getBitmap(MediaMetadata.METADATA_KEY_ART))
    }

    @Test
    fun `the lock screen has play, pause, Previous, Next and its progress bar, with no End walk`() {
        playDizengoff()

        assertEquals(emptyList<PlaybackState.CustomAction>(), session.state.customActions)
        assertEquals(
            PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT,
            session.state.actions,
        )
    }

    @Test
    fun `Next on the lock screen skips to the end of the newest story`() {
        playDizengoff()

        session.callback.onSkipToNext()
        idle()

        assertEquals("Dizengoff Street", session.metadata!!.getString(MediaMetadata.METADATA_KEY_TITLE))
        assertTrue(playback.nowPlaying!!.finished)
    }

    @Test
    fun `Next on the lock screen plays the next story`() {
        playDizengoff()
        walkOntoLassalle()

        session.callback.onSkipToNext()
        idle()

        assertEquals("Lassalle", session.metadata!!.getString(MediaMetadata.METADATA_KEY_TITLE))
    }

    @Test
    fun `Previous on the lock screen goes back a story within the first 3 seconds`() {
        playDizengoff()
        walkOntoLassalle()
        playback.next()
        onPosition(3_000)

        session.callback.onSkipToPrevious()
        idle()

        assertEquals(dizengoff, playback.nowPlaying!!.story)
    }

    @Test
    fun `Previous on the lock screen starts the story again more than 3 seconds in, and plays it`() {
        playDizengoff()
        walkOntoLassalle()
        playback.next()
        onPosition(3_001)
        playback.pause()

        session.callback.onSkipToPrevious()
        idle()

        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertEquals(0, playback.nowPlaying!!.elapsedSeconds)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `the earbuds' next and previous move through the walk's stories`() {
        playDizengoff()
        walkOntoLassalle()

        press(KeyEvent.KEYCODE_MEDIA_NEXT)
        assertEquals(lassalle, playback.nowPlaying!!.story)

        press(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        assertEquals(dizengoff, playback.nowPlaying!!.story)
    }

    @Test
    fun `dragging the lock screen's progress bar moves the story`() {
        playDizengoff()

        session.callback.onSeekTo(30_000)
        idle()

        assertEquals(30, playback.nowPlaying!!.elapsedSeconds)
        assertEquals(30_000L, session.state.position)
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
    fun `the lock screen shows exactly how far into the story it is`() {
        playDizengoff()

        onPosition(10_400)
        idle()

        assertEquals(10_400L, session.state.position)
    }

    @Test
    fun `while the story plays on as expected, the lock screen moves its bar on by itself`() {
        playDizengoff()
        val started = session.state

        // The player says how far in it is every quarter of a second. Telling the lock screen
        // each time, it would jump its bar back to that and run on again, in jerks.
        repeat(8) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250))
            onPosition((it + 1) * 250L)
            idle()
        }

        assertSame(started, session.state)
    }
}
