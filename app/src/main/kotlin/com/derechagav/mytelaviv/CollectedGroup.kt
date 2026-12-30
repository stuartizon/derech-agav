package com.derechagav.mytelaviv

import androidx.compose.ui.graphics.Color
import com.derechagav.stories.Story
import com.derechagav.stories.StoryGroup
import com.derechagav.stories.StoryImage

/**
 * What you've collected of a group of stories: its [name], [color] and [image], how many stories
 * there are to collect in it, [all], and its [subgroups], those you've heard a story of first.
 */
data class CollectedGroup(
    val name: String,
    val color: Color,
    val image: StoryImage,
    val all: Int,
    val subgroups: List<CollectedSubgroup>,
) {
    /** How many of its stories you've heard. */
    val heard: Int get() = subgroups.sumOf { it.heard.size }

    /** How much of it you've heard, from 0 to 1. */
    val share: Float get() = share(heard, all)

    companion object {
        /** What the stories [heard], in the order to show them, make of the [group]. */
        fun of(group: StoryGroup, heard: List<Story>) = CollectedGroup(
            name = group.name,
            color = group.color,
            image = group.image,
            all = group.subgroups.sumOf { it.stories.size },
            subgroups = group.subgroups.map { subgroup ->
                val ids = subgroup.stories.mapTo(mutableSetOf()) { it.id }
                CollectedSubgroup(subgroup.name, heard.filter { it.id in ids }, ids.size)
            }.sortedBy { it.heard.isEmpty() }, // Otherwise keeps the group's own order.
        )
    }
}

/** A subgroup's [name], the stories you've [heard] in it, and how many there are to collect, [all]. */
data class CollectedSubgroup(val name: String, val heard: List<Story>, val all: Int) {
    /** How much of it you've heard, from 0 to 1. */
    val share: Float get() = share(heard.size, all)
}

/** A group has no stories at all until the first of them has downloaded. */
private fun share(heard: Int, all: Int): Float = if (all == 0) 0f else heard.toFloat() / all
