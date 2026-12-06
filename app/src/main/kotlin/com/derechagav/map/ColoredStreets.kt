package com.derechagav.map

/**
 * The streets colored in on the map, by Hebrew name: the [heard] streets, whose stories have
 * played, in light pink, and the [current] street you're walking on, in dark pink.
 */
data class ColoredStreets(val heard: Set<String> = emptySet(), val current: String? = null)
