package com.derechagav.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.location.LocationPermission
import com.derechagav.location.LocationSetting
import com.derechagav.notifications.NotificationsPermission
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.MiniPlayerPager
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.rememberPlayerSheet
import com.derechagav.ui.WhiteStatusBarIcons
import com.derechagav.walk.EndWalkDialog
import com.derechagav.walk.StartWalkButton
import com.derechagav.walk.StreetChoice
import com.derechagav.walk.WalkProgress
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * The home screen: the map of Tel Aviv. OpenStreetMap's credit shows in the bottom left corner
 * when the map opens, and fades after a few seconds or as soon as the map is touched, which
 * OpenStreetMap's attribution guidelines allow.
 *
 * Until the user allows [location], a banner asks for it. A My location button in the bottom
 * right corner, above the mini player or Start a walk, moves the map back to where the user is;
 * until location is allowed and on, it's greyed out and does nothing. The banner has no way
 * to dismiss it, since the app can't do anything without location, and it stays after the user
 * declines. With location allowed but turned off on the phone, as [locationSetting] says, a
 * banner in the same place says so, with a button that opens the phone's location setting, and
 * the map acts as if location weren't allowed until it's back on. When you're [outside] Tel Aviv,
 * a banner in the same place says so, with nothing to tap, saying on a walk that it continues
 * inside the pink line, and My location and Start a walk are greyed out, as the map has nowhere to take you and a walk has no streets to find. The map
 * stays on Tel Aviv. Once location is allowed and on, and you're in the city, a banner in the
 * same place asks for [notifications], until
 * they're allowed or it's answered, so there's only ever one banner. A round My Tel Aviv avatar, in the top right corner or under the banner, goes to
 * [onMyTelAviv]. While there's a
 * story [nowPlaying], a mini player floats near the bottom of the map. Tapping it slides the full player up over
 * everything, and swiping that down, its arrow or Back slides it away again, following the
 * finger while it's dragged. Swiping the mini player moves through the walk's stories. Its stop
 * button, during a [walk], asks over the map before ending it, through [onEndWalk]. The
 * [visited] streets, by ID, are drawn in pink.
 *
 * Until every story has downloaded, a card at the bottom says how the [storyDownload] is getting
 * on, in place of Start a walk, whether or not location is allowed. Waiting for Wi-Fi, it
 * offers to [onUseMobileData] instead. Then, while no walk is in
 * progress, a wide Start a walk button at the bottom, where the mini player goes, goes to
 * [onStartWalk] once [location] is allowed and on. Until then it's greyed out and does nothing,
 * and the banner is the way to allow it. Once a [walk] starts, the full
 * player opens, with the walk at its top and End walk, going to [onEndWalk], at its bottom. A
 * street chosen there, when the walk can't tell which you're on, goes to [onChooseStreet]. Until
 * the walk's first story there's nothing to minimize to, so the full player stays open, and Back
 * cancels the walk, as its Cancel button does. When the walk ends, the full player slides away.
 *
 * The phone's status bar icons turn white while the full player's color is behind them, unless
 * another screen has [covered] this one.
 */
@Composable
fun MapScreen(
    map: @Composable (Modifier, showMyLocation: Boolean, centreOnMe: CentreOnMe, visited: Set<Int>) -> Unit,
    location: LocationPermission,
    modifier: Modifier = Modifier,
    locationSetting: LocationSetting = LocationSetting(on = true) {},
    outside: Boolean = false,
    nowPlaying: NowPlaying? = null,
    controls: PlayerControls = PlayerControls(),
    walk: WalkProgress? = null,
    onStartWalk: () -> Unit = {},
    onEndWalk: () -> Unit = {},
    onChooseStreet: (StreetChoice) -> Unit = {},
    visited: Set<Int> = emptySet(),
    onMyTelAviv: () -> Unit = {},
    storyDownload: StoryDownloadStatus = StoryDownloadStatus.Done,
    onUseMobileData: () -> Unit = {},
    notifications: NotificationsPermission = NotificationsPermission(ask = false, allow = {}, notNow = {}),
    covered: Boolean = false,
) {
    // Location turned off on the phone is the same as not having it, until it's back on.
    val canFindYou = location.granted && locationSetting.on
    val inTheCity = canFindYou && !outside
    val askForNotifications = inTheCity && notifications.ask
    var creditShown by rememberSaveable { mutableStateOf(true) }
    val centreOnMe = remember { CentreOnMe() }
    val sheet = rememberPlayerSheet()
    val walking = walk != null
    val hasPlayer = nowPlaying != null || walking
    val starting = walking && nowPlaying == null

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

    // Starts over with each walk, so the question goes if the walk ends by itself.
    var confirmingEnd by rememberSaveable(walking) { mutableStateOf(false) }

    BackHandler(enabled = hasPlayer && sheet.isOpen) { if (starting) onEndWalk() else sheet.minimize() }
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
        map(Modifier.fillMaxSize(), canFindYou, centreOnMe, visited)
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            if (!location.granted) {
                MapBanner(
                    title = stringResource(R.string.location_banner_title),
                    body = stringResource(R.string.location_banner_body),
                    button = stringResource(R.string.location_banner_allow),
                    onClick = location.request,
                    modifier = Modifier.padding(12.dp),
                )
            } else if (!locationSetting.on) {
                MapBanner(
                    title = stringResource(R.string.location_off_banner_title),
                    body = stringResource(R.string.location_off_banner_body),
                    button = stringResource(R.string.location_off_banner_turn_on),
                    onClick = locationSetting.turnOn,
                    modifier = Modifier.padding(12.dp),
                )
            } else if (outside) {
                MapBanner(
                    title = stringResource(R.string.outside_banner_title),
                    body = stringResource(if (walking) R.string.outside_walking_body else R.string.outside_banner_body),
                    modifier = Modifier.padding(12.dp),
                )
            } else if (askForNotifications) {
                NotificationsBanner(
                    onAllow = notifications.allow,
                    onNotNow = notifications.notNow,
                    modifier = Modifier.padding(12.dp),
                )
            }
            // Centered on the same line as My location below it, 16 dp in from the edge for its
            // 56 dp, and Material's 16 dp from the top.
            MyTelAvivButton(
                onClick = onMyTelAviv,
                modifier = Modifier.padding(end = 24.dp, top = if (inTheCity && !askForNotifications) 16.dp else 4.dp),
            )
        }
        // Greyed out until location is allowed and on, and outside the city, rather than gone, so
        // it's clear what's missing. It stays in one place, Material's 16 dp above the mini player, whether the
        // bottom holds the mini player or Start a walk, so it never jumps.
        MyLocationButton(
            onClick = centreOnMe::centre,
            enabled = inTheCity,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = MINI_PLAYER_BOTTOM + MINI_PLAYER_HEIGHT + 16.dp),
        )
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
            if (storyDownload != StoryDownloadStatus.Done) {
                // In the mini player's place, at least its size, so the bottom of the map always
                // holds one block of the same size, whatever it's showing.
                StoryDownloadCard(
                    status = storyDownload,
                    onUseMobileData = onUseMobileData,
                    modifier = Modifier
                        .padding(start = 10.dp, end = 10.dp, bottom = MINI_PLAYER_BOTTOM)
                        .heightIn(min = MINI_PLAYER_HEIGHT),
                )
            } else if (!walking) {
                // As wide as the mini player, which takes its place, and centered on where it sits.
                // Greyed out until the app can find you in the city, so the bottom of the map is
                // never empty.
                StartWalkButton(
                    onClick = onStartWalk,
                    enabled = inTheCity,
                    modifier = Modifier.padding(
                        start = 10.dp,
                        end = 10.dp,
                        bottom = MINI_PLAYER_BOTTOM + (MINI_PLAYER_HEIGHT - 56.dp) / 2,
                    ),
                )
            }
            // Hidden once the full player covers it, so there's only one of each button.
            if (nowPlaying != null && sheet.fraction < 1f && !openingForWalk) {
                MiniPlayerPager(
                    nowPlaying = nowPlaying,
                    onNext = controls.onNext,
                    onPrevious = controls.onPrevious,
                    onPlayPause = controls.onPlayPause,
                    onOpen = sheet::open,
                    onStop = if (walking) ({ confirmingEnd = true }) else null,
                )
            }
        }
        val underStatusBar by remember { derivedStateOf { sheet.fraction > UNDER_STATUS_BAR } }
        if (nowPlaying != null && underStatusBar && !covered) WhiteStatusBarIcons()
        if (hasPlayer && sheet.fraction > 0f) {
            // A panel that slides up from the bottom of the screen, over the mini player. Its
            // rounded top corners show while it slides, and sit under the phone's own when open.
            FullPlayer(
                nowPlaying = nowPlaying,
                controls = controls,
                onMinimize = sheet::minimize,
                walk = walk,
                onEndWalk = onEndWalk,
                onChooseStreet = onChooseStreet,
                modifier = Modifier
                    .offset { IntOffset(0, ((1f - sheet.fraction) * sheet.travel).roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .then(if (starting) Modifier else Modifier.nestedScroll(sheet.pullDown)),
            )
        }
    }
    if (confirmingEnd) {
        EndWalkDialog(
            onKeepWalking = { confirmingEnd = false },
            onEnd = {
                confirmingEnd = false
                onEndWalk()
            },
        )
    }
}

/** How far open the full player is when its top is about halfway up the phone's status bar. */
private const val UNDER_STATUS_BAR = 0.98f

/** How far the mini player floats above the bottom of the screen. */
private val MINI_PLAYER_BOTTOM = 18.dp

/** The mini player's height: its 48 dp portrait, 8 dp above and below, and its progress line. */
private val MINI_PLAYER_HEIGHT = 73.dp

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
