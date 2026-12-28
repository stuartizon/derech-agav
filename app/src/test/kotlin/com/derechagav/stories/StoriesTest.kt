package com.derechagav.stories

import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.derechagav.streets.Street
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
        {"format": 4, "stories": [
          {"id": 456, "name": "Meir Dizengoff", "sort_name": "Dizengoff, Meir", "text": "The first mayor of Tel Aviv.",
           "recording": {"url": "https://audio.example/app/audio/abc.mp3", "sha256": "abc", "seconds": 101.5},
           "image": {"key": "fed"},
           "streets": [404, 405]},
          {"id": 1148, "name": "Ferdinand Lassalle", "text": "A German socialist.",
           "recording": {"url": "https://audio.example/app/audio/def.mp3", "sha256": "def", "seconds": 30},
           "streets": [538]},
          {"id": 740, "name": "Theodor Herzl", "text": "The father of Zionism.",
           "recording": {"url": "https://audio.example/app/audio/ghi.mp3", "sha256": "ghi", "seconds": 60},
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
            listOf("abc.mp3", "fed.webp", "ghi.mp3").forEach { File(dir, it).writeText("file") }
        }
    }

    private val stories by lazy { Stories.fromJson(json, recordingsDir) }

    private val dizengoffRecording by lazy { Recording(Uri.fromFile(File(recordingsDir, "abc.mp3")).toString(), 101.5f) }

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
        File(recordingsDir, "def.mp3").writeText("file")

        assertNull(Stories.read(file, recordingsDir).forStreet(street("לסל", 538))!!.image)
    }

    @Test
    fun `a story from an older stories file, with no sort name, is sorted by its name`() {
        val file = File(folder.root, "stories.json").apply { writeText(json) }
        File(recordingsDir, "def.mp3").writeText("file")

        assertEquals("Ferdinand Lassalle", Stories.read(file, recordingsDir).forStreet(street("לסל", 538))!!.sortName)
    }

    @Test
    fun `a story from an older stories file, which calls its image a picture, has it too`() {
        val older = json.replace(""""image"""", """"picture"""")

        assertEquals(stories.forStreet(dizengoff), Stories.fromJson(older, recordingsDir).forStreet(dizengoff))
    }

    private val grouped by lazy {
        val groups = """
            "groups": [
              {"id": "artists", "name": "Artists and writers", "color": "#1F7F80", "image": "bed", "subgroups": [{"id": "hebrew-poets", "name": "Hebrew poets"}]},
              {"id": "zionists", "name": "Zionists, founders and leaders", "color": "#1F4E86", "image": "fed", "subgroups": [
                {"id": "herzls-circle", "name": "Herzl's circle"}, {"id": "mayors", "name": "Mayors"}
              ]}
            ],
        """.trimIndent()
        Stories.fromJson(
            json.replace(""""stories": [""", """$groups "stories": [""")
                .replace(""""id": 456,""", """"id": 456, "subgroup": "mayors",""")
                .replace(""""id": 740,""", """"id": 740, "subgroup": "herzls-circle","""),
            recordingsDir,
        )
    }

    @Test
    fun `a story has the color of its group`() {
        assertEquals(Color(0xFF1F4E86), grouped.forStreet(dizengoff)!!.color)
        assertEquals(Color(0xFF1F4E86), grouped.forStreetId(100)!!.color)
    }

    @Test
    fun `groups come in order, with the stories downloaded in each subgroup`() {
        val herzl = grouped.forStreetId(100)!!
        assertNotNull(grouped.forStreet(dizengoff)!!.image)

        // Bialik's story isn't there, so Artists and writers has an empty subgroup. Nor is its image.
        assertEquals(
            listOf(
                StoryGroup("Artists and writers", Color(0xFF1F7F80), image = null, listOf(StorySubgroup("Hebrew poets", emptyList()))),
                StoryGroup(
                    "Zionists, founders and leaders", Color(0xFF1F4E86), image = grouped.forStreet(dizengoff)!!.image,
                    listOf(
                        StorySubgroup("Herzl's circle", listOf(herzl)),
                        StorySubgroup("Mayors", listOf(grouped.forStreet(dizengoff)!!)),
                    ),
                ),
            ),
            grouped.groups,
        )
    }

    @Test
    fun `an older stories file has no groups, and its stories no color`() {
        assertEquals(emptyList<StoryGroup>(), stories.groups)
        assertNull(stories.forStreet(dizengoff)!!.color)
    }

    @Test
    fun `a story has the color of its group`() {
        val groups = """
            "groups": [
              {"id": "artists", "name": "Artists and writers", "color": "#1F7F80", "cover": 240, "subgroups": [{"id": "hebrew-poets", "name": "Hebrew poets"}]},
              {"id": "zionists", "name": "Zionists, founders and leaders", "color": "#1F4E86", "cover": 740, "subgroups": [
                {"id": "herzls-circle", "name": "Herzl's circle"}, {"id": "mayors", "name": "Mayors"}
              ]}
            ],
        """.trimIndent()
        val grouped = Stories.fromJson(
            json.replace(""""stories": [""", """$groups "stories": [""")
                .replace(""""id": 456,""", """"id": 456, "subgroup": "mayors",""")
                .replace(""""id": 740,""", """"id": 740, "subgroup": "herzls-circle","""),
            recordingsDir,
        )

        assertEquals(Color(0xFF1F4E86), grouped.forStreet(dizengoff)!!.color)
        assertEquals(Color(0xFF1F4E86), grouped.forStreetId(100)!!.color)
    }

    @Test
    fun `a story from an older stories file, with no groups, has no color`() {
        assertNull(stories.forStreet(dizengoff)!!.color)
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
