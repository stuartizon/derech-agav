package com.derechagav.map

import android.annotation.SuppressLint
import android.content.Context
import android.view.HapticFeedbackConstants
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.derechagav.R
import com.derechagav.location.hasLocationPermission
import com.derechagav.streets.LatLon
import com.derechagav.ui.theme.Bougainvillea
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.tan

/**
 * Handles a long press on the map [at] a point, where anything within [reachMetres] of it is
 * under the finger. Answers whether it did something with it.
 */
typealias MapLongPress = (at: LatLon, reachMetres: Double) -> Boolean

/** About how far from the middle of a fingertip a long press reaches, in dp. */
private const val FINGER_REACH_DP = 24

/**
 * The offline map of Tel Aviv, drawn by MapLibre from the bundled map file and style. With
 * [showMyLocation], a pink dot shows where the user is. MapLibre stops following location when
 * the map stops, so it's used only while the app is on screen. A long press goes to
 * [onLongPress], and the phone gives a short buzz when it does something with it. Each request
 * from [centreOnMe] moves the map to where the user is. The [unlocked] streets, by Hebrew name, are drawn in pink.
 */
@Composable
fun TelAvivMap(
    modifier: Modifier = Modifier,
    showMyLocation: Boolean = false,
    onLongPress: MapLongPress = { _, _ -> false },
    centreOnMe: CentreOnMe = CentreOnMe(),
    unlocked: Set<String> = emptySet(),
) {
    val context = LocalContext.current
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val mapView = remember { createMapView(context) { at, reach -> currentOnLongPress(at, reach) } }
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

    LaunchedEffect(centreOnMe, mapView) {
        centreOnMe.requests.collect { mapView.centreOnMe() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = {
            it.showMyLocation(showMyLocation)
            it.colorIn(unlocked)
        },
    )
}

/**
 * Draws the [unlocked] streets in pink, once the style has loaded. The style has a layer for them,
 * drawing the streets as its streets layer does, but only those the app names here. It's a layer
 * of its own, over the white streets, rather than a pink-or-white color rule on the streets layer,
 * because within one layer a white street can be drawn over a pink one where they cross, cutting
 * the walked street at junctions. A layer of its own keeps the pink on top.
 */
private fun MapView.colorIn(unlocked: Set<String>) {
    getMapAsync { map ->
        map.getStyle { style ->
            val streets = style.getLayerAs<LineLayer>("streets")?.filter ?: return@getStyle
            val named = Expression.all(
                streets,
                Expression.`in`(Expression.get("name"), Expression.literal(unlocked.toTypedArray<Any>())),
            )
            style.getLayerAs<LineLayer>("unlocked-streets")?.setFilter(named)
        }
    }
}

/** Shows or hides the "you're here" dot, once the style has loaded. The map doesn't follow it. */
@SuppressLint("MissingPermission") // Lint can't see through hasLocationPermission().
private fun MapView.showMyLocation(show: Boolean) {
    getMapAsync { map ->
        map.getStyle { style ->
            val dot = map.locationComponent
            if (show && context.hasLocationPermission()) {
                if (!dot.isLocationComponentActivated) {
                    dot.activateLocationComponent(
                        LocationComponentActivationOptions.builder(context, style)
                            .locationComponentOptions(youAreHere(context))
                            .useDefaultLocationEngine(true)
                            .build(),
                    )
                    dot.renderMode = RenderMode.NORMAL
                    dot.cameraMode = CameraMode.NONE
                }
                dot.isLocationComponentEnabled = true
            } else if (dot.isLocationComponentActivated) {
                dot.isLocationComponentEnabled = false
            }
        }
    }
}

/**
 * The "you're here" dot as drawn in the design: pink, with a white ring and a soft pink glow.
 * The same drawable stands in for MapLibre's background and stale-location drawables, with no
 * tint and no shadow, so the dot always looks the same.
 */
private fun youAreHere(context: Context): LocationComponentOptions {
    val dot = R.drawable.you_are_here
    val nothing = R.drawable.nothing
    return LocationComponentOptions.builder(context)
        .foregroundDrawable(dot)
        .foregroundDrawableStale(dot)
        .backgroundDrawable(nothing)
        .backgroundDrawableStale(nothing)
        .elevation(0f)
        .accuracyColor(Bougainvillea.toArgb())
        .accuracyAlpha(0.15f)
        .build()
}

private fun createMapView(context: Context, onLongPress: MapLongPress): TelAvivMapView {
    MapLibre.getInstance(context)
    return TelAvivMapView(context, onLongPress)
}

/**
 * MapLibre's map view, set up for Tel Aviv: it can't move past the map file's edges, and can
 * move to where the user is.
 */
private class TelAvivMapView(context: Context, onLongPress: MapLongPress) : MapView(context) {
    /**
     * Whether the map is gliding to where the user is. Changing MapLibre's camera limits stops
     * any glide in its tracks, so they're set for where it ends before it starts, and left
     * alone until it ends.
     */
    private var centring = false

    init {
        onCreate(null)
        getMapAsync { map ->
            map.addOnMapLongClickListener { point ->
                val reach = map.projection.getMetersPerPixelAtLatitude(point.latitude) *
                    FINGER_REACH_DP * resources.displayMetrics.density
                onLongPress(LatLon(point.latitude, point.longitude), reach).also { handled ->
                    if (handled) performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                }
            }
            map.uiSettings.apply {
                // The screen has its own OpenStreetMap credit, which fades soon after the map opens.
                isLogoEnabled = false
                isAttributionEnabled = false
                isRotateGesturesEnabled = false
                isTiltGesturesEnabled = false
            }
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> limitCamera(map) }
            map.addOnCameraMoveListener { if (!centring) limitCamera(map) }
            map.setMaxZoomPreference(TelAvivCamera.MAX_ZOOM)
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(TelAvivCamera.START_LAT, TelAvivCamera.START_LON))
                .zoom(TelAvivCamera.START_ZOOM)
                .build()
            limitCamera(map)
            map.setStyle(Style.Builder().fromUri("asset://${MapAssets.STYLE}"))
        }
    }

    /**
     * Moves the map to where the user is, zooming in to street level if it's further out. Does
     * nothing until the phone knows where they are.
     */
    fun centreOnMe() {
        getMapAsync { map ->
            val dot = map.locationComponent
            if (!dot.isLocationComponentActivated) return@getMapAsync
            val here = dot.lastKnownLocation ?: return@getMapAsync
            val zoom = max(map.cameraPosition.zoom, TelAvivCamera.STREET_ZOOM)
            limitCamera(map, zoom)
            centring = true
            val done = object : MapLibreMap.CancelableCallback {
                override fun onFinish() = finished()
                override fun onCancel() = finished()
                private fun finished() {
                    centring = false
                    limitCamera(map)
                }
            }
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(here.latitude, here.longitude), zoom), done)
        }
    }

    private fun limitCamera(map: MapLibreMap, zoom: Double = map.cameraPosition.zoom) =
        map.limitCamera(width, height, resources.displayMetrics.density, zoom)
}

/** Keeps the map file's edges out of view at this [zoom]. */
private fun MapLibreMap.limitCamera(widthPx: Int, heightPx: Int, density: Float, zoom: Double) {
    if (widthPx == 0 || heightPx == 0) return
    val width = widthPx / density
    val height = heightPx / density
    setMinZoomPreference(TelAvivCamera.minZoomFor(width, height))
    val area = TelAvivCamera.targetAreaFor(width, height, zoom)
    setLatLngBoundsForCameraTarget(LatLngBounds.from(area.north, area.east, area.south, area.west))
}

/** Where the map opens, and how far it can move. */
object TelAvivCamera {
    /** The area the bundled map file covers, as set in the pipeline's planetiler.yml. */
    val MAP_FILE_AREA = MapArea(west = 34.73, south = 32.02, east = 34.87, north = 32.16)

    /** Dizengoff Square. */
    const val START_LAT = 32.0779
    const val START_LON = 34.7742
    const val START_ZOOM = 13.5

    /** Close enough to read the main street names around you, with a few blocks in view. */
    const val STREET_ZOOM = 15.0

    // The map file goes up to zoom 15; MapLibre draws closer zooms from it.
    const val MAX_ZOOM = 18.0

    /**
     * The furthest a map of this size can zoom out and still fit inside the map file, so the
     * file's blank edges never show. Nudged in a little so the camera has room to move.
     */
    fun minZoomFor(widthDp: Float, heightDp: Float): Double {
        val (left, top, right, bottom) = mapFileExtent()
        return log2(max(widthDp / (right - left), heightDp / (bottom - top)) / WebMercator.TILE_SIZE) + ZOOM_MARGIN
    }

    /**
     * Where the middle of the camera can go at this zoom, so a map of this size stays inside
     * the map file. MapLibre only bounds the middle of the camera, so this is the map file's
     * area shrunk by half a screen, and it changes as the map zooms.
     */
    fun targetAreaFor(widthDp: Float, heightDp: Float, zoom: Double): MapArea {
        val (left, top, right, bottom) = mapFileExtent()
        val zoomFits = max(zoom, minZoomFor(widthDp, heightDp))
        val halfWidth = widthDp / 2 / WebMercator.worldSize(zoomFits)
        val halfHeight = heightDp / 2 / WebMercator.worldSize(zoomFits)
        return MapArea(
            west = WebMercator.lon(left + halfWidth),
            east = WebMercator.lon(right - halfWidth),
            north = WebMercator.lat(top + halfHeight),
            south = WebMercator.lat(bottom - halfHeight),
        )
    }

    private fun mapFileExtent() = listOf(
        WebMercator.x(MAP_FILE_AREA.west),
        WebMercator.y(MAP_FILE_AREA.north),
        WebMercator.x(MAP_FILE_AREA.east),
        WebMercator.y(MAP_FILE_AREA.south),
    )

    private const val ZOOM_MARGIN = 0.05
}

/** Web Mercator as MapLibre draws it, with x and y running from 0 to 1 across the world. */
private object WebMercator {
    /** MapLibre's world is 512 dp wide at zoom 0. */
    const val TILE_SIZE = 512.0

    fun worldSize(zoom: Double) = TILE_SIZE * 2.0.pow(zoom)
    fun x(lon: Double) = (lon + 180) / 360
    fun y(lat: Double) = (1 - ln(tan(PI / 4 + Math.toRadians(lat) / 2)) / PI) / 2
    fun lon(x: Double) = x * 360 - 180
    fun lat(y: Double) = Math.toDegrees(2 * atan(exp(PI * (1 - 2 * y))) - PI / 2)
}
