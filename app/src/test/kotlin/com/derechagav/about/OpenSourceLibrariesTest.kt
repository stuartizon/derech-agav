package com.derechagav.about

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OpenSourceLibrariesTest {

    private val libraries = ApplicationProvider.getApplicationContext<Context>().openSourceLibraries()

    @Test
    fun `every library the app ships with has its license text`() {
        val missing = libraries.filter { library -> library.licenses.none { it.text.isNotBlank() } }

        assertEquals(emptyList<String>(), missing.map { it.name })
    }

    @Test
    fun `MapLibre's license has its copyright filled in, not a template`() {
        val mapLibre = libraries.single { it.name == "MapLibre Android" }

        assertTrue(mapLibre.licenses.all { "Copyright (c) 2021 MapLibre contributors" in it.text })
    }
}
