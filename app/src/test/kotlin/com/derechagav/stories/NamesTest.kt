package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NamesTest {

    @Test
    fun `a name spelled a little differently takes the street's spelling`() {
        assertEquals("Oscar Schindler", spelledLikeStreet(person = "Oskar Schindler", street = "Oscar Schindler"))
        assertEquals("Karmi", spelledLikeStreet(person = "Carmi", street = "Karmi"))
    }

    @Test
    fun `a full name keeps its other words, respelling only the one the street shares`() {
        assertEquals("Dr. Haim Hisin", spelledLikeStreet(person = "Dr. Haim Hissin", street = "Hisin"))
        assertEquals("Nahum Sokolow", spelledLikeStreet(person = "Nahum Sokolov", street = "Sokolow Street"))
    }

    @Test
    fun `titles stay when the rest of the name is the street's`() {
        assertEquals("Dr. Nahum Goldman", spelledLikeStreet(person = "Dr. Nahum Goldmann", street = "Nahum Goldman"))
    }

    @Test
    fun `different names are left alone`() {
        assertEquals("Meir Dizengoff", spelledLikeStreet(person = "Meir Dizengoff", street = "Dizengoff"))
        assertEquals("Millet", spelledLikeStreet(person = "Millet", street = "Dohan"))
    }

    @Test
    fun `a word isn't respelled to one with more in front of it`() {
        assertEquals(
            "The Rebbe of Peshischa",
            spelledLikeStreet(person = "The Rebbe of Peshischa", street = "HaRabbi MiPeshischa"),
        )
    }

    @Test
    fun `short words need to match exactly`() {
        assertEquals("Rabbi Aha", spelledLikeStreet(person = "Rabbi Aha", street = "Rabi Ada"))
    }

    @Test
    fun `a street with only a Hebrew name changes nothing`() {
        assertEquals("Ferdinand Lassalle", spelledLikeStreet(person = "Ferdinand Lassalle", street = "לסל"))
    }

    @Test
    fun `the same name ignores spelling, case, punctuation, titles and words like Street`() {
        assertTrue(sameName("Karmi", "Carmi"))
        assertTrue(sameName("Shaar Yashuv", "She'ar Yashuv"))
        assertTrue(sameName("Nahum Goldman", "Dr. Nahum Goldman"))
        assertTrue(sameName("Itamar Ben Avi", "Itamar Ben-Avi"))
        assertTrue(sameName("Emunim Street", "Emunim"))
    }

    @Test
    fun `a full name isn't the same as the surname alone`() {
        assertFalse(sameName("Dizengoff", "Meir Dizengoff"))
        assertFalse(sameName("Dohan", "Millet"))
    }
}
