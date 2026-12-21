package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.stories.Story
import java.text.Collator
import java.util.Locale

/**
 * What you've collected: the [stories] you've heard, in alphabetical order, and how many [streets] you've
 * colored in, with how many there are of each to collect, [allStories] and [allStreets].
 */
data class Collected(val stories: List<Story>, val streets: Int, val allStories: Int, val allStreets: Int) {

    companion object {
        private val alphabetical: Comparator<Story> =
            compareBy<Story, String>(Collator.getInstance(Locale.ENGLISH).apply { strength = Collator.PRIMARY }) { it.sortName }
                .thenBy { it.id }

        /**
         * What you've collected from the streets [walked], by ID, and their [stories]. A story
         * told on several streets counts once. The stories are sorted by their sort names, as an
         * index would sort them, whatever their case or accents.
         */
        fun of(walked: Collection<Int>, stories: Stories): Collected = Collected(
            stories = walked.mapNotNull(stories::forStreetId).distinctBy { it.id }.sortedWith(alphabetical),
            streets = walked.size,
            allStories = stories.storyCount,
            allStreets = stories.streetCount,
        )
    }
}
