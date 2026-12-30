package com.derechagav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.derechagav.about.AboutScreen
import com.derechagav.location.rememberLocationPermission
import com.derechagav.location.rememberOutsideTelAviv
import com.derechagav.location.rememberLocationSetting
import com.derechagav.notifications.rememberNotificationsPermission
import com.derechagav.map.CentreOnMe
import com.derechagav.map.MapScreen
import com.derechagav.map.TelAvivMap
import com.derechagav.mytelaviv.Collected
import com.derechagav.mytelaviv.MyTelAvivScreen
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.Playback
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.rememberReplays
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryDownloads
import com.derechagav.stories.rememberStoryDownloads
import com.derechagav.streets.CityLimit
import com.derechagav.streets.Street
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.walk.Walk
import com.derechagav.walk.WalkService
import com.derechagav.walk.WalkSummarySheet
import com.derechagav.walk.cancelWalkEnded
import com.derechagav.walk.rememberStartWalk
import com.derechagav.walk.progress
import com.derechagav.walk.rememberWalk
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * The app's screens. [map] draws the map itself, showing where the user is when asked to, and
 * [walk] is the walk, which plays the stories, so tests can swap in stand-ins for each.
 *
 * Start a walk on the map starts the walk service and opens the full player, and during a walk
 * each street's story plays as you walk onto it, with the phone locked too. Away from a walk, a
 * story you've heard plays again only from its card in My Tel Aviv, through [replays], which
 * doesn't count as walking its street. A street's story starting colors it in on the map, and it stays colored in after the
 * app closes, unless progress is reset in About, which ends any walk first.
 *
 * My Tel Aviv, opened from the map, and About, opened from My Tel Aviv, each cover the screen
 * before it, and the back arrow or Android's Back uncovers it again. Each slides in from the
 * right edge as it opens and back out to the right as it closes. When asked to [openAbout], such
 * as from the notification while the stories update, About opens at once over both, without sliding
 * in or onboarding, since the stories only update once they've downloaded, and [onAboutOpened] is
 * told.
 *
 * Get started starts downloading the stories, and until they have all downloaded the map shows
 * how it's getting on where Start a walk will be, so walks start only once every story can play.
 *
 * Newer stories that have downloaded show as the app opens or comes back to the screen, or as
 * their download finishes, unless there's a walk, when they wait until it's over.
 *
 * Onboarding shows until Get started has started the download once. After that, the app opens
 * on the map. Until it knows which, it shows neither, so onboarding doesn't flash up first.
 */
@Composable
fun AppScreens(
    map: @Composable (Modifier, showMyLocation: Boolean, centreOnMe: CentreOnMe, visited: Set<Int>) -> Unit =
        { modifier, showMyLocation, centreOnMe, visited ->
            TelAvivMap(modifier, showMyLocation, centreOnMe, visited)
        },
    walk: @Composable () -> Walk = { rememberWalk() },
    downloads: @Composable () -> StoryDownloads = { rememberStoryDownloads() },
    replays: @Composable () -> Playback = { rememberReplays() },
    openAbout: Boolean = false,
    onAboutOpened: () -> Unit = {},
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    var showMyTelAviv by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    // Only when it's opened from My Tel Aviv. Opened from outside the app, it's there at once,
    // which also hides My Tel Aviv sliding in underneath.
    var slideAboutIn by remember { mutableStateOf(true) }
    LaunchedEffect(openAbout) {
        if (openAbout) {
            slideAboutIn = false
            showMap = true
            showMyTelAviv = true
            showAbout = true
            onAboutOpened()
        }
    }
    val storyDownloads = downloads()
    val downloadStarted by storyDownloads.started.collectAsState()
    // Once Get started has started the download, each time the app opens it starts it again,
    // which carries on a download that stopped part way, or checks for newer stories once they've
    // all downloaded. Before that, Get started starts the first download.
    LaunchedEffect(storyDownloads) {
        if (storyDownloads.started.first { it != null } == true) storyDownloads.start()
    }
    DerechAgavTheme {
        if (showMap || downloadStarted == true) {
            val location = rememberLocationPermission()
            val locationSetting = rememberLocationSetting()
            val notifications = rememberNotificationsPermission()
            val theWalk = walk()
            LaunchedEffect(theWalk) { theWalk.loadWalked() }
            val playback = theWalk.playback
            val context = LocalContext.current
            val startWalk = rememberStartWalk()
            val scope = rememberCoroutineScope()
            val covered = showMyTelAviv || showAbout
            val lifecycleOwner = LocalLifecycleOwner.current
            // Loaded as the map opens, so My Tel Aviv has them as soon as it's opened, and again
            // whenever newer ones may be in: as the app comes back to the screen, as a download
            // finishes, and once a walk is over.
            LaunchedEffect(theWalk, storyDownloads, lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    combine(
                        snapshotFlow { theWalk.betweenWalks },
                        storyDownloads.status.map { it == StoryDownloadStatus.Done },
                        storyDownloads.newerReady,
                        ::Triple,
                    ).distinctUntilChanged().collect { theWalk.refreshStories() }
                }
            }
            val city by produceState<CityLimit?>(null, theWalk) { value = theWalk.cityLimit() }
            val streets by produceState<List<Street>?>(null, theWalk) { value = theWalk.streets() }
            MapScreen(
                // Out of reach while a screen covers it, for TalkBack too, but still there, so
                // the map keeps its place and a walk carries on.
                modifier = if (covered) Modifier.clearAndSetSemantics {} else Modifier,
                map = map,
                location = location,
                locationSetting = locationSetting,
                // On a walk, the walk's own GPS says, so the banner and the walk agree.
                outside = rememberOutsideTelAviv(location.granted && locationSetting.on && !theWalk.inProgress, city) ||
                    theWalk.outside,
                nowPlaying = playback.nowPlaying,
                controls = remember(playback) {
                    PlayerControls(
                        onPlayPause = playback::playPause,
                        onPrevious = playback::previous,
                        onNext = playback::next,
                        onSeek = playback::seekTo,
                    )
                },
                walk = theWalk.progress,
                onStartWalk = startWalk,
                onEndWalk = { WalkService.end(context) },
                onChooseStreet = theWalk::choose,
                visited = theWalk.visitedStreets,
                onMyTelAviv = { showMyTelAviv = true },
                storyDownload = storyDownloads.status.collectAsState().value,
                onUseMobileData = storyDownloads::useMobileData,
                notifications = notifications,
                covered = covered,
            )
            theWalk.summary?.let { summary ->
                // Seeing the summary says all the notification does, if the walk ended by itself.
                LaunchedEffect(summary) { cancelWalkEnded(context) }
                WalkSummarySheet(
                    summary,
                    onMyTelAviv = {
                        theWalk.dismissSummary()
                        showMyTelAviv = true
                    },
                    onDone = theWalk::dismissSummary,
                )
            }
            AnimatedVisibility(
                visible = showMyTelAviv,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
            ) {
                val visited = theWalk.visitedStreets
                val stories = theWalk.stories
                MyTelAvivScreen(
                    collected = remember(visited, stories, streets) {
                        streets?.let { all -> stories?.let { Collected.of(visited, it, all) } }
                    },
                    onBack = { showMyTelAviv = false },
                    onAbout = {
                        slideAboutIn = true
                        showAbout = true
                    },
                    modifier = if (showAbout) Modifier.clearAndSetSemantics {} else Modifier,
                    replays = replays().takeUnless { theWalk.inProgress },
                )
            }
            AnimatedVisibility(
                visible = showAbout,
                enter = if (slideAboutIn) slideInHorizontally { it } else EnterTransition.None,
                exit = slideOutHorizontally { it },
            ) {
                val download by storyDownloads.status.collectAsState()
                val update by storyDownloads.update.collectAsState()
                // Counted each time About opens, and again whenever the stories change.
                val storyCount by produceState<Int?>(null, download, theWalk.stories) {
                    value = if (download == StoryDownloadStatus.Done) storyDownloads.storyCount() else null
                }
                AboutScreen(
                    // Still called while it slides out, when a quick second Back is for My Tel Aviv.
                    onBack = { if (showAbout) showAbout = false else showMyTelAviv = false },
                    useMobileData = storyDownloads.usesMobileData.collectAsState().value,
                    onUseMobileDataChange = storyDownloads::setUseMobileData,
                    download = download,
                    update = update,
                    storyCount = storyCount,
                    walking = theWalk.inProgress,
                    onResetProgress = {
                        if (theWalk.inProgress) WalkService.end(context)
                        scope.launch { theWalk.resetProgress() }
                    },
                )
            }
        } else if (downloadStarted == false) {
            OnboardingScreen(
                onGetStarted = {
                    storyDownloads.start()
                    showMap = true
                },
            )
        }
    }
}
