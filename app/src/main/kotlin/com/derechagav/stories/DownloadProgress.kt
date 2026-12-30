package com.derechagav.stories

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.SystemClock

/**
 * Shows how a story download is getting on, in a notification, and runs it [inForeground] with
 * that notification, so it carries on when the user leaves the app. The [first] download's says
 * about how long is left. An update's counts only its new recordings and images, as [onProgress]
 * gives them, and is shown in the ordinary way too, since Android won't let work that starts in
 * the background go into the foreground. An update with none shows nothing. It changes at most
 * once a second, and an update's goes when it has [ended].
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

    fun onProgress(done: Int, total: Int) {
        val before = doneAtStart ?: done.also { doneAtStart = it }
        val now = clock()
        if (shownAt?.let { now - it < 1_000 } == true) return
        if (first) {
            shownAt = now
            val minutes = minutesLeft(done - before, now - started, total - done)
            inForeground(storyDownloadNotification(context, done, total, minutes))
        } else if (total > 0) {
            shownAt = now
            val notification = storyUpdateNotification(context, done, total)
            notifications().notify(STORY_DOWNLOAD_NOTIFICATION_ID, notification)
            inForeground(notification)
        }
    }

    fun ended() {
        if (!first) notifications().cancel(STORY_DOWNLOAD_NOTIFICATION_ID)
    }

    private fun notifications() = context.getSystemService(NotificationManager::class.java)
}
