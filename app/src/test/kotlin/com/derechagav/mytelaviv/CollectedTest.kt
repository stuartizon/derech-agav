package com.derechagav.mytelaviv

import com.derechagav.stories.Stories
import com.derechagav.stories.recordedStory
import org.junit.Assert.assertEquals
import org.junit.Test

class CollectedTest {

    private val dizengoff = recordedStory(456, "Meir Dizengoff", "The first mayor of Tel Aviv.", sortName = "Dizengoff, Meir")
    private val lassalle = recordedStory(1148, "Ferdinand Lassalle", "A German socialist.", sortName = "Lassalle, Ferdinand")
    private val herzl = recordedStory(740, "Theodor Herzl", "The father of Zionism.", sortName = "Herzl, Theodor")

    /** Dizengoff's story is told on two streets, 404 and 405. */
    private val stories = Stories(mapOf(404 to dizengoff, 405 to dizengoff, 538 to lassalle, 100 to herzl))

    @Test
    fun `the stories heard come in alphabetical order of their sort names`() {
        val collected = Collected.of(walked = listOf(538, 100, 404), stories = stories)

        assertEquals(listOf(dizengoff, herzl, lassalle), collected.stories)
    }

    @Test
    fun `sorting ignores case and accents`() {
        val eliav = recordedStory(1, "Arie Lova Eliav", "A politician.", sortName = "Eliav, Arie Lova")
        val zola = recordedStory(2, "Émile Zola", "A French writer.", sortName = "Zola, Émile")
        val zeira = recordedStory(3, "Mordechai Zeira", "A composer.", sortName = "Zeira, Mordechai")
        val akiva = recordedStory(4, "Rabbi Akiva", "A sage.", sortName = "akiva")
        val emigres = recordedStory(5, "Émigrés", "A word.", sortName = "Émigrés")
        val stories = Stories(mapOf(1 to eliav, 2 to zola, 3 to zeira, 4 to akiva, 5 to emigres))

        val collected = Collected.of(walked = listOf(1, 2, 3, 4, 5), stories = stories)

        assertEquals(listOf(akiva, eliav, emigres, zeira, zola), collected.stories)
    }

    @Test
    fun `a story told on two streets counts once, from the first of them walked`() {
        val collected = Collected.of(walked = listOf(404, 538, 405), stories = stories)

        assertEquals(listOf(dizengoff, lassalle), collected.stories)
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
