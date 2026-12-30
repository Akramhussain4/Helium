package com.theakram.helium.demo.data

import kotlin.test.Test
import kotlin.test.assertEquals

class WikipediaTest {
    @Test
    fun encodesTitles() {
        for (title in listOf("AC/DC", "Björk", "100% wool", "C++", "What? #1", "東京")) {
            assertEquals(title, decodeTitle(encodeTitle(title)))
        }
        assertEquals("AC%2FDC", encodeTitle("AC/DC"))
        assertEquals("a%zz%", decodeTitle("a%zz%"))
    }
}
