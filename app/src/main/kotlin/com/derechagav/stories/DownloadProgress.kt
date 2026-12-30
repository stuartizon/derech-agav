package com.derechagav.stories

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock

/**
 * Shows how a story download is getting on, in a notification, and runs it [inForeground] with
 * that notification, so it carries on when the user leaves the app. The [first] download's says
 * about how long is left. An update's counts only its new recordings and images, as [onProgress]
 * gives them, and is shown in the ordinary way too, since it can't always go into the foreground.
 * An update with none shows nothing. It changes at most once a second, and an update's goes when
 * it has [ended].
 *
 * Android only lets work go into the foreground when [appIsOpen]. It isn't asked otherwise,
 * because WorkManager takes work that was refused to be in the foreground anyway, and no longer
 * stops it when Android says to.
 */
class DownloadProgress(
    private val context: Context,
    private val first: Boolean,
    private val appIsOpen: () -> Boolean,
    private val inForeground: (Notification) -> Unit,
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) {
    private val started = clock()
    private var doneAtStart: Int? = null
    private var shownAt: Long? = null
    private var isInForeground = false

    fun onProgress(done: Int, total: Int) {
        val before = doneAtStart ?: done.also { doneAtStart = it }
        val now = clock()
        if (shownAt?.let { now - it < 1_000 } == true) return
        if (first) {
            shownAt = now
            val minutes = minutesLeft(done - before, now - started, total - done)
            showInForeground(storyDownloadNotification(context, done, total, minutes))
        } else if (total > 0) {
            shownAt = now
            val notification = storyUpdateNotification(context, done, total)
            notifications().notify(STORY_DOWNLOAD_NOTIFICATION_ID, notification)
            showInForeground(notification)
        }
    }

    private fun showInForeground(notification: Notification) {
        if (!isInForeground && !appIsOpen()) return
        isInForeground = true
        inForeground(notification)
    }

    fun ended() {
        if (!first) notifications().cancel(STORY_DOWNLOAD_NOTIFICATION_ID)
    }

    private fun notifications() = context.getSystemService(NotificationManager::class.java)
}
