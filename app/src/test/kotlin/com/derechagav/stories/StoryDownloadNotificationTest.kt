package com.derechagav.stories

import android.app.Notification
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.derechagav.MainActivity
import com.derechagav.opensAbout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoryDownloadNotificationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `says how many stories it has of how many, and about how long is left`() {
        assertEquals("312 of 1,819, about 4 minutes left", downloadProgressText(context, done = 312, total = 1819, minutesLeft = 4))
        assertEquals("1,800 of 1,819, about 1 minute left", downloadProgressText(context, done = 1800, total = 1819, minutesLeft = 1))
        assertEquals("1,815 of 1,819, less than a minute left", downloadProgressText(context, done = 1815, total = 1819, minutesLeft = 0))
    }

    @Test
    fun `says only how many it has until it knows how long is left`() {
        assertEquals("3 of 1,819", downloadProgressText(context, done = 3, total = 1819, minutesLeft = null))
    }

    @Test
    fun `works out how long is left from how fast it's been going`() {
        // 100 recordings in 2 minutes, so 400 more take 8.
        assertEquals(8, minutesLeft(doneSoFar = 100, millisSoFar = TimeUnit.MINUTES.toMillis(2), left = 400))
        // Rounds up, so it never says less than a minute while a minute is left.
        assertEquals(1, minutesLeft(doneSoFar = 100, millisSoFar = TimeUnit.SECONDS.toMillis(30), left = 150))
        assertEquals(0, minutesLeft(doneSoFar = 100, millisSoFar = TimeUnit.SECONDS.toMillis(30), left = 0))
    }

    @Test
    fun `doesn't guess how long is left from the first few recordings`() {
        assertNull(minutesLeft(doneSoFar = 2, millisSoFar = TimeUnit.SECONDS.toMillis(1), left = 1800))
    }

    @Test
    fun `the notification shows the progress, and can't be swiped away while downloading`() {
        val notification = storyDownloadNotification(context, done = 312, total = 1819, minutesLeft = 4)

        assertEquals("Downloading stories", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("312 of 1,819, about 4 minutes left", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(1819, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertEquals(312, notification.extras.getInt(Notification.EXTRA_PROGRESS))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
    }

    @Test
    fun `tapping an update's notification opens About`() {
        val notification = storyUpdateNotification(context, done = 1, total = 4)

        val opened = shadowOf(notification.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, opened.component?.className)
        assertTrue(opensAbout(opened))
    }

    @Test
    fun `tapping the first download's notification opens the map, where its card is`() {
        val notification = storyDownloadNotification(context, done = 312, total = 1819, minutesLeft = 4)

        val opened = shadowOf(notification.contentIntent).savedIntent
        assertEquals(MainActivity::class.java.name, opened.component?.className)
        assertFalse(opensAbout(opened))
    }
}
