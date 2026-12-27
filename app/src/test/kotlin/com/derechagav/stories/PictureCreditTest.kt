package com.derechagav.stories

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
    fun `says what the picture shows`() {
        composeRule.setContent {
            PictureCredit(Picture(uri = "", caption = "Pelted with etrogs in the Temple at Sukkot"))
        }

        composeRule.onNodeWithText("Pelted with etrogs in the Temple at Sukkot").assertIsDisplayed()
    }

    @Test
    fun `a picture with no caption has nothing under it`() {
        composeRule.setContent { PictureCredit(Picture(uri = "", credit = herzl)) }

        composeRule.onNodeWithText("Ephraim Moses Lilien", substring = true).assertDoesNotExist()
    }
}
