package com.derechagav.streets

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Works out which street you're walking on from one location fix at a time.
 *
 * Each fix is matched to the streets within [MAX_DISTANCE] metres. A street scores its distance
 * from the fix, plus up to [HEADING_WEIGHT] metres for running across the direction you're
 * walking, so at a junction the street you're walking along beats the cross street even when the
 * fix is nearer the cross street. A street that wins becomes current only once it has kept
 * winning over [SWITCH_DISTANCE] metres of walking, so standing still never switches.
 *
 * A fix less accurate than [MAX_ACCURACY], or far from every street, says nothing about the
 * current street, which stays as it was. So does a gap in fixes. A rough fix still lists the
 * streets [nearby] until an accurate one has, since indoors that's all there is, and you choose
 * from that list yourself.
 */
class StreetDetector(private val streets: List<Street>) {

    /** The street you're on, or null until one has been found. */
    var current: Street? = null
        private set

    /**
     * The streets that match the last fix, the likeliest first, scored as for [current]. Before
     * [current] is found, these are the streets you might be on. A fix far from every street
     * leaves them as they were, and so does a rough one once an accurate fix has listed them.
     */
    var nearby: List<Street> = emptyList()
        private set

    private val projection = Projection(streets.firstOrNull()?.lines?.firstOrNull()?.firstOrNull())
    private val index = SegmentIndex(streets, projection)

    private var challenger: Street? = null
    private var challengerDistance = 0.0
    private var previous: Point? = null
    private var listedAccurately = false

    /** Takes the next fix and answers with the street you're now on. */
    fun update(fix: Fix): Street? {
        if (fix.accuracy != null && fix.accuracy > MAX_ACCURACY) {
            if (!listedAccurately) listRoughly(fix)
            return current
        }

        val point = projection.project(fix.latitude, fix.longitude)
        val moving = fix.speed == null || fix.speed >= MIN_WALKING_SPEED
        val walked = previous?.takeIf { moving }?.let { hypot(point.x - it.x, point.y - it.y) } ?: 0.0
        previous = point

        val matches = matches(point, fix.bearing.takeIf { moving })
        val best = matches.firstOrNull() ?: return current
        nearby = matches
        listedAccurately = true
        when (best) {
            current -> {
                challenger = null
                challengerDistance = 0.0
            }
            else -> {
                if (best != challenger) {
                    challenger = best
                    challengerDistance = 0.0
                }
                challengerDistance += walked
                if (challengerDistance >= SWITCH_DISTANCE) {
                    current = best
                    challenger = null
                    challengerDistance = 0.0
                }
            }
        }
        return current
    }

    /**
     * Lists the streets within [MAX_DISTANCE] of anywhere the rough [fix] might be, nearest first,
     * unless it's too rough to narrow them down.
     */
    private fun listRoughly(fix: Fix) {
        val accuracy = fix.accuracy ?: return
        if (accuracy > MAX_ROUGH_ACCURACY) return
        val point = projection.project(fix.latitude, fix.longitude)
        matches(point, bearing = null, within = MAX_DISTANCE + accuracy).takeIf { it.isNotEmpty() }?.let { nearby = it }
    }

    /** The streets within [within] metres of [point], by their best segment's score, lowest first. */
    private fun matches(point: Point, bearing: Float?, within: Double = MAX_DISTANCE): List<Street> {
        val scores = HashMap<Int, Double>()
        for (segment in index.near(point, within)) {
            val distance = segment.distanceTo(point)
            if (distance > within) continue
            val score = distance + (bearing?.let { HEADING_WEIGHT * segment.across(it) } ?: 0.0)
            scores.merge(segment.street, score, ::minOf)
        }
        return scores.entries.sortedBy { it.value }.map { streets[it.key] }
    }

    companion object {
        /** Fixes less accurate than this, in metres, are ignored. */
        const val MAX_ACCURACY = 25f

        /** Fixes less accurate than this, in metres, are too rough even to list the streets nearby. */
        const val MAX_ROUGH_ACCURACY = 100f

        /** Streets further than this from a fix, in metres, can't match it. */
        const val MAX_DISTANCE = 30.0

        /** The most a street running at right angles to your direction adds to its score, in metres. */
        const val HEADING_WEIGHT = 20.0

        /**
         * How far, in metres, a new street must keep winning before it becomes current. Tuned on
         * the recorded walks: 10 m names every street right on all of them, but 8 m flipped to a
         * cross street on the first.
         */
        const val SWITCH_DISTANCE = 10.0

        /** Below this speed, in m/s, you're standing still, and the bearing means nothing. */
        const val MIN_WALKING_SPEED = 0.5f
    }
}

/** A point in metres east ([x]) and north ([y]) of the projection's origin. */
internal data class Point(val x: Double, val y: Double)

/**
 * Flattens degrees to metres around [origin]. Tel Aviv is small enough that the error is well
 * under a metre.
 */
internal class Projection(origin: LatLon?) {
    private val originLatitude = origin?.latitude ?: 0.0
    private val originLongitude = origin?.longitude ?: 0.0
    private val metresPerDegreeLongitude = METRES_PER_DEGREE * cos(Math.toRadians(originLatitude))

    fun project(latitude: Double, longitude: Double) = Point(
        x = (longitude - originLongitude) * metresPerDegreeLongitude,
        y = (latitude - originLatitude) * METRES_PER_DEGREE,
    )

    private companion object {
        const val METRES_PER_DEGREE = 111_320.0
    }
}

/** A straight piece of a street's centreline, from [a] to [b]. */
internal class Segment(val street: Int, val a: Point, val b: Point) {
    private val dx = b.x - a.x
    private val dy = b.y - a.y
    private val lengthSquared = dx * dx + dy * dy

    /** Its direction in degrees clockwise from north, from 0 up to 180, since streets run both ways. */
    private val direction = Math.toDegrees(atan2(dx, dy)).mod(180.0)

    fun distanceTo(p: Point): Double {
        val along = if (lengthSquared == 0.0) 0.0 else (((p.x - a.x) * dx + (p.y - a.y) * dy) / lengthSquared).coerceIn(0.0, 1.0)
        return hypot(p.x - (a.x + along * dx), p.y - (a.y + along * dy))
    }

    /** From 0 when [bearing] runs along the segment, either way, to 1 when it runs straight across. */
    fun across(bearing: Float): Double {
        val difference = abs((bearing - direction).mod(180.0) - 90.0) // 90 along, 0 across
        return sin(Math.toRadians(90.0 - difference))
    }
}

/** The streets' segments in a grid of square cells, to find those near a point quickly. */
internal class SegmentIndex(streets: List<Street>, projection: Projection) {
    private val cells = HashMap<Long, MutableList<Segment>>()

    init {
        streets.forEachIndexed { i, street ->
            for (line in street.lines) {
                val points = line.map { projection.project(it.latitude, it.longitude) }
                for ((a, b) in points.zipWithNext()) {
                    val segment = Segment(i, a, b)
                    for (column in cell(minOf(a.x, b.x))..cell(maxOf(a.x, b.x))) {
                        for (row in cell(minOf(a.y, b.y))..cell(maxOf(a.y, b.y))) {
                            cells.getOrPut(key(column, row)) { mutableListOf() }.add(segment)
                        }
                    }
                }
            }
        }
    }

    /** The segments in the cells within [radius] metres of [p]. Some may be further away. */
    fun near(p: Point, radius: Double): Set<Segment> {
        val found = HashSet<Segment>()
        for (column in cell(p.x - radius)..cell(p.x + radius)) {
            for (row in cell(p.y - radius)..cell(p.y + radius)) {
                cells[key(column, row)]?.let(found::addAll)
            }
        }
        return found
    }

    private fun cell(metres: Double) = floor(metres / CELL_SIZE).toInt()

    private fun key(column: Int, row: Int) = (column.toLong() shl 32) or (row.toLong() and 0xffffffffL)

    private companion object {
        const val CELL_SIZE = 50.0
    }
}
