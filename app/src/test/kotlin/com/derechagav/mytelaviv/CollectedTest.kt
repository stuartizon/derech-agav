package com.derechagav.mytelaviv

import androidx.compose.ui.graphics.Color
import com.derechagav.stories.Stories
import com.derechagav.stories.StoryGroup
import com.derechagav.stories.StoryImage
import com.derechagav.stories.StorySubgroup
import com.derechagav.stories.recordedStory
import com.derechagav.streets.Street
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
    fun `each story comes with the names of the streets it was heard on, but not its others`() {
        val streets = listOf(
            Street("דיזנגוף", "Dizengoff", emptyList(), id = 404), Street("כיכר דיזנגוף", "Dizengoff Square", emptyList(), id = 405),
            Street("לסל", null, emptyList(), id = 538), Street("הרצל", "Herzl", emptyList(), id = 100),
        )

        val collected = Collected.of(walked = listOf(405, 538, 404), stories = stories, streets = streets)

        assertEquals(mapOf(dizengoff.id to listOf("Dizengoff Square", "Dizengoff"), lassalle.id to listOf("לסל")), collected.streetNames)
    }

    @Test
    fun `counts every story and every street with a story, to collect`() {
        val collected = Collected.of(walked = emptyList(), stories = stories)

        assertEquals(3, collected.allStories)
        assertEquals(4, collected.allStreets)
        assertEquals(emptyList<Any>(), collected.stories)
        assertEquals(0, collected.streets)
    }

    @Test
    fun `each group has the stories heard in it, in alphabetical order, of all there are`() {
        val zionists = StoryGroup(
            "Zionists", Color.Blue, StoryImage("file:///herzl.webp"),
            listOf(StorySubgroup("Leaders", listOf(herzl, dizengoff)), StorySubgroup("Thinkers", listOf(lassalle))),
        )
        val stories = Stories(mapOf(404 to dizengoff, 538 to lassalle, 100 to herzl), groups = listOf(zionists))

        val collected = Collected.of(walked = listOf(100, 404), stories = stories)

        val group = collected.groups.single()
        assertEquals(2, group.heard)
        assertEquals(3, group.all)
        // Thinkers has no story heard yet, so it stays a surprise.
        assertEquals(listOf(CollectedSubgroup("Leaders", heard = listOf(dizengoff, herzl), all = 2)), group.subgroups)
    }

    @Test
    fun `a group with no story heard is there too`() {
        val view = StoryImage("file:///view.webp")
        val places = StoryGroup("Places", Color.Red, image = view, listOf(StorySubgroup("Cities", listOf(herzl, lassalle))))
        val stories = Stories(mapOf(404 to dizengoff, 538 to lassalle, 100 to herzl), groups = listOf(places))

        val collected = Collected.of(walked = listOf(404), stories = stories)

        assertEquals(listOf(CollectedGroup("Places", Color.Red, view, all = 2, subgroups = emptyList())), collected.groups)
    }

    private fun street(id: Int, vararg neighborhoods: String) =
        Street(name = "$id", nameEn = null, lines = emptyList(), id = id, neighborhoods = neighborhoods.toList())

    @Test
    fun `a street counts in every neighborhood it's in`() {
        val streets = listOf(street(404, "Lev HaIr", "Old North"), street(538, "Old North"))

        val collected = Collected.of(walked = listOf(404), stories = stories, streets = streets)

        assertEquals(listOf(Neighborhood("Lev HaIr", 1, 1), Neighborhood("Old North", 1, 2)), collected.neighborhoods)
    }

    @Test
    fun `neighborhoods count only the streets with a story`() {
        val streets = listOf(street(404, "Old North"), street(999, "Old North"), street(998, "Expo"))

        val collected = Collected.of(walked = listOf(404, 999), stories = stories, streets = streets)

        assertEquals(listOf(Neighborhood("Old North", 1, 1)), collected.neighborhoods)
    }

    @Test
    fun `neighborhoods come with the largest share colored in first, not the most streets`() {
        val streets = listOf(street(404, "Big"), street(405, "Big"), street(538, "Big"), street(100, "Small"))

        val collected = Collected.of(walked = listOf(404, 405, 100), stories = stories, streets = streets)

        assertEquals(listOf(Neighborhood("Small", 1, 1), Neighborhood("Big", 2, 3)), collected.neighborhoods)
    }

    @Test
    fun `neighborhoods with the same share colored in come in alphabetical order, those not started last`() {
        val streets = listOf(
            street(404, "Yad Eliyahu", "Florentin", "neve Tzedek"),
            street(405, "Yad Eliyahu", "Florentin"),
            street(538, "Old North", "neve Tzedek", "Bitzaron"),
        )

        val collected = Collected.of(walked = listOf(404), stories = stories, streets = streets)

        assertEquals(listOf("Florentin", "neve Tzedek", "Yad Eliyahu", "Bitzaron", "Old North"), collected.neighborhoods.map { it.name })
    }
}
