package com.derechagav.stories

import android.app.Notification
import android.content.Context

/** Stand-in, so the tests compile and fail for the right reason. */
class DownloadProgress(
    private val context: Context,
    private val first: Boolean,
    private val inForeground: (Notification) -> Unit,
    private val clock: () -> Long,
) {
    fun onProgress(done: Int, total: Int) {}

    fun ended() {}
}
