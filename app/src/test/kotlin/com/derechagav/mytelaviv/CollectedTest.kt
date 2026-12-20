package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.stories.recordedStory
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectedTest {

    private val dizengoff = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv.")
    private val lassalle = recordedStory(id = 1148, name = "Ferdinand Lassalle", text = "A German socialist.")
    private val herzl = recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism.")

    /** Dizengoff's story is told on two streets, 404 and 405. */
    private val stories = Stories(mapOf(404 to dizengoff, 405 to dizengoff, 538 to lassalle, 100 to herzl))

    @Test
    fun `the stories heard come newest first`() {
        val collected = Collected.of(walked = listOf(404, 538, 100), stories = stories)

        assertEquals(listOf(herzl, lassalle, dizengoff), collected.stories)
    }

    @Test
    fun `a story told on two streets counts once, from the first of them walked`() {
        val collected = Collected.of(walked = listOf(404, 538, 405), stories = stories)

        assertEquals(listOf(lassalle, dizengoff), collected.stories)
        assertEquals(3, collected.streets)
    }

    @Test
    fun `counts every story and every street with a story, to collect`() {
        val collected = Collected.of(walked = emptyList(), stories = stories)

        assertEquals(3, collected.allStories)
        assertEquals(4, collected.allStreets)
        assertEquals(emptyList<Any>(), collected.stories)
        assertEquals(0, collected.streets)
    }
}
