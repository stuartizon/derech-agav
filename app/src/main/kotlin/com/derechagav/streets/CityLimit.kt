package com.derechagav.streets

/**
 * Tel Aviv-Yafo's municipal boundary, from the street shapes, so the app can tell when you're
 * outside the city, where it has no streets or stories. It's one or more [polygons], each a list
 * of closed rings: the outline first, then any holes in it.
 */
data class CityLimit(val polygons: List<List<List<LatLon>>>) {

    /**
     * Whether you're outside the city, judging by a fix at [here] that could be off by
     * [accuracy] metres: only once even the nearest place you might be is outside. So GPS
     * wandering near the city limit doesn't flip you in and out, and a vague fix doesn't put
     * you out of the city.
     */
    fun isOutside(here: LatLon, accuracy: Float?): Boolean = metresOutside(here) > (accuracy ?: 0f)

    /** How far [here] is from the city, in metres, or 0 inside it. */
    fun metresOutside(here: LatLon): Double {
        if (polygons.any { it.contains(here) }) return 0.0
        // Flattened around where you are, which is close enough for the edges near you, and
        // for those far away, which only have to come out far.
        val projection = Projection(here)
        val you = projection.project(here.latitude, here.longitude)
        return polygons.asSequence().flatten()
            .flatMap { ring -> ring.zipWithNext() }
            .minOfOrNull { (a, b) ->
                Segment(0, projection.project(a.latitude, a.longitude), projection.project(b.latitude, b.longitude))
                    .distanceTo(you)
            } ?: Double.POSITIVE_INFINITY
    }

    /**
     * Whether [here] is inside this polygon and not in one of its holes: a line due east from it
     * crosses the rings' edges an odd number of times.
     */
    private fun List<List<LatLon>>.contains(here: LatLon): Boolean = sumOf { ring ->
        ring.zipWithNext().count { (a, b) ->
            (a.latitude > here.latitude) != (b.latitude > here.latitude) &&
                here.longitude < a.longitude +
                (here.latitude - a.latitude) / (b.latitude - a.latitude) * (b.longitude - a.longitude)
        }
    } % 2 == 1
}
