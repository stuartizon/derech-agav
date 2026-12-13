package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Test

class PortraitTest {

    @Test
    fun `initials are the first letters of the first and last names`() {
        assertEquals("MD", initials("Meir Dizengoff"))
        assertEquals("FL", initials("Ferdinand Lassalle"))
        assertEquals("S", initials("Shenkin"))
    }

    @Test
    fun `titles before the name are left out`() {
        assertEquals("TH", initials("Dr. Theodor Herzl"))
        assertEquals("AE", initials("Prof. Albert Einstein"))
        assertEquals("IH", initials("Rabbi Dr. Isaac Herzog"))
    }

    @Test
    fun `a title stays when it leaves only one name`() {
        assertEquals("RA", initials("Rabbi Akiva"))
        assertEquals("LB", initials("Lord Byron"))
        assertEquals("KD", initials("King David"))
        assertEquals("TZ", initials("The Zohar"))
        assertEquals("RK", initials("The Rebbe of Karlin"))
    }

    @Test
    fun `a title that's the whole name stays`() {
        assertEquals("C", initials("Captain"))
    }

    @Test
    fun `a title after the name is left out`() {
        assertEquals("DR", initials("David Rotlevy, Adv."))
    }

    @Test
    fun `a title that's also a surname stays at the end`() {
        assertEquals("AB", initials("Akiva Baron"))
    }

    @Test
    fun `a leading The is left out`() {
        assertEquals("UH", initials("The Unknown Hero"))
        assertEquals("KR", initials("The Kotzker Rebbe"))
    }

    @Test
    fun `small words and words in brackets are left out`() {
        assertEquals("EH", initials("Rabbi Eliezer ben Horkanus"))
        assertEquals("IE", initials("Ibn Ezra (HaRa'ava)"))
    }

    @Test
    fun `a word's letter is its first capital`() {
        assertEquals("AB", initials("Abd al-Raouf al-Bitar"))
    }
}
