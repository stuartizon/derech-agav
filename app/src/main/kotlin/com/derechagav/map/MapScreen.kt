package com.derechagav.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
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
import com.derechagav.notifications.NotificationsPermission
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.MiniPlayerPager
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.rememberPlayerSheet
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaMist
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
 * Until the user allows [location], a banner asks for it, and once it's allowed a My location
 * button in the top right corner moves the map back to where the user is. The banner has no way
 * to dismiss it, since the app can't do anything without location, and it stays after the user
 * declines. Once location is allowed, a banner in the same place asks for [notifications], until
 * they're allowed or it's answered, so there's only ever one banner. A My Tel Aviv button, in the top right corner too, or under the banner, goes to
 * [onMyTelAviv]. While there's a
 * story [nowPlaying], a mini player floats near the bottom of the map. Tapping it slides the full player up over
 * everything, and swiping that down, its arrow or Back slides it away again, following the
 * finger while it's dragged. Swiping the mini player moves through the walk's stories. The
 * [visited] streets, by Hebrew name, are drawn in pink.
 *
 * Until every story has downloaded, a card at the bottom says how the [storyDownload] is getting
 * on, in place of Start a walk, whether or not location is allowed. Waiting for Wi-Fi, it
 * offers to [onUseMobileData] instead. Then, once [location] is
 * allowed and no walk is in progress, a Start a walk button at the bottom goes to [onStartWalk];
 * until then the banner is the way to allow it. Once a [walk] starts, the full
 * player opens, with the walk at its top and End walk, going to [onEndWalk], at its bottom. A
 * street chosen there, when the walk can't tell which you're on, goes to [onChooseStreet]. Until
 * the walk's first story there's nothing to minimize to, so the full player stays open, and Back
 * cancels the walk, as its Cancel button does. When the walk ends, the full player slides away.
 */
@Composable
fun MapScreen(
    map: @Composable (Modifier, showMyLocation: Boolean, centreOnMe: CentreOnMe, visited: Set<String>) -> Unit,
    location: LocationPermission,
    modifier: Modifier = Modifier,
    nowPlaying: NowPlaying? = null,
    controls: PlayerControls = PlayerControls(),
    walk: WalkProgress? = null,
    onStartWalk: () -> Unit = {},
    onEndWalk: () -> Unit = {},
    onChooseStreet: (StreetChoice) -> Unit = {},
    visited: Set<String> = emptySet(),
    onMyTelAviv: () -> Unit = {},
    storyDownload: StoryDownloadStatus = StoryDownloadStatus.Done,
    onUseMobileData: () -> Unit = {},
    notifications: NotificationsPermission = NotificationsPermission(ask = false, allow = {}, notNow = {}),
) {
    val askForNotifications = location.granted && notifications.ask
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
        map(Modifier.fillMaxSize(), location.granted, centreOnMe, visited)
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding(),
        ) {
            if (!location.granted) {
                LocationBanner(onAllow = location.request, modifier = Modifier.padding(12.dp))
            } else if (askForNotifications) {
                NotificationsBanner(
                    onAllow = notifications.allow,
                    onNotNow = notifications.notNow,
                    modifier = Modifier.padding(12.dp),
                )
            }
            // Material's 16 dp margin for floating action buttons, and 8 dp between them.
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = if (location.granted && !askForNotifications) 16.dp else 4.dp),
            ) {
                if (location.granted) MyLocationButton(onClick = centreOnMe::centre)
                MyTelAvivButton(onClick = onMyTelAviv)
            }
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
            if (storyDownload != StoryDownloadStatus.Done) {
                // The same 16 dp margins as Start a walk, which takes its place once it's done.
                StoryDownloadCard(
                    status = storyDownload,
                    onUseMobileData = onUseMobileData,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            } else if (!walking && location.granted) {
                // Material's 16 dp margin for a floating action button.
                StartWalkButton(
                    onClick = onStartWalk,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 16.dp),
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
                onChooseStreet = onChooseStreet,
                modifier = Modifier
                    .offset { IntOffset(0, ((1f - sheet.fraction) * sheet.travel).roundToInt()) }
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .then(if (starting) Modifier else Modifier.nestedScroll(sheet.pullDown)),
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
