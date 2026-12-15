package com.derechagav.notifications

import android.content.Context

/** Stand-in, so the tests compile and fail for the right reason. */
class NotificationsAsk(context: Context) {
    fun shouldAsk(): Boolean = false

    fun answered() {}
}
