package com.derechagav.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import kotlin.math.roundToInt

/**
 * The home screen: the map of Tel Aviv. OpenStreetMap's credit sits behind a small info button
 * on the map, which OpenStreetMap's attribution guidelines allow on small screens.
 *
 * Until the user allows [location], a banner asks for it. Dismissing the banner, or declining
 * the system's prompt, hides it until the app next starts. Once allowed, a card at the top shows
 * the [street] the user is on, once one has been found. While there's a story [nowPlaying], a
 * mini player floats near the bottom of the map. Tapping it or swiping it up opens the full
 * player over the map, growing out of it and following the finger, and swiping that down, its
 * arrow or Back takes it back to the mini player. A long press on the map goes to
 * [onMapLongPress].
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
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    var showLocationBanner by rememberSaveable { mutableStateOf(true) }
    val sheet = rememberPlayerSheet()
    // Where the mini player's top is on screen, so the full player can grow out of it.
    var miniPlayerTop by remember { mutableFloatStateOf(Float.NaN) }
    var screenTop by remember { mutableFloatStateOf(0f) }
    var screenHeight by remember { mutableFloatStateOf(0f) }
    sheet.travel = (if (miniPlayerTop.isNaN()) screenHeight else miniPlayerTop - screenTop).coerceAtLeast(1f)

    BackHandler(enabled = nowPlaying != null && sheet.isOpen) { sheet.minimize() }

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned {
                screenTop = it.positionInRoot().y
                screenHeight = it.size.height.toFloat()
            },
    ) {
        map(Modifier.fillMaxSize(), location.granted, onMapLongPress)
        if (showLocationBanner && !location.granted) {
            LocationBanner(
                onAllow = {
                    showLocationBanner = false
                    location.request()
                },
                onNotNow = { showLocationBanner = false },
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
        if (nowPlaying != null && sheet.fraction > 0f) {
            // Grows out of the mini player: it starts where the mini player is, as wide, with
            // its rounded corners, and fills the screen as it opens.
            val closed = 1f - sheet.fraction
            FullPlayer(
                nowPlaying = nowPlaying,
                controls = controls,
                onMinimize = sheet::minimize,
                contentAlpha = { fullPlayerAlphaAt(sheet.fraction) },
                modifier = Modifier
                    .offset { IntOffset(0, (closed * sheet.travel).roundToInt()) }
                    .padding(horizontal = 10.dp * closed)
                    .clip(RoundedCornerShape(topStart = 14.dp * closed, topEnd = 14.dp * closed))
                    .nestedScroll(sheet.pullDown),
            )
        }
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            // Drawn over the full player, so the mini player can ride up on top of it as it opens.
            val miniPlayerAlpha = miniPlayerAlphaAt(sheet.fraction)
            if (nowPlaying == null || sheet.fraction < 1f) {
                Credits(
                    showCredits,
                    onToggle = { showCredits = !showCredits },
                    modifier = Modifier.graphicsLayer { alpha = miniPlayerAlpha },
                )
            }
            if (nowPlaying != null && sheet.fraction < 1f) {
                MiniPlayer(
                    nowPlaying = nowPlaying,
                    onPlayPause = controls.onPlayPause,
                    onOpen = sheet::open,
                    modifier = Modifier
                        .padding(start = 10.dp, end = 10.dp, bottom = 18.dp)
                        .onGloballyPositioned {
                            if (sheet.fraction == 0f) miniPlayerTop = it.positionInRoot().y
                        }
                        // Rides up on the top of the full player as it opens, fading as it goes.
                        .graphicsLayer {
                            translationY = -sheet.fraction * sheet.travel
                            alpha = miniPlayerAlpha
                        }
                        .draggable(
                            state = rememberDraggableState(sheet::dragBy),
                            orientation = Orientation.Vertical,
                            onDragStopped = { sheet.release(it) },
                        ),
                )
            }
        }
    }
}

/**
 * How far open the full player is when the mini player has faded out, and its own page starts
 * fading in, so the two never show at once: at the start of a drag it's an empty sheet.
 */
private const val CROSSFADE_AT = 0.18f

/** How far open the full player is when its page has fully faded in. */
private const val FULL_PLAYER_SHOWN_AT = 0.45f

private fun miniPlayerAlphaAt(fraction: Float) = 1f - (fraction / CROSSFADE_AT).coerceIn(0f, 1f)

private fun fullPlayerAlphaAt(fraction: Float) =
    ((fraction - CROSSFADE_AT) / (FULL_PLAYER_SHOWN_AT - CROSSFADE_AT)).coerceIn(0f, 1f)

/** OpenStreetMap's credit, shown and hidden by a small info button. */
@Composable
private fun Credits(showCredits: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(8.dp),
    ) {
        if (showCredits) {
            Text(
                text = stringResource(R.string.map_attribution),
                style = MaterialTheme.typography.bodySmall,
                color = Ink,
                modifier = Modifier
                    .background(Sand.copy(alpha = 0.9f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        IconButton(onClick = onToggle) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = stringResource(R.string.map_credits),
                tint = Ink.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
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

/** Asks for location in context, explaining why, before the system's prompt (ADR 0011). */
@Composable
private fun LocationBanner(onAllow: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(Sea, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.location_banner_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Text(
                text = stringResource(R.string.location_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = SeaMist,
            )
        }
        Button(
            onClick = onAllow,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Sea),
            modifier = Modifier.padding(start = 8.dp),
        ) {
            Text(stringResource(R.string.location_banner_allow), fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onNotNow) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.location_banner_not_now),
                tint = SeaMist,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
