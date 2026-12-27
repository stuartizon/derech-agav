package com.derechagav.mytelaviv

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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

/** Watches a card in My Tel Aviv for the gloss that crosses it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CardGlossTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun card(): Bitmap = composeRule.onNodeWithText("Meir Dizengoff").captureToImage().asAndroidBitmap()

    /** Whether the card looks any different from [plain] at some moment in the next [millis]. */
    private fun changesWithin(millis: Long, plain: Bitmap): Boolean = (0 until millis step 200).any {
        composeRule.mainClock.advanceTimeBy(200)
        !card().sameAs(plain)
    }

    @Test
    fun `a gloss crosses the cards once when the page opens, and again only after a long while`() {
        composeRule.mainClock.autoAdvance = false
        val stories = listOf(recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."))
        composeRule.setContent {
            DerechAgavTheme {
                MyTelAvivScreen(Collected(stories, streets = 1, allStories = 1851, allStreets = 1930), onBack = {}, onAbout = {})
            }
        }
        composeRule.mainClock.advanceTimeBy(200)
        val plain = card()

        assertTrue("crosses once", changesWithin(4_000, plain))
        composeRule.mainClock.advanceTimeBy(4_000)
        assertFalse("then stays plain", changesWithin(30_000, plain))
        assertTrue("crosses again", changesWithin(30_000, plain))
    }
}
