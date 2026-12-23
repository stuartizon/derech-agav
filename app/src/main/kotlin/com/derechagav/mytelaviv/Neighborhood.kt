package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.streets.Street

/** A neighborhood, by [name], and how many of [all] its streets with a story you've [walked]. */
data class Neighborhood(val name: String, val walked: Int, val all: Int) {

    /** How much of it is colored in, from 0 to 1. */
    val share: Float get() = walked.toFloat() / all

    companion object {
        /**
         * The neighborhoods of the [streets] that have [stories], with the largest share colored
         * in by the streets [walked], by ID, first, then in alphabetical order. A street in
         * several neighborhoods counts in each.
         */
        fun of(walked: Collection<Int>, stories: Stories, streets: List<Street>): List<Neighborhood> {
            val walkedIds = walked.toSet()
            return streets.filter { stories.forStreet(it) != null }
                .flatMap { street -> street.neighborhoods.map { it to street } }
                .groupBy({ (name, _) -> name }, { (_, street) -> street })
                .map { (name, inIt) -> Neighborhood(name, walked = inIt.count { it.id in walkedIds }, all = inIt.size) }
                .sortedWith(compareByDescending<Neighborhood> { it.share }.thenBy(alphabetical) { it.name })
        }
    }
}
