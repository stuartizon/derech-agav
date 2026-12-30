package com.derechagav.stories

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DownloadProgressTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var now = 0L
    private var appIsOpen = true
    private val inForeground = mutableListOf<Notification>()

    @Before
    fun allowNotifications() = shadowOf(app).grantPermissions(POST_NOTIFICATIONS)

    private fun progress(first: Boolean) = DownloadProgress(app, first, { appIsOpen }, inForeground::add, clock = { now })

    private fun shown() = shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications

    @Test
    fun `the first download shows its progress in the foreground`() {
        progress(first = true).onProgress(0, 1819)

        assertEquals("Downloading stories", inForeground.single().extras.getString(Notification.EXTRA_TITLE))
        assertTrue(shown().isEmpty())
    }

    @Test
    fun `an update shows how many of its new recordings it has`() {
        val progress = progress(first = false)

        progress.onProgress(0, 4)
        now += 2_000
        progress.onProgress(1, 4)

        val notification = shown().single()
        assertEquals("Updating stories", notification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("1 of 4", notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString())
        assertEquals(4, notification.extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertEquals(1, notification.extras.getInt(Notification.EXTRA_PROGRESS))
    }

    @Test
    fun `an update goes into the foreground too, so it carries on when you leave the app`() {
        progress(first = false).onProgress(1, 4)

        assertEquals("Updating stories", inForeground.single().extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun `a download that starts in the background goes into the foreground once the app is opened, and stays there`() {
        appIsOpen = false
        val progress = progress(first = false)
        progress.onProgress(1, 4)
        assertTrue(inForeground.isEmpty())
        assertEquals(1, shown().size)

        now += 2_000
        appIsOpen = true
        progress.onProgress(2, 4)
        assertEquals(1, inForeground.size)

        now += 2_000
        appIsOpen = false
        progress.onProgress(3, 4)
        assertEquals(2, inForeground.size)
    }

    @Test
    fun `an update that carries on after stopping shows the count it had reached`() {
        progress(first = false).onProgress(3, 4)

        assertEquals("3 of 4", shown().single().extras.getCharSequence(Notification.EXTRA_TEXT).toString())
    }

    @Test
    fun `an update with no new recordings shows nothing`() {
        progress(first = false).onProgress(0, 0)

        assertTrue(shown().isEmpty())
        assertTrue(inForeground.isEmpty())
    }

    @Test
    fun `an update's notification goes when it ends`() {
        val progress = progress(first = false)
        progress.onProgress(0, 4)
        assertEquals(1, shown().size)

        progress.ended()

        assertTrue(shown().isEmpty())
    }
}
