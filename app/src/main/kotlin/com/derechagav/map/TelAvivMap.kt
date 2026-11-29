package com.derechagav.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** The offline map of Tel Aviv, drawn by MapLibre from the bundled map file and style. */
@Composable
fun TelAvivMap(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun createMapView(context: Context): MapView {
    MapLibre.getInstance(context)
    return MapView(context).apply {
        onCreate(null)
        getMapAsync { map ->
            map.uiSettings.apply {
                // The screen shows its own OpenStreetMap credit.
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
            }
            val limits = TelAvivCamera.limitsFor(width / resources.displayMetrics.density, height / resources.displayMetrics.density)
            map.setLatLngBoundsForCameraTarget(limits.targetArea.let { LatLngBounds.from(it.north, it.east, it.south, it.west) })
            map.setMinZoomPreference(limits.minZoom)
            map.setMaxZoomPreference(TelAvivCamera.MAX_ZOOM)
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(TelAvivCamera.START_LAT, TelAvivCamera.START_LON))
                .zoom(TelAvivCamera.START_ZOOM)
                .build()
            map.setStyle(Style.Builder().fromUri("asset://${MapAssets.STYLE}"))
        }
    }
}

/** How far the camera can zoom out, and where its middle can go. */
data class CameraLimits(val minZoom: Double, val targetArea: MapArea)

/** Where the map opens, and how far it can move. */
object TelAvivCamera {
    /** The area the bundled map file covers, as set in the pipeline's planetiler.yml. */
    val MAP_FILE_AREA = MapArea(west = 34.73, south = 32.02, east = 34.87, north = 32.16)

    /** Dizengoff Square. */
    const val START_LAT = 32.0779
    const val START_LON = 34.7742
    const val START_ZOOM = 13.5

    // The map file goes up to zoom 15; MapLibre draws closer zooms from it.
    const val MAX_ZOOM = 18.0

    fun limitsFor(widthDp: Float, heightDp: Float): CameraLimits =
        CameraLimits(11.0, MapArea(west = 34.7425, south = 32.0293, east = 34.8516, north = 32.1469))
}
