package com.derechagav.stories

/** An update downloading, [done] of its [total] new recordings and images, or all of them [waitingForWiFi]. */
data class StoryUpdate(val done: Int, val total: Int, val waitingForWiFi: Boolean = false)

/**
 * The update downloading, if any: newer stories, once the stories are [complete] on the phone,
 * with new recordings and images, [done] of [total] of them here. Checking the manifest, with
 * nothing new to download, isn't one. Where they may not download, off Wi-Fi unless the app
 * [usesMobileData], those left wait for Wi-Fi. Otherwise it's still downloading between tries.
 */
fun storyUpdate(complete: Boolean, done: Int, total: Int, connection: Connection, usesMobileData: Boolean): StoryUpdate? = when {
    !complete || total == 0 -> null
    usesMobileData || connection == Connection.WiFi -> StoryUpdate(done, total)
    done < total -> StoryUpdate(done = 0, total = total - done, waitingForWiFi = true)
    else -> null
}
