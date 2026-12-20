package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.stories.Story

/**
 * What you've collected: the [stories] you've heard, newest first, and how many [streets] you've
 * colored in, with how many there are of each to collect, [allStories] and [allStreets].
 */
data class Collected(val stories: List<Story>, val streets: Int, val allStories: Int, val allStreets: Int) {

    companion object {
        /**
         * What you've collected from the streets [walked], by ID in the order they were first
         * walked, and their [stories]. A story told on several streets counts once, from the
         * first of them you walked.
         */
        fun of(walked: Collection<Int>, stories: Stories): Collected = Collected(
            stories = walked.mapNotNull(stories::forStreetId).distinctBy { it.id }.reversed(),
            streets = walked.size,
            allStories = stories.storyCount,
            allStreets = stories.streetCount,
        )
    }
}
