package com.derechagav.streets

/** A point in WGS 84 degrees. */
data class LatLon(val latitude: Double, val longitude: Double)

/**
 * A street from the street shapes, keyed by its Hebrew [name]. Its [lines] are the centrelines of
 * all its parts, which needn't join up. Its [story] is the Hebrew name of the street guide entry
 * that tells it, if it has one. Its [id] is permanent, so what you've walked is kept by it, as
 * names can change.
 */
data class Street(
    val name: String,
    val nameEn: String?,
    val lines: List<List<LatLon>>,
    val story: String? = null,
    val id: Int? = null,
)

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
