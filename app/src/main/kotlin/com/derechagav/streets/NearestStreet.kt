package com.derechagav.streets

/** Finds the street nearest a point, such as where you long-press the map. */
class NearestStreet(private val streets: List<Street>) {

    private val projection = Projection(streets.firstOrNull()?.lines?.firstOrNull()?.firstOrNull())
    private val index = SegmentIndex(streets, projection)

    /**
     * The street nearest [point], within [within] metres of it, out of those [matching], or null
     * if there's none that near.
     */
    fun to(point: LatLon, within: Double, matching: (Street) -> Boolean = { true }): Street? {
        val at = projection.project(point.latitude, point.longitude)
        return index.near(at, within)
            .map { it to it.distanceTo(at) }
            .filter { (segment, distance) -> distance <= within && matching(streets[segment.street]) }
            .minByOrNull { (_, distance) -> distance }
            ?.let { (segment, _) -> streets[segment.street] }
    }
}
