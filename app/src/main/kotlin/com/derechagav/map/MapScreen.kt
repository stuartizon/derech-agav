package com.derechagav.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.location.LocationPermission
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.MiniPlayer
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.rememberPlayerSheet
import com.derechagav.streets.Street
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import com.derechagav.walk.StartWalkButton
import com.derechagav.walk.WalkProgress
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * The home screen: the map of Tel Aviv. OpenStreetMap's credit shows in the bottom left corner
 * when the map opens, and fades after a few seconds or as soon as the map is touched, which
 * OpenStreetMap's attribution guidelines allow.
 *
 * Until the user allows [location], a banner asks for it. It has no way to dismiss it, since the
 * app can't do anything without location, and it stays after the user declines. Once allowed, a card at the top shows
 * the [street] the user is on, once one has been found. While there's a story [nowPlaying], a
 * mini player floats near the bottom of the map. Tapping it slides the full player up over
 * everything, and swiping that down, its arrow or Back slides it away again, following the
 * finger while it's dragged. A long press on the map goes to
 * [onMapLongPress].
 *
 * Once [location] is allowed, a Start a walk button sits above the mini player and goes to
 * [onStartWalk]; until then the banner is the way to allow it. Once a [walk] starts, the full
 * player opens, with the walk at its top and End walk, going to [onEndWalk], at its bottom. The
 * mini player stays on the map for the whole walk, even before its first story, so the full
 * player and End walk are always a tap away. When the walk ends, the full player slides away.
 */
@Composable
fun MapScreen(
    map: @Composable (Modifier, showMyLocation: Boolean, onLongPress: MapLongPress) -> Unit,
    location: LocationPermission,
    modifier: Modifier = Modifier,
    street: Street? = null,
    onMapLongPress: MapLongPress = { _, _ -> false },
    nowPlaying: NowPlaying? = null,
    controls: PlayerControls = PlayerControls(),
    walk: WalkProgress? = null,
    onStartWalk: () -> Unit = {},
    onEndWalk: () -> Unit = {},
) {
    var creditShown by rememberSaveable { mutableStateOf(true) }
    val sheet = rememberPlayerSheet()
    val walking = walk != null
    val hasPlayer = nowPlaying != null || walking

    // Opens the full player as a walk starts and slides it away as it ends, but not when the
    // screen is only being drawn again mid-walk, such as after a rotation.
    // The mini player stays hidden while it slides up, so it shows only once minimized.
    var wasWalking by rememberSaveable { mutableStateOf(walking) }
    var openingForWalk by remember { mutableStateOf(false) }
    LaunchedEffect(walking) {
        if (walking == wasWalking) return@LaunchedEffect
        wasWalking = walking
        if (walking) {
            openingForWalk = true
            try {
                sheet.open()
                snapshotFlow { sheet.fraction >= 1f || !sheet.isOpen }.first { it }
            } finally {
                openingForWalk = false
            }
        } else {
            sheet.minimize()
        }
    }

    BackHandler(enabled = hasPlayer && sheet.isOpen) { sheet.minimize() }
    LaunchedEffect(Unit) {
        delay(MAP_CREDIT_SHOWN_MILLIS)
        creditShown = false
    }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { sheet.travel = it.height.toFloat().coerceAtLeast(1f) }
            .onAnyTouch { creditShown = false },
    ) {
        map(Modifier.fillMaxSize(), location.granted, onMapLongPress)
        if (!location.granted) {
            LocationBanner(
                onAllow = location.request,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(12.dp),
            )
        }
        if (street != null) {
            StreetCard(
                street = street,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(12.dp),
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Only there for a few seconds, so it floats just above whatever is at the bottom
            // of the screen rather than moving anything.
            MapCredit(
                shown = creditShown,
                modifier = Modifier
                    .align(Alignment.Start)
                    .padding(start = 12.dp)
                    .floatAbove(gap = 8.dp),
            )
            if (!walking && location.granted) {
                // Material's 16 dp margin for a floating action button.
                StartWalkButton(
                    onClick = onStartWalk,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = if (nowPlaying != null) 12.dp else 16.dp),
                )
            }
            // Hidden once the full player covers it, so there's only one of each button.
            if (hasPlayer && sheet.fraction < 1f && !openingForWalk) {
                MiniPlayer(
                    nowPlaying = nowPlaying,
                    onPlayPause = controls.onPlayPause,
                    onOpen = sheet::open,
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 18.dp),
                )
            }
        }
        if (hasPlayer && sheet.fraction > 0f) {
            // A panel that slides up from the bottom of the screen, over the mini player. Its
            // rounded top corners show while it slides, and sit under the phone's own when open.
            FullPlayer(
                nowPlaying = nowPlaying,
                controls = controls,
                onMinimize = sheet::minimize,
                walk = walk,
                onEndWalk = onEndWalk,
                modifier = Modifier
                    .offset { IntOffset(0, ((1f - sheet.fraction) * sheet.travel).roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .nestedScroll(sheet.pullDown),
            )
        }
    }
}

/** Takes no height, and draws just above where it's placed, [gap] above. */
private fun Modifier.floatAbove(gap: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, 0) { placeable.place(0, -placeable.height - gap.roundToPx()) }
}

/** Calls [onTouch] whenever anything on the screen is touched, without taking the touch. */
private fun Modifier.onAnyTouch(onTouch: () -> Unit) = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            onTouch()
        }
    }
}

/** The name of the street the user is on, in English where it has an English name. */
@Composable
private fun StreetCard(street: Street, modifier: Modifier = Modifier) {
    Text(
        text = street.nameEn ?: street.name,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Ink,
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
    )
}

/** Asks for location in context, explaining why, before the system's prompt. */
@Composable
private fun LocationBanner(onAllow: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = Sea,
        contentColor = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.location_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.location_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = SeaMist,
                )
            }
            // Material's filled button, in white so it shows on the blue.
            Button(
                onClick = onAllow,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Sea),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Text(stringResource(R.string.location_banner_allow))
            }
        }
    }
}
