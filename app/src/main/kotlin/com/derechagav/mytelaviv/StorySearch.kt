package com.derechagav.mytelaviv

import com.derechagav.stories.Story
import java.text.Normalizer

/**
 * The [stories] whose name has the [query] in it, in the same order. Case, accents, apostrophes
 * and hyphens don't count, so "ahad haam" finds Ahad Ha'am and "ben gurion" finds David
 * Ben-Gurion. A blank query finds them all.
 */
fun storiesMatching(stories: List<Story>, query: String): List<Story> {
    val wanted = searchable(query)
    if (wanted.isEmpty()) return stories
    return stories.filter { searchable(it.name).contains(wanted) }
}

private fun searchable(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}"), "")
    .lowercase()
    .replace(Regex("['’‘]"), "")
    .replace(Regex("[-‐–\\s]+"), " ")
    .trim()
