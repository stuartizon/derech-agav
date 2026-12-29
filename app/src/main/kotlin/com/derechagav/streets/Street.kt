package com.derechagav.streets

/** A point in WGS 84 degrees. */
data class LatLon(val latitude: Double, val longitude: Double)

/**
 * A street from the street shapes, keyed by its Hebrew [name]. Its [lines] are the centrelines of
 * all its parts, which needn't join up. Its [id] is permanent, so what you've walked is kept by
 * it, as names can change, and its story is found by it. Its [neighborhoods] are those it properly
 * runs through, by their English names.
 */
data class Street(
    val name: String,
    val nameEn: String?,
    val lines: List<List<LatLon>>,
    val id: Int? = null,
    val neighborhoods: List<String> = emptyList(),
) {
    /** What to call it in the app: its English name, or its Hebrew one if it has none. */
    val shownName: String get() = nameEn ?: name
}

/**
 * One location fix. [accuracy] is in metres, [speed] in m/s and [bearing] in degrees clockwise
 * from north, each null when the phone didn't give one.
 */
data class Fix(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float?,
    val speed: Float?,
    val bearing: Float?,
)
