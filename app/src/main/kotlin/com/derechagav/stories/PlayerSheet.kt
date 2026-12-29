package com.derechagav.stories

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * How far the full player is open, as a panel that slides up from the bottom of the screen
 * over the map and the mini player: 0 is closed, 1 covers the screen. Dragging moves it with the
 * finger, and letting go settles it open or closed, carrying on at the speed of the finger.
 *
 * A story opened from its card in My Tel Aviv opens and closes with one too, but grows out of the
 * card instead of sliding. That one moves at [oneSpeed], so however it's closed, it goes back the
 * way it came. The full player instead slides away quickly, and gently when it's let go.
 */
@Stable
class PlayerSheet internal constructor(
    open: Boolean,
    private val scope: CoroutineScope,
    private val flingVelocity: Float,
    private val oneSpeed: Boolean = false,
) {
    /** How far open it is right now, from 0 (minimized) to 1 (open). */
    var fraction by mutableFloatStateOf(if (open) 1f else 0f)
        private set

    /** Whether it's open or opening, rather than minimized or minimizing. */
    var isOpen by mutableStateOf(open)
        private set

    /**
     * How far the top of the panel moves between closed and open, in pixels: the height of the
     * screen.
     */
    var travel by mutableFloatStateOf(1f)

    private var settling: Job? = null

    fun open() = settle(open = true, velocity = 0f, stiffness = OPENING)

    /** Slides it away quickly, as for the arrow or Back. */
    fun minimize() = settle(open = false, velocity = 0f, stiffness = Spring.StiffnessMedium)

    /** Moves the sheet with a finger that's moved [deltaY] pixels, down being positive. */
    fun dragBy(deltaY: Float) {
        settling?.cancel()
        fraction = (fraction - deltaY / travel).coerceIn(0f, 1f)
    }

    /**
     * Lets go of the sheet, with the finger moving at [velocityY] pixels a second, down being
     * positive. A flick goes the way it was flicked. Otherwise the sheet moves on only once it's
     * been dragged a little way from where it started, and springs back if not.
     */
    fun release(velocityY: Float) {
        val open = when {
            velocityY < -flingVelocity -> true
            velocityY > flingVelocity -> false
            isOpen -> fraction > 1f - SETTLE_FRACTION
            else -> fraction > SETTLE_FRACTION
        }
        settle(open, velocityY, Spring.StiffnessLow)
    }

    private fun settle(open: Boolean, velocity: Float, stiffness: Float) {
        isOpen = open
        settling?.cancel()
        // A fast flick can carry the spring past open or minimized, so it stops there instead.
        settling = scope.launch {
            animate(
                initialValue = fraction,
                targetValue = if (open) 1f else 0f,
                initialVelocity = -velocity / travel,
                animationSpec = if (oneSpeed) {
                    spring(Spring.DampingRatioNoBouncy, OPENING, visibilityThreshold = LANDED)
                } else {
                    spring(Spring.DampingRatioNoBouncy, stiffness)
                },
            ) { value, _ -> fraction = value.coerceIn(0f, 1f) }
        }
    }

    /**
     * Lets the full player's page be pulled down with the finger once it's scrolled to the top,
     * and pushed back up again before it scrolls.
     */
    val pullDown = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || fraction >= 1f || available.y >= 0f) return Offset.Zero
            val up = maxOf(available.y, -(1f - fraction) * travel)
            dragBy(up)
            return Offset(0f, up)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            dragBy(available.y)
            return Offset(0f, available.y)
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (fraction >= 1f) return Velocity.Zero
            release(available.y)
            return available
        }
    }
}

/** How quickly the sheet opens. */
private const val OPENING = Spring.StiffnessMediumLow

/**
 * How near its place a story opened from its card has to be to stop there. A spring otherwise stops
 * a hundredth of the way off, which is far enough to see the card jump the last bit.
 */
private const val LANDED = 0.002f

/** How far from where it started the sheet has to be dragged to move on when let go. */
private const val SETTLE_FRACTION = 0.2f

/**
 * A sheet that's minimized to start with, and stays open or minimized when the screen rotates. At
 * [oneSpeed], it closes as fast as it opens, however it's closed.
 */
@Composable
fun rememberPlayerSheet(oneSpeed: Boolean = false): PlayerSheet {
    val scope = rememberCoroutineScope()
    val flingVelocity = with(LocalDensity.current) { FLING_VELOCITY.toPx() }
    return rememberSaveable(
        saver = Saver(save = { it.isOpen }, restore = { PlayerSheet(it, scope, flingVelocity, oneSpeed) }),
    ) { PlayerSheet(false, scope, flingVelocity, oneSpeed) }
}

/** How fast a flick has to be to open or minimize the sheet, a second. */
private val FLING_VELOCITY = 600.dp
