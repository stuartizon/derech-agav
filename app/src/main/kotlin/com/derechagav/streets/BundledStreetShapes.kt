package com.derechagav.streets

import android.content.Context
import com.derechagav.map.MapAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads the bundled street shapes, in the background. */
suspend fun loadStreetShapes(context: Context): List<Street> = withContext(Dispatchers.Default) {
    val json = context.assets.open(MapAssets.STREET_SHAPES).bufferedReader().use { it.readText() }
    StreetShapes.fromGeoJson(json)
}
