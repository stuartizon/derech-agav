package com.derechagav.stories

/** An update downloading: [done] of its [total] new recordings and pictures. */
data class StoryUpdate(val done: Int, val total: Int)

/**
 * The update downloading, if any: a download that's [running] once the stories are [complete] on
 * the phone, with new recordings and pictures to download, [done] of [total]. Checking the manifest, with
 * nothing new to download, isn't one.
 */
fun storyUpdate(complete: Boolean, running: Boolean, done: Int, total: Int): StoryUpdate? =
    if (complete && running && total > 0) StoryUpdate(done, total) else null
