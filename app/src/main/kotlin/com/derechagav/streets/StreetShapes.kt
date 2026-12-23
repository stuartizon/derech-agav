package com.derechagav.streets

import org.json.JSONArray
import org.json.JSONObject

/** Reads the street shapes that the pipeline builds as streets.geojson. */
object StreetShapes {

    /**
     * Each feature is one street, with an `id`, `name`, an optional `name_en`, the names of
     * its `neighborhoods`, missing from street shapes from before they were added, and a
     * MultiLineString.
     */
    fun fromGeoJson(json: String): List<Street> {
        val features = JSONObject(json).getJSONArray("features")
        return (0 until features.length()).map { i ->
            val feature = features.getJSONObject(i)
            val properties = feature.getJSONObject("properties")
            val lines = feature.getJSONObject("geometry").getJSONArray("coordinates")
            Street(
                name = properties.getString("name"),
                nameEn = properties.stringOrNull("name_en"),
                lines = (0 until lines.length()).map { lines.getJSONArray(it).toLatLons() },
                id = if (properties.isNull("id")) null else properties.getInt("id"),
                neighborhoods = properties.optJSONArray("neighborhoods")?.toStrings().orEmpty(),
            )
        }
    }

    /**
     * The city limit, a Polygon or MultiPolygon next to the features, or null in street shapes
     * from before it was added.
     */
    fun cityLimitFromGeoJson(json: String): CityLimit? {
        val city = JSONObject(json).optJSONObject("city") ?: return null
        val coordinates = city.getJSONArray("coordinates")
        val polygons = when (city.getString("type")) {
            "Polygon" -> listOf(coordinates)
            else -> (0 until coordinates.length()).map { coordinates.getJSONArray(it) }
        }
        return CityLimit(polygons.map { rings -> (0 until rings.length()).map { rings.getJSONArray(it).toLatLons() } })
    }

    private fun JSONObject.stringOrNull(key: String) = if (isNull(key)) null else getString(key)

    private fun JSONArray.toStrings() = (0 until length()).map(::getString)

    // GeoJSON positions are [longitude, latitude].
    private fun JSONArray.toLatLons() = (0 until length()).map { i ->
        val position = getJSONArray(i)
        LatLon(latitude = position.getDouble(1), longitude = position.getDouble(0))
    }
}
