package com.derechagav.stories

import java.text.Normalizer

// The street names come from OpenStreetMap and the people's from the guide's translation, so the
// same name is often spelled a little differently: Oskar and Oscar, Allon and Alon, Sokolov and
// Sokolow. These treat such pairs as one name, spelled the street's way.

/** Words that say what kind of street it is, which aren't part of the name. */
private val streetTypes = setOf("street", "st", "avenue", "ave", "boulevard", "blvd", "square", "alley", "sderot", "kikar", "simtat")

/** Titles that come before a person's name. */
private val titles = setOf("dr", "prof", "rabbi", "rabi", "rav", "harav", "sir")

/**
 * The [person]'s name spelled as in the [street]'s name, where the two share a name. If the whole
 * name is the street's, spelled differently, it takes the street's spelling, keeping any titles.
 * Otherwise each word close to one of the street's, other than a title, takes the street's
 * spelling.
 */
fun spelledLikeStreet(person: String, street: String): String {
    val streetWords = nameWords(street, streetTypes)
    val personWords = nameWords(person, titles)
    if (streetWords.isNotEmpty() && streetWords.size == personWords.size &&
        streetWords.zip(personWords).all { (a, b) -> spelledAlike(a, b) }
    ) {
        val personTitles = person.split(' ').filter { normalized(it) in titles }
        return (personTitles + streetWords).joinToString(" ")
    }
    return person.split(' ').joinToString(" ") { word ->
        if (normalized(word) in titles) return@joinToString word
        streetWords.firstOrNull { normalized(it) != normalized(word) && spelledAlike(it, word) } ?: word
    }
}

/**
 * Whether [street] and [person] are the same name, ignoring spelling differences, case,
 * punctuation, titles and words such as "Street".
 */
fun sameName(street: String, person: String): Boolean {
    val streetWords = nameWords(street, streetTypes)
    val personWords = nameWords(person, titles)
    return streetWords.isNotEmpty() && streetWords.size == personWords.size &&
        streetWords.zip(personWords).all { (a, b) -> spelledAlike(a, b) }
}

/** The words of [name], split at spaces and hyphens, leaving out any in [ignored]. */
private fun nameWords(name: String, ignored: Set<String>): List<String> =
    name.split(' ', '-').filter { normalized(it).isNotEmpty() && normalized(it) !in ignored }

/**
 * Whether two words are the same word spelled differently: one letter apart for words of five to
 * seven letters, two for longer ones, and no more than one letter longer. Shorter words must match.
 */
private fun spelledAlike(a: String, b: String): Boolean {
    val x = normalized(a)
    val y = normalized(b)
    if (x == y) return true
    val longest = maxOf(x.length, y.length)
    val allowed = when {
        longest < 5 -> 0
        longest < 8 -> 1
        else -> 2
    }
    return kotlin.math.abs(x.length - y.length) <= 1 && editDistance(x, y) <= allowed
}

/** [word] in lower case Latin letters only, without accents or punctuation. */
private fun normalized(word: String): String =
    Normalizer.normalize(word, Normalizer.Form.NFKD).lowercase().filter { it in 'a'..'z' }

/** How many letters must be added, removed or changed to turn [a] into [b]. */
private fun editDistance(a: String, b: String): Int {
    var previous = IntArray(b.length + 1) { it }
    for (i in a.indices) {
        val current = IntArray(b.length + 1)
        current[0] = i + 1
        for (j in b.indices) {
            val change = if (a[i] == b[j]) 0 else 1
            current[j + 1] = minOf(previous[j + 1] + 1, current[j] + 1, previous[j] + change)
        }
        previous = current
    }
    return previous[b.length]
}
