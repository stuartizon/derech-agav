package com.derechagav.walk

import java.time.LocalDate

/**
 * A finished walk: the [day] it started, how many [minutes] it took from its first story, the
 * [streets] it found you on, by ID, and its [newStories], those met for the first time, by ID.
 */
data class PastWalk(val day: LocalDate, val minutes: Int, val streets: List<Int>, val newStories: List<Int>)
