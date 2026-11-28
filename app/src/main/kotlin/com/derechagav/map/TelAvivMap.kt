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
            map.setLatLngBoundsForCameraTarget(TelAvivCamera.bounds)
            map.setMinZoomPreference(TelAvivCamera.MIN_ZOOM)
            map.setMaxZoomPreference(TelAvivCamera.MAX_ZOOM)
            map.cameraPosition = CameraPosition.Builder()
                .target(TelAvivCamera.start)
                .zoom(TelAvivCamera.START_ZOOM)
                .build()
            map.setStyle(Style.Builder().fromUri("asset://${MapAssets.STYLE}"))
        }
    }
}

/** Where the map opens, and how far it can move. */
object TelAvivCamera {
    /** The middle of the map can't leave Tel Aviv-Yafo, so the map's edges stay out of view. */
    val bounds: LatLngBounds = LatLngBounds.from(32.1469, 34.8516, 32.0293, 34.7425)

    /** Dizengoff Square. */
    val start = LatLng(32.0779, 34.7742)
    const val START_ZOOM = 13.5
    const val MIN_ZOOM = 11.0

    // The map file goes up to zoom 15; MapLibre draws closer zooms from it.
    const val MAX_ZOOM = 18.0
}
