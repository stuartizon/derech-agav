package com.derechagav.mytelaviv

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.derechagav.stories.recordedStory
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** Watches the light on a card in My Tel Aviv while the cards scroll. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class CardShineTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun card(): Bitmap = composeRule.onNodeWithText("Story 3").captureToImage().asAndroidBitmap()

    /** Whether no pixel's red, green or blue is off by more than a few steps, as gradients are dithered by place on the screen. */
    private fun Bitmap.looksLike(other: Bitmap): Boolean = (0 until height).all { y ->
        (0 until width).all { x ->
            val (a, b) = getPixel(x, y) to other.getPixel(x, y)
            listOf(Color::red, Color::green, Color::blue).all { abs(it(a) - it(b)) <= 3 }
        }
    }

    private fun scrollBy(pixels: Float) {
        composeRule.onNode(hasScrollToIndexAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, pixels) }
        composeRule.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun `the light on a card shifts as the cards scroll, and only then`() {
        composeRule.mainClock.autoAdvance = false
        val stories = (1..30).map { recordedStory(id = it, name = "Story $it", text = "A story.") }
        composeRule.setContent {
            DerechAgavTheme {
                MyTelAvivScreen(Collected(stories, streets = 30, allStories = 1851, allStreets = 1930), onBack = {}, onAbout = {})
            }
        }
        // Once the gloss has crossed, only the scroll can change how the card looks.
        composeRule.mainClock.advanceTimeBy(5_000)
        scrollBy(300f)
        val before = card()

        composeRule.mainClock.advanceTimeBy(1_000)
        assertTrue("stays still while nothing scrolls", card().looksLike(before))

        scrollBy(150f)
        assertFalse("shifts with the scroll", card().looksLike(before))

        scrollBy(-150f)
        assertTrue("shifts back", card().looksLike(before))
    }
}
