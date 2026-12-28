package com.derechagav.stories

import androidx.compose.ui.graphics.Color

/**
 * A group of stories in My Tel Aviv, such as Places: its [name], the [color] of its cards, the
 * story whose image is its [cover], if it's on the phone, and its [subgroups], in order.
 */
data class StoryGroup(val name: String, val color: Color, val cover: Story?, val subgroups: List<StorySubgroup>)

/** Part of a [StoryGroup], such as Kibbutzim: its [name] and all its [stories]. */
data class StorySubgroup(val name: String, val stories: List<Story>)
