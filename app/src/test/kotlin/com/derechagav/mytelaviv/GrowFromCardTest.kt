package com.derechagav.mytelaviv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GrowFromCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the page stays solid until it's almost back in its card, so the card never shows through it`() {
        val card = OpenedCard(storyId = 1, bounds = Rect(Offset(100f, 100f), Size(100f, 140f)), corner = CardSize.Large.corner)
        composeRule.setContent {
            Box(Modifier.fillMaxSize().background(Color.Red)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .growFrom(card, picture = { Rect(Offset(20f, 60f), Size(280f, 280f)) }, fraction = { 0.05f })
                        .background(Color.Blue),
                )
            }
        }

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()

        assertEquals(Color.Blue, pixels[150, 170])
    }
}
