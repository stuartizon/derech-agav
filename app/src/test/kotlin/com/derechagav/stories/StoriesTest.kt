package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) // For org.json, which comes with Android.
@Config(sdk = [34])
class StoriesTest {

    private val streets = """
        {"streets": [
          {"street": "דיזנגוף", "guide_entry": "דיזנגוף, מאיר", "guide_entry_matched_by": "checked"},
          {"street": "כיכר דיזנגוף", "guide_entry": "דיזנגוף, מאיר", "guide_entry_matched_by": "similar name"},
          {"street": "לסל", "guide_entry": "לסל, פרדיננד", "guide_entry_matched_by": "similar name"},
          {"street": "1063", "guide_entry": null, "guide_entry_matched_by": "checked"}
        ]}
    """.trimIndent()

    private val guide = """
        {"model": "claude", "entries": [
          {"letter": "ד", "he_name": "דיזנגוף, מאיר", "input_hash": "a", "name": "Meir Dizengoff",
           "text": "The first mayor of Tel Aviv."},
          {"letter": "ל", "he_name": "לסל, פרדיננד", "input_hash": "b", "name": "Ferdinand Lassalle",
           "text": "A German socialist."}
        ]}
    """.trimIndent()

    private val stories = Stories.fromJson(streets = streets, guide = guide)

    @Test
    fun `a street matched to a guide entry has that entry's English story`() {
        val story = stories.forStreet("דיזנגוף")

        assertEquals(Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv."), story)
    }

    @Test
    fun `streets named after the same person share one story`() {
        assertSame(stories.forStreet("דיזנגוף"), stories.forStreet("כיכר דיזנגוף"))
    }

    @Test
    fun `a street with no entry has no story`() {
        assertNull(stories.forStreet("1063"))
    }

    @Test
    fun `a street that isn't in the streets file has no story`() {
        assertNull(stories.forStreet("רחוב שאינו קיים"))
    }

    @Test
    fun `an entry with no translation has no story`() {
        val untranslated = Stories.fromJson(streets = streets, guide = """{"entries": []}""")

        assertNull(untranslated.forStreet("דיזנגוף"))
    }
}
