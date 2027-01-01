package com.theakram.helium.benchmarks

import com.theakram.helium.HTMLParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PagesTest {
    /** Results can only be compared when they used the same pages. */
    @Test
    fun pagesKeepTheSameContent() {
        val expected = mapOf(
            "text" to "808841d6",
            "international" to "b5e5e812",
            "attributes" to "759f6e40",
            "references" to "0f42e4c9",
            "nested" to "2cc038f2",
            "tables" to "3294e9af",
            "scripts" to "c721b1e0",
            "foreign" to "618cf430",
            "malformed" to "faa4afe3"
        )
        val hashes = pages.mapValues { (_, page) -> page().hashCode().toHexString() }
        assertEquals(expected, hashes)
    }

    @Test
    fun onlyTheMalformedPageHasParseErrors() {
        for ((name, page) in pages) {
            val parser = HTMLParser()
            parser.parse(page())
            assertEquals(name == "malformed", parser.errors.isNotEmpty(), "$name ${parser.errors.take(3)}")
        }
    }

    @Test
    fun pagesHaveTheContentTheyAreNamedFor() {
        fun count(name: String, element: String) =
            HTMLParser().parse(pages.getValue(name)()).descendants().count { it.name == element }

        assertTrue(count("text", "p") > 50)
        assertTrue(count("attributes", "input") > 50)
        assertTrue(count("tables", "td") > 1000)
        assertTrue(count("foreign", "linearGradient") > 50)
        assertTrue(count("scripts", "script") > 20)
        val deepest = HTMLParser().parse(pages.getValue("nested")()).descendants().maxOf { node ->
            generateSequence(node) { it.parent }.count()
        }
        assertTrue(deepest > 240)
        assertTrue("©" in HTMLParser().parse(pages.getValue("references")()).outerHtml())
    }
}
