package com.derechagav.map

/**
 * Paths of the map's files in the app's assets. The build adds the map file, its style and the
 * street shapes that the manifest names, and the labels' font. The stories aren't bundled: they
 * download.
 */
object MapAssets {
    const val STYLE = "style.json"

    /** The street shapes, for working out which street you're on. */
    const val STREET_SHAPES = "streets/streets.geojson"
}
