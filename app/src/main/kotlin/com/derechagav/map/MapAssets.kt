package com.derechagav.map

/**
 * Paths of the map's and stories' files in the app's assets. The style comes from map-style/,
 * and the build adds the map file, the labels' font, the street shapes and the stories.
 */
object MapAssets {
    const val STYLE = "style.json"

    /** The street shapes, for working out which street you're on. */
    const val STREET_SHAPES = "streets/streets.geojson"

    /** The stories, with their recordings and the IDs of their streets, from pipeline/processed. */
    const val STORIES = "stories/stories.json"
}
