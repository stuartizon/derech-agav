package com.derechagav.stories

/** An update downloading: [done] of its [total] new recordings. */
data class StoryUpdate(val done: Int, val total: Int, val waitingForWiFi: Boolean = false)

/**
 * The update downloading, if any: a download that's [running] once the stories are [complete] on
 * the phone, with new recordings to download, [done] of [total]. Checking the manifest, with
 * nothing new to download, isn't one.
 */
fun storyUpdate(complete: Boolean, running: Boolean, done: Int, total: Int, waiting: Int = 0): StoryUpdate? =
    if (complete && running && total > 0) StoryUpdate(done, total) else null
