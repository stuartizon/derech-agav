package com.derechagav.stories

/** An update downloading: [done] of its [total] new recordings. */
data class StoryUpdate(val done: Int, val total: Int)

/** Stand-in, so the tests compile and fail for the right reason. */
fun storyUpdate(complete: Boolean, running: Boolean, done: Int, total: Int): StoryUpdate? = null
