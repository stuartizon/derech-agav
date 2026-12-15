package com.derechagav.stories

import androidx.compose.ui.text.LinkAnnotation
import org.junit.Assert.assertEquals
import org.junit.Test

class PictureCreditTest {

    private val herzl = Credit(
        author = "Ephraim Moses Lilien",
        licence = "CC BY-SA 4.0",
        licenceUrl = "https://creativecommons.org/licenses/by-sa/4.0",
        source = "https://commons.wikimedia.org/wiki/File:Herzl.jpg",
    )

    @Test
    fun `credits the picture's author and licence, and where it's from`() {
        assertEquals("Picture: Ephraim Moses Lilien, CC BY-SA 4.0, via Wikimedia Commons", creditText(herzl).text)
    }

    @Test
    fun `leaves out an author that isn't known`() {
        assertEquals("Picture: Public domain, via Wikimedia Commons", creditText(herzl.copy(author = null, licence = "Public domain")).text)
    }

    @Test
    fun `links the licence to its terms and Wikimedia Commons to the picture's page`() {
        val links = creditText(herzl).getLinkAnnotations(0, Int.MAX_VALUE).associate { link ->
            creditText(herzl).text.substring(link.start, link.end) to (link.item as LinkAnnotation.Url).url
        }

        assertEquals(
            mapOf(
                "CC BY-SA 4.0" to "https://creativecommons.org/licenses/by-sa/4.0",
                "Wikimedia Commons" to "https://commons.wikimedia.org/wiki/File:Herzl.jpg",
            ),
            links,
        )
    }

    @Test
    fun `a licence with no terms to link to isn't a link`() {
        val credit = creditText(herzl.copy(licence = "Public domain", licenceUrl = null))

        assertEquals(listOf("Wikimedia Commons"), credit.getLinkAnnotations(0, Int.MAX_VALUE).map { credit.text.substring(it.start, it.end) })
    }
}
