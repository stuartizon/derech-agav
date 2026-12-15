package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PictureCreditTest {

    private val herzl = Credit(
        author = "Ephraim Moses Lilien",
        licence = "CC BY-SA 4.0",
        licenceUrl = "https://creativecommons.org/licenses/by-sa/4.0",
        source = "https://commons.wikimedia.org/wiki/File:Herzl.jpg",
    )

    @Test
    fun `credits a CC picture's author and licence`() {
        assertEquals("Ephraim Moses Lilien, CC BY-SA 4.0", creditText(herzl))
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
}
