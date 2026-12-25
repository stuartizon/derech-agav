package com.derechagav.stories

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PictureCreditTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val herzl = Credit(
        author = "Ephraim Moses Lilien",
        licence = "CC BY-SA 4.0",
    )

    @Test
    fun `credits a CC picture's author and licence`() {
        assertEquals("Ephraim Moses Lilien, CC BY-SA 4.0", creditText(herzl))
    }

    @Test
    fun `says a portrait is an artist's impression made with Gemini`() {
        assertEquals(
            "Artist's impression, made with Gemini",
            creditText(Credit(author = "Artist's impression", licence = "made with Gemini")),
        )
    }

    @Test
    fun `credits only the licence when the author isn't known`() {
        assertEquals("CC BY 4.0", creditText(herzl.copy(author = null, licence = "CC BY 4.0")))
        assertEquals("CC BY 4.0", creditText(herzl.copy(author = "Unknown author", licence = "CC BY 4.0")))
        assertEquals("CC BY 4.0", creditText(herzl.copy(author = "Unknown", licence = "CC BY 4.0")))
    }

    @Test
    fun `a picture free of copyright needs no credit`() {
        assertNull(creditText(herzl.copy(licence = "Public domain")))
        assertNull(creditText(herzl.copy(licence = "PD-old-70")))
        assertNull(creditText(herzl.copy(licence = "CC0")))
        assertNull(creditText(herzl.copy(licence = "No restrictions")))
    }

    @Test
    fun `a caption takes the credit's place`() {
        composeRule.setContent {
            PictureCredit(
                Picture(
                    uri = "",
                    credit = Credit(author = "Artist's impression", licence = "made with Gemini"),
                    caption = "Pelted with etrogs in the Temple at Sukkot",
                ),
            )
        }

        composeRule.onNodeWithText("Pelted with etrogs in the Temple at Sukkot").assertIsDisplayed()
        composeRule.onNodeWithText("Artist's impression", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the credit is plain text, not a link`() {
        composeRule.setContent { PictureCredit(Picture(uri = "", credit = herzl)) }

        composeRule.onNodeWithText("Ephraim Moses Lilien, CC BY-SA 4.0").assert(
            SemanticsMatcher("has no links") { node ->
                node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.all { it.getLinkAnnotations(0, it.length).isEmpty() }
            },
        )
    }
}
