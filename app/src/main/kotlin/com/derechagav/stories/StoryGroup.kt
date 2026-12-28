package com.derechagav.stories

import androidx.compose.ui.graphics.Color

/**
 * A group of stories in My Tel Aviv, such as Places: its [name], the [color] of its cards, its
 * [image], if it's on the phone, and its [subgroups], in order.
 */
data class StoryGroup(val name: String, val color: Color, val image: StoryImage?, val subgroups: List<StorySubgroup>)

/** Part of a [StoryGroup], such as Kibbutzim: its [name] and all its [stories]. */
data class StorySubgroup(val name: String, val stories: List<Story>)
