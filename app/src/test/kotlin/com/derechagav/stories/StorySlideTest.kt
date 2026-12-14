package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Test

class StorySlideTest {
    @Test
    fun `moving on one story slides from where it is`() {
        assertEquals(0, slideFrom(from = 0, to = 1))
    }

    @Test
    fun `jumping ahead slides past each skipped story`() {
        // Walking A, B, C and D while A plays, A's end slides through B and C to D.
        assertEquals(0, slideFrom(from = 0, to = 3))
    }

    @Test
    fun `jumping far ahead slides past only the last few skipped stories`() {
        assertEquals(6, slideFrom(from = 0, to = 10))
    }

    @Test
    fun `going back several stories is a single slide`() {
        assertEquals(2, slideFrom(from = 5, to = 1))
    }

    @Test
    fun `sliding past many stories takes little longer than one`() {
        assertEquals(SLIDE_MILLIS, slideMillis(pages = 1))
        assertEquals(true, slideMillis(pages = 4) <= SLIDE_MILLIS * 3 / 2)
    }
}
