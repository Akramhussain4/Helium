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

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Inputs with many tokens that each look for an element on a deep stack of open elements, which the parser must handle
 * in time proportional to their length: most take minutes if a token goes through the whole stack.
 *
 * Each test checks the number of parse errors, since a token that finds another element than it should changes it.
 */
internal class SlowInputTest {

    private fun assertErrorCount(expected: Int, html: String) {
        val parser = HTMLParser()
        parser.parse("<!doctype html>$html")
        assertEquals(expected, parser.errors.size)
    }

    // Each count includes one error for the elements still open at the end of the file

    @Test
    fun `heading end tags without an open heading are ignored in linear time`() =
        assertErrorCount(COUNT + 1, "<div>".repeat(COUNT) + "</h1>".repeat(COUNT))

    @Test
    fun `heading end tags whose heading is out of scope are ignored in linear time`() =
        assertErrorCount(COUNT + 1, "<h1><object>" + "<div>".repeat(COUNT) + "</h1>".repeat(COUNT))

    @Test
    fun `foreign end tags without an open element are ignored in linear time`() =
        // Each is one error in foreign content and another in body
        assertErrorCount(2 * COUNT + 1, "<svg>" + "<g>".repeat(COUNT) + "</x>".repeat(COUNT))

    @Test
    fun `foreign end tags whose element is beyond an HTML element are ignored in linear time`() =
        assertErrorCount(2 * COUNT + 1, "<svg><x><desc><div><svg>" + "<g>".repeat(COUNT) + "</x>".repeat(COUNT))

    @Test
    fun `start tags that look for a p element out of scope parse in linear time`() =
        assertErrorCount(1, "<p><object>" + "<div>".repeat(COUNT))

    @Test
    fun `text in many blocks in a formatting element parses in linear time`() =
        assertErrorCount(1, "<b>" + "<div>".repeat(COUNT) + "x".repeat(3 * COUNT))

    private companion object {
        const val COUNT = 100_000
    }
}
