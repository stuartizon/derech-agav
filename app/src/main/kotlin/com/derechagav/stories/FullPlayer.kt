package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.SandEdge
import com.derechagav.walk.EndWalkButton
import com.derechagav.walk.EndWalkDialog
import com.derechagav.walk.WaitingForFirstStory
import com.derechagav.walk.WalkHeader
import com.derechagav.walk.WalkProgress

/** What the player's buttons do. */
class PlayerControls(
    val onPlayPause: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
)

/**
 * The story full screen, as in a music app: a large portrait, the person's name and the street,
 * a progress bar with times, the playback controls and the story's text below them. The map is
 * hidden behind it. The arrow at the top left [onMinimize]s it to the mini player; dragging it
 * down is up to the [PlayerSheet] it's in.
 *
 * During a [walk], the top says how the walk is going, and an End walk button floats at the
 * bottom, over the story's text, which can scroll clear of it. Before the walk's first story
 * there's nothing [nowPlaying], so it says the story is on its way. Ending a walk with a story
 * heard asks first, as it can't be undone; with none heard, there's nothing to lose, so End walk
 * [onEndWalk]s at once.
 */
@Composable
fun FullPlayer(
    nowPlaying: NowPlaying?,
    controls: PlayerControls,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier,
    walk: WalkProgress? = null,
    onEndWalk: () -> Unit = {},
) {
    var confirmingEnd by rememberSaveable { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxSize()
            .background(Sand)
            .testTag("full player"),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = if (walk != null) END_WALK_CLEARANCE else 0.dp),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .background(SandEdge, CircleShape),
            )
            when {
                walk != null -> WalkHeader(walk, onMinimize)
                nowPlaying != null -> Header(street = nowPlaying.street, onMinimize = onMinimize)
            }
            if (nowPlaying != null) {
                StoryDetails(nowPlaying, controls)
            } else {
                WaitingForFirstStory(Modifier.padding(top = 96.dp))
            }
        }
        if (walk != null) {
            EndWalkBar(
                onEndWalk = { if (walk.storiesHeard > 0) confirmingEnd = true else onEndWalk() },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
    if (confirmingEnd && walk != null) {
        EndWalkDialog(
            onKeepWalking = { confirmingEnd = false },
            onEnd = {
                confirmingEnd = false
                onEndWalk()
            },
        )
    }
}

/** How far the page scrolls on past its end during a walk, so End walk covers none of it. */
private val END_WALK_CLEARANCE = 88.dp

/** The portrait, name, street, progress, controls and text of the story [nowPlaying]. */
@Composable
private fun StoryDetails(nowPlaying: NowPlaying, controls: PlayerControls) {
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
    ) {
        val side = min(maxWidth - 56.dp, 300.dp)
        PortraitPlaceholder(
            person = nowPlaying.story.person,
            shape = RoundedCornerShape(24.dp),
            fontSize = 96.sp,
            modifier = Modifier
                .size(side)
                .shadow(12.dp, RoundedCornerShape(24.dp)),
        )
    }
    Text(
        text = nowPlaying.story.person,
        fontFamily = BrandFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp,
        lineHeight = 29.sp,
        color = Ink,
        modifier = Modifier.padding(start = 28.dp, top = 18.dp, end = 28.dp),
    )
    Text(
        text = nowPlaying.street,
        fontFamily = BrandFontFamily,
        fontSize = 14.sp,
        color = InkMuted,
        modifier = Modifier.padding(start = 28.dp, top = 3.dp, end = 28.dp),
    )
    Progress(nowPlaying, Modifier.padding(start = 28.dp, top = 14.dp, end = 28.dp))
    Controls(nowPlaying, controls, Modifier.padding(start = 22.dp, top = 2.dp, end = 22.dp))
    StoryText(
        text = nowPlaying.story.text,
        modifier = Modifier.padding(start = 12.dp, top = 18.dp, end = 12.dp, bottom = 16.dp),
    )
}

/**
 * End walk, floating at the bottom of the player, with the page fading out behind it so the
 * button stands clear of the text going under it.
 */
@Composable
private fun EndWalkBar(onEndWalk: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to Sand.copy(alpha = 0f), 0.45f to Sand.copy(alpha = 0.92f), 0.7f to Sand))
            .navigationBarsPadding()
            .padding(top = 40.dp, bottom = 18.dp),
    ) {
        EndWalkButton(onClick = onEndWalk)
    }
}

/** The arrow that minimizes the player, and the street you're on. */
@Composable
private fun Header(street: String, onMinimize: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 12.dp),
    ) {
        IconButton(onClick = onMinimize, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_minimize),
                contentDescription = stringResource(R.string.player_minimize),
                tint = Ink,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(
            text = stringResource(R.string.player_on_street, street),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(48.dp))
    }
}

/** The progress bar, with how far in it is and how long the story is underneath. */
@Composable
private fun Progress(nowPlaying: NowPlaying, modifier: Modifier = Modifier) {
    val progress = nowPlaying.progress.coerceIn(0f, 1f)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(ProgressTrack, CircleShape),
            )
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .background(Bougainvillea, CircleShape),
            )
            Box(
                Modifier
                    .offset(x = (maxWidth - 14.dp) * progress)
                    .size(14.dp)
                    .background(Bougainvillea, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Time(nowPlaying.elapsedSeconds)
            Time(nowPlaying.durationSeconds)
        }
    }
}

/** The empty part of the progress bar, a little deeper than sand. */
private val ProgressTrack = Color(0xFFE6D6B5)

@Composable
private fun Time(seconds: Int) {
    Text(
        text = "%d:%02d".format(seconds / 60, seconds % 60),
        fontFamily = BrandFontFamily,
        fontSize = 12.sp,
        color = InkMuted,
    )
}

/** Back 10 seconds, play/pause, and forward 10 seconds. */
@Composable
private fun Controls(nowPlaying: NowPlaying, controls: PlayerControls, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
        modifier = modifier.fillMaxWidth(),
    ) {
        SkipButton(R.drawable.ic_replay_10, R.string.player_back_10, controls.onSkipBack)
        PlayPauseButton(nowPlaying, controls.onPlayPause)
        SkipButton(R.drawable.ic_forward_10, R.string.player_forward_10, controls.onSkipForward)
    }
}

@Composable
private fun SkipButton(icon: Int, label: Int, onClick: () -> Unit) {
    // Material's tonal icon button, sand from the theme.
    FilledTonalIconButton(onClick = onClick, modifier = Modifier.size(52.dp)) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(28.dp))
    }
}

/**
 * The big pink button, Material's filled icon button: pause while it's playing, play when paused,
 * and play again once finished.
 */
@Composable
private fun PlayPauseButton(nowPlaying: NowPlaying, onClick: () -> Unit) {
    val (icon, label) = when {
        nowPlaying.playing -> R.drawable.ic_pause to R.string.player_pause
        nowPlaying.finished -> R.drawable.ic_replay to R.string.player_play_again
        else -> R.drawable.ic_play to R.string.player_play
    }
    FilledIconButton(onClick = onClick, modifier = Modifier.size(76.dp)) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(38.dp))
    }
}

/** The story's text, on a white card. */
@Composable
private fun StoryText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontFamily = BrandFontFamily,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        color = Ink,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    )
}
