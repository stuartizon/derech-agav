package com.derechagav.stories

import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.derechagav.streets.Street
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // For org.json, which comes with Android.
@Config(sdk = [34])
class StoriesTest {

    private val json = """
        {"format": 5, "groups": [
          {"id": "artists", "name": "Artists and writers", "color": "#1F7F80", "image": "bed", "subgroups": [{"id": "hebrew-poets", "name": "Hebrew poets"}]},
          {"id": "zionists", "name": "Zionists, founders and leaders", "color": "#1F4E86", "image": "fed", "subgroups": [
            {"id": "herzls-circle", "name": "Herzl's circle"}, {"id": "mayors", "name": "Mayors"}, {"id": "thinkers", "name": "Thinkers"}
          ]}
        ], "stories": [
          {"id": 456, "name": "Meir Dizengoff", "sort_name": "Dizengoff, Meir", "subgroup": "mayors", "text": "The first mayor of Tel Aviv.",
           "recording": {"sha256": "abc", "extension": "ogg", "seconds": 101.5},
           "image": {"key": "fed"},
           "streets": [404, 405]},
          {"id": 1148, "name": "Ferdinand Lassalle", "sort_name": "Lassalle, Ferdinand", "subgroup": "thinkers", "text": "A German socialist.",
           "recording": {"sha256": "def", "extension": "ogg", "seconds": 30},
           "streets": [538]},
          {"id": 740, "name": "Theodor Herzl", "sort_name": "Herzl, Theodor", "subgroup": "herzls-circle", "text": "The father of Zionism.",
           "recording": {"sha256": "ghi", "seconds": 60},
           "image": {"key": "cba"},
           "streets": [100]}
        ]}
    """.trimIndent()

    @get:Rule
    val folder = TemporaryFolder()

    /**
     * Where the recordings and images download to, with Dizengoff's recording and image and
     * Herzl's recording, but not his image yet.
     */
    private val recordingsDir: File by lazy {
        folder.newFolder("recordings").also { dir ->
            listOf("abc.ogg", "fed.webp", "ghi.mp3").forEach { File(dir, it).writeText("file") }
        }
    }

    private val stories by lazy { Stories.fromJson(json, recordingsDir) }

    private val dizengoffRecording by lazy { Recording(Uri.fromFile(File(recordingsDir, "abc.ogg")).toString(), 101.5f) }

    /** A street from the street shapes, with its permanent [id]. */
    private fun street(name: String, id: Int?) = Street(name = name, nameEn = null, lines = emptyList(), id = id)

    private val dizengoff = street("דיזנגוף", 404)

    @Test
    fun `a street has the story that lists its ID`() {
        assertEquals(
            Story(
                id = 456,
                name = "Meir Dizengoff",
                sortName = "Dizengoff, Meir",
                text = "The first mayor of Tel Aviv.",
                recording = dizengoffRecording,
                image = StoryImage(uri = Uri.fromFile(File(recordingsDir, "fed.webp")).toString()),
                color = Color(0xFF1F4E86),
            ),
            stories.forStreet(dizengoff),
        )
    }

    @Test
    fun `an image has the caption the stories file gives it, if any`() {
        val captioned = json.replace(""""key": "fed"""", """"key": "fed", "caption": "At the town hall"""")

        assertEquals("At the town hall", Stories.fromJson(captioned, recordingsDir).forStreet(dizengoff)!!.image!!.caption)
        assertNull(stories.forStreet(dizengoff)!!.image!!.caption)
    }

    @Test
    fun `a story with no image has none`() {
        val file = File(folder.root, "stories.json").apply { writeText(json) }
        File(recordingsDir, "def.ogg").writeText("file")

        assertNull(Stories.read(file, recordingsDir).forStreet(street("לסל", 538))!!.image)
    }

    @Test
    fun `a story has the color of its group`() {
        assertEquals(Color(0xFF1F4E86), stories.forStreet(dizengoff)!!.color)
        assertEquals(Color(0xFF1F4E86), stories.forStreetId(100)!!.color)
    }

    @Test
    fun `groups come in order, with the stories downloaded in each subgroup`() {
        val herzl = stories.forStreetId(100)!!

        // Lassalle's recording isn't there, and no story here is of a Hebrew poet, so those subgroups are empty.
        assertEquals(
            listOf(
                StoryGroup(
                    "Artists and writers", Color(0xFF1F7F80), image = StoryImage(Uri.fromFile(File(recordingsDir, "bed.webp")).toString()),
                    listOf(StorySubgroup("Hebrew poets", emptyList())),
                ),
                StoryGroup(
                    "Zionists, founders and leaders", Color(0xFF1F4E86), image = stories.forStreet(dizengoff)!!.image!!,
                    listOf(
                        StorySubgroup("Herzl's circle", listOf(herzl)),
                        StorySubgroup("Mayors", listOf(stories.forStreet(dizengoff)!!)),
                        StorySubgroup("Thinkers", emptyList()),
                    ),
                ),
            ),
            stories.groups,
        )
    }

    @Test
    fun `a story whose image hasn't downloaded yet is told without it`() {
        val herzl = stories.forStreet(street("הרצל", 100))!!

        assertEquals("Theodor Herzl", herzl.name)
        assertNull(herzl.image)
    }

    @Test
    fun `streets named after the same person share one story`() {
        assertSame(stories.forStreet(dizengoff), stories.forStreet(street("כיכר דיזנגוף", 405)))
    }

    @Test
    fun `a street no story lists has no story`() {
        assertNull(stories.forStreet(street("1063", 1063)))
    }

    @Test
    fun `a street with no ID has no story`() {
        assertNull(stories.forStreet(street("דיזנגוף", null)))
    }

    @Test
    fun `a story whose recording hasn't downloaded yet has no story`() {
        assertNull(stories.forStreet(street("לסל", 538)))
    }

    @Test
    fun `with no stories file downloaded yet there are no stories`() {
        val none = Stories.read(File(folder.root, "stories.json"), recordingsDir)

        assertNull(none.forStreet(dizengoff))
    }

    @Test
    fun `reads the downloaded stories file`() {
        val file = File(folder.root, "stories.json").apply { writeText(json) }

        assertEquals("Meir Dizengoff", Stories.read(file, recordingsDir).forStreet(dizengoff)?.name)
    }
}
