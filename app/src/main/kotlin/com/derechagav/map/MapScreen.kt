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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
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
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
import kotlin.math.roundToInt

/**
 * The home screen: the map of Tel Aviv. OpenStreetMap's credit sits behind a small info button
 * on the map, which OpenStreetMap's attribution guidelines allow on small screens.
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
 * [onStartWalk]; until then the banner is the way to allow it. While [walking], it's an End walk
 * button instead, going to [onEndWalk], so a walk can always be ended.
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
    walking: Boolean = false,
    onStartWalk: () -> Unit = {},
    onEndWalk: () -> Unit = {},
) {
    var showCredits by rememberSaveable { mutableStateOf(false) }
    val sheet = rememberPlayerSheet()

    BackHandler(enabled = nowPlaying != null && sheet.isOpen) { sheet.minimize() }

    Box(modifier.fillMaxSize().onSizeChanged { sheet.travel = it.height.toFloat().coerceAtLeast(1f) }) {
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
            Credits(showCredits, onToggle = { showCredits = !showCredits })
            val walkButtonModifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = if (nowPlaying != null) 12.dp else 28.dp)
            if (walking) {
                EndWalkButton(onClick = onEndWalk, modifier = walkButtonModifier)
            } else if (location.granted) {
                StartWalkButton(onClick = onStartWalk, modifier = walkButtonModifier)
            }
            // Hidden once the full player covers it, so there's only one of each button.
            if (nowPlaying != null && sheet.fraction < 1f) {
                MiniPlayer(
                    nowPlaying = nowPlaying,
                    onPlayPause = controls.onPlayPause,
                    onOpen = sheet::open,
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 18.dp),
                )
            }
        }
        if (nowPlaying != null && sheet.fraction > 0f) {
            // A panel that slides up from the bottom of the screen, over the mini player. Its
            // rounded top corners show while it slides, and sit under the phone's own when open.
            FullPlayer(
                nowPlaying = nowPlaying,
                controls = controls,
                onMinimize = sheet::minimize,
                modifier = Modifier
                    .offset { IntOffset(0, ((1f - sheet.fraction) * sheet.travel).roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .nestedScroll(sheet.pullDown),
            )
        }
    }
}

/** Start a walk: a pink Material extended floating action button. */
@Composable
private fun StartWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        containerColor = Bougainvillea,
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_walk), contentDescription = null)
        Text(
            text = stringResource(R.string.walk_start),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/**
 * End walk during a walk: a white extended floating action button with a pink stop icon. It's on
 * the map for now, so a walk can be ended even without the notification.
 */
@Composable
private fun EndWalkButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    // No pink tint on the white button from Material's tonal elevation.
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(surfaceTint = Color.Transparent)) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            containerColor = Color.White,
            contentColor = Ink,
            modifier = modifier,
        ) {
            Icon(painterResource(R.drawable.ic_stop_circle), contentDescription = null, tint = Bougainvillea)
            Text(
                text = stringResource(R.string.walk_end),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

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
