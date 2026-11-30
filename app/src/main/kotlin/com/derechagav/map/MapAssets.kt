package com.derechagav.map

/**
 * Paths of the map's files in the app's assets. The style comes from map-style/, and the build
 * adds the map file, the labels' font and the street shapes.
 */
object MapAssets {
    const val STYLE = "style.json"

    /** The street shapes, for working out which street you're on (ADR 0005). */
    const val STREET_SHAPES = "streets/streets.geojson"
}
