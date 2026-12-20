package com.derechagav.mytelaviv

import com.derechagav.stories.recordedStory
import org.junit.Assert.assertEquals
import org.junit.Test

class StorySearchTest {

    private val dizengoff = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv.")
    private val ahadHaam = recordedStory(id = 62, name = "Ahad Ha'am", text = "A Hebrew essayist.")
    private val benGurion = recordedStory(id = 251, name = "David Ben-Gurion", text = "The first prime minister.")
    private val zina = recordedStory(id = 1595, name = "Zina Dizengoff", text = "Meir Dizengoff's wife.")
    private val capek = recordedStory(id = 9000, name = "Karel Čapek", text = "A Czech writer.")
    private val stories = listOf(dizengoff, ahadHaam, benGurion, zina, capek)

    @Test
    fun `finds the stories whose name has what was typed, in any case, keeping their order`() {
        assertEquals(listOf(dizengoff, zina), storiesMatching(stories, "dIZEN"))
    }

    @Test
    fun `ignores apostrophes, hyphens and accents`() {
        assertEquals(listOf(ahadHaam), storiesMatching(stories, "ahad haam"))
        assertEquals(listOf(benGurion), storiesMatching(stories, "ben gurion"))
        assertEquals(listOf(capek), storiesMatching(stories, "capek"))
    }

    @Test
    fun `nothing typed, or only spaces, finds every story`() {
        assertEquals(stories, storiesMatching(stories, ""))
        assertEquals(stories, storiesMatching(stories, "  "))
    }

    @Test
    fun `finds nothing when no name has it`() {
        assertEquals(emptyList<Any>(), storiesMatching(stories, "allenby"))
    }
}
