package com.derechagav.stories

/** An update downloading, [done] of its [total] new recordings and pictures, or all of them [waitingForWiFi]. */
data class StoryUpdate(val done: Int, val total: Int, val waitingForWiFi: Boolean = false)

/**
 * The update downloading, if any: a download that's [running] once the stories are [complete] on
 * the phone, with new recordings and pictures to download, [done] of [total]. Checking the manifest, with
 * nothing new to download, isn't one. Not running, newer stories whose [waiting] recordings and pictures
 * haven't downloaded are an update waiting for Wi-Fi.
 */
fun storyUpdate(complete: Boolean, running: Boolean, done: Int, total: Int, waiting: Int = 0): StoryUpdate? = when {
    !complete -> null
    running -> if (total > 0) StoryUpdate(done, total) else null
    waiting > 0 -> StoryUpdate(done = 0, total = waiting, waitingForWiFi = true)
    else -> null
}
