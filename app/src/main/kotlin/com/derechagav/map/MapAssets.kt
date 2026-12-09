package com.derechagav.map

/**
 * Paths of the map's and stories' files in the app's assets. The style comes from map-style/,
 * and the build adds the map file, the labels' font, the street shapes and the stories.
 */
object MapAssets {
    const val STYLE = "style.json"

    /** The street shapes, for working out which street you're on. */
    const val STREET_SHAPES = "streets/streets.geojson"

    /** The street guide's entries in English, from pipeline/processed. */
    const val STORIES = "stories/street-guide.en.json"

    /** Where the stories recorded so far are, from pipeline/processed. */
    const val RECORDINGS = "stories/recordings.json"
}
