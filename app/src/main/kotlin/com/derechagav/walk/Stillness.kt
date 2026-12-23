package com.derechagav.walk

import com.derechagav.streets.Fix
import com.derechagav.streets.LatLon
import com.derechagav.streets.Projection
import com.derechagav.streets.StreetDetector
import kotlin.math.hypot

/**
 * Keeps track of how long you've stayed in one place on a walk that started at [since]. You have
 * for as long as every fix is within [RADIUS] metres of the first one there. A fix too rough to
 * find your street by says nothing, and nor does having none, so being out of reach of GPS counts
 * as staying where it last found you.
 */
class Stillness(since: Long) {

    /** When you got to where you are, or when the walk started, until the first fix. */
    var since: Long = since
        private set

    private var place: LatLon? = null

    /** Takes the next [fix], found at the time [now]. */
    fun onFix(fix: Fix, now: Long) {
        if (fix.accuracy != null && fix.accuracy > StreetDetector.MAX_ACCURACY) return
        val here = LatLon(fix.latitude, fix.longitude)
        if (place?.let { metresBetween(it, here) <= RADIUS } == true) return
        place = here
        since = now
    }

    private fun metresBetween(a: LatLon, b: LatLon): Double =
        Projection(a).project(b.latitude, b.longitude).let { hypot(it.x, it.y) }

    companion object {
        /** How far, in metres, you can wander and still count as being in one place. */
        const val RADIUS = 100.0

        /** How long, in milliseconds, you can stay in one place before the walk ends by itself. */
        const val LIMIT_MILLIS = 20 * 60_000L
    }
}
