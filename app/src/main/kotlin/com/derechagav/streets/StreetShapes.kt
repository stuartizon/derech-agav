package com.derechagav.streets

import org.json.JSONArray
import org.json.JSONObject

/** Reads the street shapes that the pipeline builds as streets.geojson. */
object StreetShapes {

    /**
     * Each feature is one street, with an `id`, `name`, an optional `name_en`, an optional `story`
     * and a MultiLineString.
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
                story = properties.stringOrNull("story"),
                id = if (properties.isNull("id")) null else properties.getInt("id"),
            )
        }
    }

    private fun JSONObject.stringOrNull(key: String) = if (isNull(key)) null else getString(key)

    // GeoJSON positions are [longitude, latitude].
    private fun JSONArray.toLatLons() = (0 until length()).map { i ->
        val position = getJSONArray(i)
        LatLon(latitude = position.getDouble(1), longitude = position.getDouble(0))
    }
}
