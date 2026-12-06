package com.derechagav.streets

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BundledStreetShapesTest {

    @Test
    fun `loads the bundled street shapes`() {
        val loaded = runBlocking { loadStreetShapes(RuntimeEnvironment.getApplication()) }

        assertTrue(loaded.size > 2000)
        assertTrue(loaded.any { it.nameEn == "Dizengoff" })
    }
}
