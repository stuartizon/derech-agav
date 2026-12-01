package com.derechagav.streets

/** Finds the street nearest a point, such as where you long-press the map. */
class NearestStreet(private val streets: List<Street>) {

    /**
     * The street nearest [point], within [within] metres of it, out of those [matching], or null
     * if there's none that near.
     */
    fun to(point: LatLon, within: Double, matching: (Street) -> Boolean = { true }): Street? = null
}
