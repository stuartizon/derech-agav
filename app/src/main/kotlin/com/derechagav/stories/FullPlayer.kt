package com.derechagav.stories

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.derechagav.R
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.SandEdge
import com.derechagav.walk.EndWalkBar
import com.derechagav.walk.StreetChoice
import com.derechagav.walk.StartingWalkMessage
import com.derechagav.walk.StreetPicker
import com.derechagav.walk.EndWalkDialog
import com.derechagav.walk.WalkHeader
import com.derechagav.walk.WalkProgress

/**
 * The story full screen, as in a music app: a large portrait, the person's name and the street,
 * a progress bar with times, the playback controls and the story's text below them. The map is
 * hidden behind it. The arrow at the top left [onMinimize]s it to the mini player; dragging it
 * down is up to the [PlayerSheet] it's in.
 *
 * During a [walk], the top says how the walk is going, and an End walk button floats at the
 * bottom, over the story's text, which can scroll clear of it. Before the walk's first story
 * there's nothing [nowPlaying], so it asks which street you're on, to [onChooseStreet], listing
 * the streets once the walk has found you; on a street with no story, it says the story is on its
 * way. Until then the walk is only starting: there's nothing to minimize to, so there's no
 * arrow, and End walk is Cancel. Ending a walk with a story heard asks first, as it can't be
 * undone; with none heard, there's nothing to lose, so it [onEndWalk]s at once.
 */
@Composable
fun FullPlayer(
    nowPlaying: NowPlaying?,
    controls: PlayerControls,
    onMinimize: () -> Unit,
    modifier: Modifier = Modifier,
    walk: WalkProgress? = null,
    onEndWalk: () -> Unit = {},
    onChooseStreet: (StreetChoice) -> Unit = {},
) {
    var confirmingEnd by rememberSaveable { mutableStateOf(false) }
    val starting = walk != null && nowPlaying == null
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
                    // Starting a walk, the player can't be pulled down, so the handle keeps its
                    // space but isn't drawn.
                    .alpha(if (starting) 0f else 1f)
                    .background(SandEdge, CircleShape),
            )
            when {
                walk != null -> WalkHeader(walk, starting, onMinimize)
                nowPlaying != null -> StreetHeader(street = nowPlaying.street, onMinimize = onMinimize)
            }
            if (nowPlaying != null) {
                StoryDetails(nowPlaying, controls)
            } else if (walk != null && walk.choices.isNotEmpty()) {
                StreetPicker(walk.choices, onChooseStreet, Modifier.padding(top = 28.dp))
            } else if (walk != null && walk.finding) {
                StartingWalkMessage(
                    icon = R.drawable.ic_location_unknown,
                    title = R.string.walk_cant_find_title,
                    text = R.string.walk_cant_find_body,
                    modifier = Modifier.padding(top = 96.dp),
                )
            } else if (walk != null && walk.offStreet) {
                StartingWalkMessage(
                    icon = R.drawable.ic_near_me,
                    title = R.string.walk_off_street_title,
                    text = R.string.walk_off_street_body,
                    modifier = Modifier.padding(top = 96.dp),
                )
            } else {
                StartingWalkMessage(
                    icon = R.drawable.ic_walk,
                    title = R.string.walk_first_story_title,
                    text = R.string.walk_first_story_body,
                    modifier = Modifier.padding(top = 96.dp),
                )
            }
        }
        if (walk != null) {
            EndWalkBar(
                onEndWalk = { if (walk.storiesHeard > 0) confirmingEnd = true else onEndWalk() },
                starting = starting,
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
