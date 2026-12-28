package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.stories.Story
import com.derechagav.streets.Street

/**
 * What you've collected: the [stories] you've heard, in alphabetical order, and how many [streets] you've
 * colored in, with how many there are of each to collect, [allStories] and [allStreets],
 * the [neighborhoods] those streets are in, with the most colored in first, and all the [groups]
 * the stories are in, or none if the stories file is an older one without them.
 */
data class Collected(
    val stories: List<Story>,
    val streets: Int,
    val allStories: Int,
    val allStreets: Int,
    val neighborhoods: List<Neighborhood> = emptyList(),
    val groups: List<CollectedGroup> = emptyList(),
) {

    companion object {
        private val bySortName = compareBy<Story, String>(alphabetical) { it.sortName }.thenBy { it.id }

        /**
         * What you've collected from the streets [walked], by ID, their [stories] and all
         * the [streets] there are, which say which neighborhoods they're in. A story
         * told on several streets counts once. The stories are sorted by their sort names, as an
         * index would sort them, whatever their case or accents.
         */
        fun of(walked: Collection<Int>, stories: Stories, streets: List<Street> = emptyList()): Collected {
            val heard = walked.mapNotNull(stories::forStreetId).distinctBy { it.id }.sortedWith(bySortName)
            return Collected(
                stories = heard,
                streets = walked.size,
                allStories = stories.storyCount,
                allStreets = stories.streetCount,
                neighborhoods = Neighborhood.of(walked, stories, streets),
                groups = stories.groups.map { CollectedGroup.of(it, heard) },
            )
        }
    }
}
