package com.derechagav.stories

import androidx.compose.animation.core.Animatable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.derechagav.R
import com.derechagav.ui.theme.Bougainvillea
import com.derechagav.ui.theme.BougainvilleaDark
import com.derechagav.ui.theme.BrandFontFamily
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.InkMuted
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.SandEdge
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** What the player's buttons do. */
class PlayerControls(
    val onPlayPause: () -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
    val onChangeSpeed: () -> Unit = {},
)

/**
 * The story full screen, as in a music app: a large portrait, the person's name and the street,
 * a progress bar with times, the playback controls and the story's text below them. The map is
 * hidden behind it. Swiping down, or the arrow at the top left, [onMinimize]s it to the mini
 * player.
 */
@Composable
fun FullPlayer(nowPlaying: NowPlaying, controls: PlayerControls, onMinimize: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    val dismissAt = with(LocalDensity.current) { DISMISS_DISTANCE.toPx() }

    // Once the page is scrolled to the top, dragging down further pulls the player down with
    // the finger; letting go far enough down, or flicking, minimizes it.
    val pullDown = remember(onMinimize) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (drag.value <= 0f || available.y >= 0f) return Offset.Zero
                val up = maxOf(available.y, -drag.value)
                scope.launch { drag.snapTo(drag.value + up) }
                return Offset(0f, up)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                scope.launch { drag.snapTo(drag.value + available.y) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (drag.value <= 0f) return Velocity.Zero
                if (drag.value > dismissAt || available.y > DISMISS_VELOCITY) {
                    onMinimize()
                } else {
                    drag.animateTo(0f)
                }
                return available
            }
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .offset { IntOffset(0, drag.value.roundToInt()) }
            .background(Sand)
            .testTag("full player")
            .nestedScroll(pullDown)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp)
                .size(width = 40.dp, height = 5.dp)
                .background(SandEdge, CircleShape),
        )
        Header(street = nowPlaying.street, onMinimize = onMinimize)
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
}

/** How far down letting go of the player minimizes it. */
private val DISMISS_DISTANCE = 120.dp

/** How fast a flick down minimizes the player, in pixels a second. */
private const val DISMISS_VELOCITY = 1500f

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

/** Speed, back 10 seconds, play/pause, and forward 10 seconds. */
@Composable
private fun Controls(nowPlaying: NowPlaying, controls: PlayerControls, modifier: Modifier = Modifier) {
    val speedLabel = stringResource(R.string.player_speed)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth(),
    ) {
        TextButton(
            onClick = controls.onChangeSpeed,
            shape = CircleShape,
            modifier = Modifier
                .size(width = 64.dp, height = 48.dp)
                .semantics { contentDescription = speedLabel },
        ) {
            Text(
                text = speedText(nowPlaying.speed),
                fontFamily = BrandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Ink,
                maxLines = 1,
            )
        }
        SkipButton(R.drawable.ic_replay_10, R.string.player_back_10, controls.onSkipBack)
        PlayPauseButton(nowPlaying, controls.onPlayPause)
        SkipButton(R.drawable.ic_forward_10, R.string.player_forward_10, controls.onSkipForward)
        Spacer(Modifier.width(64.dp))
    }
}

/** The speed as the speed button shows it, such as 1× or 1.25×. */
private fun speedText(speed: Float): String = speed.toString().removeSuffix(".0") + "×"

@Composable
private fun SkipButton(icon: Int, label: Int, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White, contentColor = Ink),
        modifier = Modifier.size(52.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(28.dp))
    }
}

/** The big pink button: pause while it's playing, play when paused, and play again once finished. */
@Composable
private fun PlayPauseButton(nowPlaying: NowPlaying, onClick: () -> Unit) {
    val (icon, label) = when {
        nowPlaying.playing -> R.drawable.ic_pause to R.string.player_pause
        nowPlaying.finished -> R.drawable.ic_replay to R.string.player_play_again
        else -> R.drawable.ic_play to R.string.player_play
    }
    // A darker pink edge underneath, so the button looks pressable, as in the design.
    Box(
        Modifier
            .size(width = 76.dp, height = 80.dp)
            .padding(top = 4.dp)
            .background(BougainvilleaDark, CircleShape),
        contentAlignment = Alignment.TopCenter,
    ) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(containerColor = Bougainvillea, contentColor = Color.White),
            modifier = Modifier
                .offset(y = (-4).dp)
                .size(76.dp),
        ) {
            Icon(painter = painterResource(icon), contentDescription = stringResource(label), modifier = Modifier.size(38.dp))
        }
    }
}

/** The story's text, on a white card. */
@Composable
private fun StoryText(text: String, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.player_story),
            fontFamily = BrandFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = Ink,
        )
        Text(
            text = text,
            fontFamily = BrandFontFamily,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            color = Ink,
        )
    }
}
