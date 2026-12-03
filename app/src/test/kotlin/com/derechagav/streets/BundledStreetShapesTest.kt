package com.derechagav.streets

import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BundledStreetShapesTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `loads the bundled street shapes`() {
        var loaded: List<Street>? = null
        composeRule.setContent { loaded = rememberStreetShapes() }

        composeRule.waitUntil(timeoutMillis = 10_000) { loaded != null }

        assertTrue(loaded!!.size > 2000)
        assertTrue(loaded!!.any { it.nameEn == "Dizengoff" })
    }
}
