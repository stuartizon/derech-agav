package com.derechagav.map

/** A rectangle of the map, in degrees. */
data class MapArea(val west: Double, val south: Double, val east: Double, val north: Double) {
    fun contains(other: MapArea) =
        other.west >= west && other.east <= east && other.south >= south && other.north <= north

    companion object {
        fun point(lat: Double, lon: Double) = MapArea(lon, lat, lon, lat)
    }
}
