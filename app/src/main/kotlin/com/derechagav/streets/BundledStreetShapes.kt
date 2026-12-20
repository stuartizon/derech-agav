package com.derechagav.streets

import android.content.Context
import com.derechagav.map.MapAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the bundled street shapes, in the background. */
suspend fun loadStreetShapes(context: Context): List<Street> = withContext(Dispatchers.Default) {
    StreetShapes.fromGeoJson(context.streetShapes())
}

/** Reads the city limit from the bundled street shapes, in the background, or null if they have none. */
suspend fun loadCityLimit(context: Context): CityLimit? = withContext(Dispatchers.Default) {
    StreetShapes.cityLimitFromGeoJson(context.streetShapes())
}

private fun Context.streetShapes() = assets.open(MapAssets.STREET_SHAPES).bufferedReader().use { it.readText() }
