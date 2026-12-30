package com.theakram.helium.demo.html

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProblemTest {
    private fun problems(html: String) =
        parsePage(html).problems.map { "${it.line}: ${it.description} [${html.substring(it.start, it.end)}]" }

    @Test
    fun describesMistakes() {
        fun check(html: String, vararg expected: String) =
            assertEquals(expected.toList(), problems("<!doctype html>$html"))

        check("<p><b>a<i>b</b>c</i>", "1: </b> doesn't match the tag that is open [</b>]")
        check(
            "<p><b>a<p>b",
            "1: <p> isn't expected here [<p>]",
            "1: The document ends while a tag is still open []",
        )
        check("\n<table>ab<tr><td>c</table>", "2: Text before <tr> that isn't allowed there [<tr>]")
        val link = "[<a href=/menu class=\"a\"class=b>]"
        check(
            "<a href=/menu class=\"a\"class=b>Fish &amp Chips</a>",
            "1: Missing whitespace between attributes $link",
            "1: Duplicate attribute $link",
            "1: Missing semicolon after character reference [&amp]",
        )
    }

    @Test
    fun describesAMissingDoctype() {
        assertEquals(listOf("1: The document doesn't start with <!doctype html> [<p>]"), problems("<p>Hi</p>"))
        assertEquals(listOf("1: The document doesn't start with <!doctype html> []"), problems(""))
        assertEquals(emptyList(), problems("<!doctype html><p>Hi</p>"))
    }

    @Test
    fun marksMistakesInsideTheInput() {
        val pieces = listOf(
            "<", ">", "</b>", "<b", "&amp", "\r\n", "\uFEFF", "\u0000",
            "<!--", "<table>", "x", " ", "'", "=", "<!doctype", "😀",
        )
        val random = Random(7)
        repeat(20_000) {
            val html = (0..random.nextInt(10)).joinToString("") { pieces.random(random) }
            for (problem in parsePage(html).problems) {
                assertTrue(problem.start in 0..problem.end && problem.end <= html.length, html)
            }
        }
    }
}
