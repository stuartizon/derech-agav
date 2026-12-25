package com.derechagav.stories

import android.net.Uri
import com.derechagav.streets.Street
import java.io.File
import org.json.JSONObject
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
        {"format": 3, "stories": [
          {"id": 456, "name": "Meir Dizengoff", "sort_name": "Dizengoff, Meir", "text": "The first mayor of Tel Aviv.",
           "recording": {"url": "https://audio.example/app/audio/abc.mp3", "sha256": "abc", "seconds": 101.5},
           "picture": {"key": "fed",
                       "credit": {"author": "Unknown author", "licence": "Public domain", "licence_url": null,
                                  "source": "https://commons.wikimedia.org/wiki/File:Meir_Dizengoff.jpg"}},
           "streets": [404, 405]},
          {"id": 1148, "name": "Ferdinand Lassalle", "text": "A German socialist.",
           "recording": {"url": "https://audio.example/app/audio/def.mp3", "sha256": "def", "seconds": 30},
           "streets": [538]},
          {"id": 740, "name": "Theodor Herzl", "text": "The father of Zionism.",
           "recording": {"url": "https://audio.example/app/audio/ghi.mp3", "sha256": "ghi", "seconds": 60},
           "picture": {"key": "cba",
                       "credit": {"author": "Ephraim Moses Lilien", "licence": "CC BY-SA 4.0",
                                  "licence_url": "https://creativecommons.org/licenses/by-sa/4.0",
                                  "source": "https://commons.wikimedia.org/wiki/File:Herzl.jpg"}},
           "streets": [100]}
        ]}
    """.trimIndent()

    @get:Rule
    val folder = TemporaryFolder()

    /**
     * Where the recordings and pictures download to, with Dizengoff's recording and picture and
     * Herzl's recording, but not his picture yet.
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
                picture = Picture(
                    uri = Uri.fromFile(File(recordingsDir, "fed.webp")).toString(),
                    credit = Credit(
                        author = "Unknown author",
                        licence = "Public domain",
                    ),
                ),
            ),
            stories.forStreet(dizengoff),
        )
    }

    @Test
    fun `a picture has the caption the stories file gives it, if any`() {
        val captioned = json.replace(""""key": "fed",""", """"key": "fed", "caption": "At the town hall",""")

        assertEquals("At the town hall", Stories.fromJson(captioned, recordingsDir).forStreet(dizengoff)!!.picture!!.caption)
        assertNull(stories.forStreet(dizengoff)!!.picture!!.caption)
    }

    @Test
    fun `a picture painted for the app has a caption and no credit`() {
        val painted = JSONObject(json)
        painted.getJSONArray("stories").getJSONObject(0)
            .put("picture", JSONObject().put("key", "fed").put("caption", "At the town hall"))

        val picture = Stories.fromJson(painted.toString(), recordingsDir).forStreet(dizengoff)!!.picture!!

        assertEquals("At the town hall", picture.caption)
        assertNull(picture.credit)
    }

    @Test
    fun `a story with no picture has none`() {
        val file = File(folder.root, "stories.json").apply { writeText(json) }
        File(recordingsDir, "def.mp3").writeText("file")

        assertNull(Stories.read(file, recordingsDir).forStreet(street("לסל", 538))!!.picture)
    }

    @Test
    fun `a story from an older stories file, with no sort name, is sorted by its name`() {
        val file = File(folder.root, "stories.json").apply { writeText(json) }
        File(recordingsDir, "def.mp3").writeText("file")

        assertEquals("Ferdinand Lassalle", Stories.read(file, recordingsDir).forStreet(street("לסל", 538))!!.sortName)
    }

    @Test
    fun `a story whose picture hasn't downloaded yet is told without it`() {
        val herzl = stories.forStreet(street("הרצל", 100))!!

        assertEquals("Theodor Herzl", herzl.name)
        assertNull(herzl.picture)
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
