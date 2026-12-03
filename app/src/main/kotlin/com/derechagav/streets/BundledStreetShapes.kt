package com.derechagav.streets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.derechagav.map.MapAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The bundled street shapes, read in the background. Null until they've loaded. */
@Composable
fun rememberStreetShapes(): List<Street>? {
    val context = LocalContext.current
    return produceState<List<Street>?>(initialValue = null, context) { value = loadStreetShapes(context) }.value
}

/** Reads the bundled street shapes, in the background. */
suspend fun loadStreetShapes(context: Context): List<Street> = withContext(Dispatchers.Default) {
    val json = context.assets.open(MapAssets.STREET_SHAPES).bufferedReader().use { it.readText() }
    StreetShapes.fromGeoJson(json)
}
