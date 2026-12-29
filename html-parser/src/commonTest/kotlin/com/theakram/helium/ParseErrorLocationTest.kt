/*
 * MIT License
 *
 * Copyright (c) 2023-2026 Mohammed Akram Hussain
 * Website: https://theakram.com
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.theakram.helium

import com.theakram.helium.tree.TreeNode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.measureTime

internal class ParseErrorLocationTest {

    private fun parseErrors(html: String): List<ParseError> = HTMLParser().apply { parse(html) }.errors

    private fun fragmentErrors(html: String): List<ParseError> =
        HTMLParser().apply { parseFragment(html, TreeNode.createElement("div")) }.errors

    private fun location(offset: Int, line: Int, column: Int) = InputLocation(offset, line, column)

    /** The location of every position of [input] from [start] on, found one character at a time. */
    private fun allLocations(input: String, start: Int): List<InputLocation> = buildList {
        var line = 1
        var column = 1 + start
        var offset = start
        while (offset < input.length) {
            add(InputLocation(offset, line, column))
            val isCRLF = input.startsWith("\r\n", offset)
            if (isCRLF || input[offset] == '\n' || input[offset] == '\r') {
                line++
                column = 1
            } else {
                column++
            }
            offset += if (isCRLF) 2 else 1
        }
        add(InputLocation(offset, line, column))
    }

    @Test
    fun `an error has its offset line and column in the original input`() {
        val html = "<!DOCTYPE html>\r\n<p>one\r\n  </b>\r\n"

        val error = parseErrors(html).single()

        val expected = html.indexOf("</b>") + "</b".length
        assertEquals(location(expected, line = 3, column = 6), error.location)
        assertEquals('>', html[error.location!!.offset])
        assertEquals(expected - 2, error.position)
    }

    @Test
    fun `every kind of newline ends a line`() {
        for (newline in listOf("\n", "\r\n", "\r")) {
            val html = "a${newline}${newline}b\u0001"
            assertEquals(
                location(html.length - 1, line = 3, column = 2),
                fragmentErrors(html).single().location,
                newline.map { it.code }.toString()
            )
        }
    }

    @Test
    fun `an error at a newline is on the line that it ends`() {
        val error = fragmentErrors("ab&amp\r\nc").single()

        assertEquals("missing-semicolon-after-character-reference", error.code)
        assertEquals(location(6, line = 1, column = 7), error.location)
    }

    @Test
    fun `an error at the end of the input is just after its last character`() {
        assertEquals(location(4, line = 1, column = 5), fragmentErrors("a<b ").first().location)
        assertEquals(location(6, line = 2, column = 1), fragmentErrors("a<b \r\n").first().location)
    }

    @Test
    fun `a character outside the basic plane counts as two columns`() {
        assertEquals(location(2, line = 1, column = 3), fragmentErrors("\uD83D\uDE00\u0001").single().location)
    }

    @Test
    fun `a byte order mark counts in the offset and the column`() {
        val html = "\uFEFF<!DOCTYPE html>\u0001\r\n\u0001"

        val errors = parseErrors(html).filter { it.code == "control-character-in-input-stream" }

        assertEquals(listOf(location(16, 1, 17), location(19, 2, 1)), errors.map { it.location })
        assertEquals(listOf(15, 17), errors.map { it.position })
        assertEquals(location(1, 1, 2), fragmentErrors("\uFEFF\u0001").single().location)
    }

    @Test
    fun `errors before a limit was exceeded have locations`() {
        val parser = HTMLParser(ParserLimits(maxDepth = 3))
        assertFailsWith<ParserLimitExceededException> { parser.parse("<!DOCTYPE html>\r\n</b><p><b><i>") }
        assertEquals(location(20, line = 2, column = 4), parser.errors.single().location)
    }

    @Test
    fun `a parser that is used again finds locations in the new input`() {
        val parser = HTMLParser()
        parser.parse("\r\n\r\n\r\n</b>")
        val first = parser.errors
        parser.parseFragment("\u0001", TreeNode.createElement("div"))
        assertEquals(location(0, line = 1, column = 1), parser.errors.single().location)
        assertEquals(4, first.last().location!!.line)
    }

    @Test
    fun `every error of generated inputs has the location of its position`() {
        val random = Random(1)
        val parts = listOf(
            "\r\n", "\r\n", "\n", "\r", "\u0001", "\uD83D\uDE00", "\uFEFF", "&amp", "&notit;", "&#x80;", "&#1", "</b>",
            "<b>", "<table>", "x", " ", "<td a a>", "</p b=1/>", "<!--", "-->", "--!>", "<!DOCTYPE", " PUBLIC", "\"",
            "'", ">", "<", "=", "<![CDATA[", "]]>", "<svg>", "<title>", "</title>", "<script>", "</script>", "<?a",
            "?>", "\u0000", "</"
        )
        var errorCount = 0
        repeat(5_000) {
            val html = (0..random.nextInt(25)).joinToString("") { parts.random(random) }
            val inDocument = allLocations(html, start = if (html.startsWith('\uFEFF')) 1 else 0)
            val errors = parseErrors(html)
            for (error in errors) assertEquals(inDocument[error.position], error.location, html)
            val inFragment = allLocations(html, start = 0)
            for (error in fragmentErrors(html)) assertEquals(inFragment[error.position], error.location, html)
            errorCount += errors.size
        }
        assertTrue(errorCount > 5_000)
    }

    @Test
    fun `the time to locate an error does not grow with the number of errors`() {
        for (html in listOf("</b>", "</b>\r\n")) {
            fun parseTime(errors: Int): Duration = html.repeat(errors).let { measureTime { HTMLParser().parse(it) } }
            // 8 times the errors take about 8 times as long, but up to 64 times if each one is searched for from the
            // start. A busy computer can make one try slow, but not all of them.
            val tries = generateSequence { parseTime(10_000) to parseTime(80_000) }.take(5)
            assertTrue(tries.any { (short, long) -> long < short * 24 }, "8 times the errors take over 24 times as long")
        }
    }

    @Test
    fun `an error that the parser did not report has no location`() {
        assertNull(ParseError("eof-in-tag", 3).location)
        val error = fragmentErrors("\u0001").single()
        assertNotNull(error.location)
        assertNull(error.copy().location)
    }

    @Test
    fun `equality and destructuring only use the code and the position`() {
        // The same position after newlines are normalized
        val error = fragmentErrors("\n\u0001").single()
        val other = fragmentErrors("\r\n\u0001").single()

        assertNotEquals(error.location, other.location)
        assertEquals(error, other)
        assertEquals(error.hashCode(), other.hashCode())
        assertEquals(ParseError("control-character-in-input-stream", 1), other)
        val (code, position) = other
        assertEquals("control-character-in-input-stream" to 1, code to position)
        assertEquals("ParseError(control-character-in-input-stream at position 1)", other.toString())
    }

    @Test
    fun `a location is printed as its line and column`() {
        assertEquals("line 2, column 1", fragmentErrors("\r\n\u0001").single().location.toString())
    }
}
