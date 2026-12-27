package com.derechagav.stories

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PictureCaptionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `says what the picture shows`() {
        composeRule.setContent {
            PictureCaption(Picture(uri = "", caption = "Pelted with etrogs in the Temple at Sukkot"))
        }

        composeRule.onNodeWithText("Pelted with etrogs in the Temple at Sukkot").assertIsDisplayed()
    }

    @Test
    fun `a picture with no caption has nothing under it`() {
        composeRule.setContent { PictureCaption(Picture(uri = "")) }

        composeRule.onAllNodes(hasText("", substring = true)).assertCountEquals(0)
    }
}
