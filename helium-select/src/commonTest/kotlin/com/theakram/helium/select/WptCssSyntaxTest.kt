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

package com.theakram.helium.select

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

/**
 * The tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef in css/css-syntax/ that say
 * something about selectors.
 */
class WptCssSyntaxTest {

    // The pages compare the serialization. Here the input and its serialization have to match the same elements.
    private fun runAnb(count: Int, rows: List<Pair<String, String?>>) = runCases(count) {
        val list = parsePage((1..12).joinToString("") { "<p id=p$it>" }).body
        for ((input, expected) in rows) case(input) {
            if (expected == null) {
                assertInvalid(":nth-child($input)")
            } else {
                val ids = list.querySelectorAll(":nth-child($expected)").ids()
                assertEquals(ids, list.querySelectorAll(":nth-child($input)").ids())
            }
        }
    }

    @Test
    fun `anb parsing`() = runAnb(
        67,
        listOf(
            "odd" to "2n+1",
            "even" to "2n",
            "1" to "1",
            "+1" to "1",
            "-1" to "-1",
            "5n" to "5n",
            "5N" to "5n",
            "+n" to "n",
            "n" to "n",
            "N" to "n",
            "+ n" to null,
            "-n" to "-n",
            "-N" to "-n",
            "5n-5" to "5n-5",
            "+n-5" to "n-5",
            "n-5" to "n-5",
            "+ n-5" to null,
            "-n-5" to "-n-5",
            "5n +5" to "5n+5",
            "5n -5" to "5n-5",
            "+n +5" to "n+5",
            "n +5" to "n+5",
            "+n -5" to "n-5",
            "+ n +5" to null,
            "n 5" to null,
            "-n +5" to "-n+5",
            "-n -5" to "-n-5",
            "-n 5" to null,
            "5n- 5" to "5n-5",
            "5n- -5" to null,
            "5n- +5" to null,
            "-5n- 5" to "-5n-5",
            "+n- 5" to "n-5",
            "n- 5" to "n-5",
            "+ n- 5" to null,
            "n- +5" to null,
            "n- -5" to null,
            "-n- 5" to "-n-5",
            "-n- +5" to null,
            "-n- -5" to null,
            "5n + 5" to "5n+5",
            "5n - 5" to "5n-5",
            "5n + +5" to null,
            "5n + -5" to null,
            "5n - +5" to null,
            "5n - -5" to null,
            "+n + 5" to "n+5",
            "n + 5" to "n+5",
            "+ n + 5" to null,
            "+n - 5" to "n-5",
            "+n + +5" to null,
            "+n + -5" to null,
            "+n - +5" to null,
            "+n - -5" to null,
            "-n + 5" to "-n+5",
            "-n - 5" to "-n-5",
            "-n + +5" to null,
            "-n + -5" to null,
            "-n - +5" to null,
            "-n - -5" to null,
            "1 - n" to null,
            "0 - n" to null,
            "-1 + n" to null,
            "2 n + 2" to null,
            "- 2n" to null,
            "+ 2n" to null,
            "+2 n" to null
        )
    )

    @Test
    fun `anb serialization`() = runAnb(
        20,
        listOf(
            "1" to "1",
            "+1" to "1",
            "-1" to "-1",
            "0n + 0" to "0",
            "0n + 1" to "1",
            "0n - 1" to "-1",
            "1n" to "n",
            "1n - 0" to "n",
            "1n + 1" to "n+1",
            "1n - 1" to "n-1",
            "-1n" to "-n",
            "-1n - 0" to "-n",
            "-1n + 1" to "-n+1",
            "-1n - 1" to "-n-1",
            "+n+1" to "n+1",
            "-n-1" to "-n-1",
            "n + 0" to "n",
            "n - 0" to "n",
            "2n + 2" to "2n+2",
            "-2n - 2" to "-2n-2"
        )
    )

    // The other 4 subtests are about property values.
    @Test
    fun `escape at the end of the input`() = runCases(1) {
        case("Escaped EOF turns into a U+FFFD in a hash token, makes it 'ID' type.") {
            assertInvalid("#123")
            assertValid("#foo\\")
        }
    }

    @Test
    fun `first characters of identifiers`() = runCases(8) {
        val page = wptPage("css/css-syntax/ident-three-code-points.html")
        for (id in listOf("1", "-2")) case("#$id") { assertInvalid("#$id", page) }
        for (id in listOf("--3", "---4", "a", "-b", "--c", "---d")) case("#$id") { page.assertSelects("#$id", id) }
    }

    // The 10 subtests for digits use a property value.
    @Test
    fun `characters that are not printable`() = runCases(28) {
        for (code in (0x1..0x8) + 0xB + (0xE..0x1F) + 0x7F) {
            case("foo and U+${code.toString(16)}") { assertInvalid("foo${Char(code)}") }
        }
    }

    // Surrogates are written with Char, as some platforms change them in string literals.
    @Test
    fun `input preprocessing`() = runCases(12) {
        val high = Char(0xD800)
        val emoji = "\uD83D\uDE00"
        for ((input, name) in listOf(
            "foo\u0000" to "foo\uFFFD",
            "f\u0000oo" to "f\uFFFDoo",
            "\u0000foo" to "\uFFFDfoo",
            "\u0000" to "\uFFFD",
            "\u0000\u0000\u0000" to "\uFFFD\uFFFD\uFFFD",
            "foo$high" to "foo\uFFFD",
            "f${high}oo" to "f\uFFFDoo",
            "${high}foo" to "\uFFFDfoo",
            "$high" to "\uFFFD",
            "$high$high$high" to "\uFFFD\uFFFD\uFFFD",
            "\u0000$high" to "\uFFFD\uFFFD",
            "$emoji\u0000${Char(0xDC00)}" to "$emoji\uFFFD\uFFFD"
        )) {
            case("element $name") {
                val page = parsePage("<!DOCTYPE html>")
                val element = TreeNode.createElement(name)
                page.body.appendChild(element)
                assertSame(element, page.querySelector(input))
            }
        }
    }

    @Test
    fun `unclosed constructs`() = runCases(4) {
        for (selector in listOf("[foo]", "[foo", ":nth-child(1)", ":nth-child(1")) {
            case(selector) { assertValid(selector) }
        }
    }

    @Test
    fun `white space`() = runCases(31) {
        val page = wptPage("css/css-syntax/whitespace.html")
        val withSpace = page.querySelector(".a b")
        for (code in listOf(0x9, 0xA, 0xC, 0xD, 0x20)) {
            case("U+${code.toString(16)} is CSS whitespace") {
                assertSame(withSpace, page.querySelector(".a${Char(code)}b"))
            }
        }
        for (code in listOf(
            0xB, 0x85, 0xA0, 0x1680, 0x2000, 0x2001, 0x2002, 0x2003, 0x2004, 0x2005, 0x2006, 0x2007, 0x2008, 0x2009,
            0x200A, 0x2928, 0x2029, 0x202F, 0x205F, 0x3000, 0x180E, 0x200B, 0x200C, 0x200D, 0x2060, 0xFEFF
        )) {
            case("U+${code.toString(16)} is not CSS whitespace") {
                page.byId("foo").setAttribute("class", ".a${Char(code)}b")
                val withCharacter = try {
                    page.querySelector(".a${Char(code)}b")
                } catch (_: SelectorSyntaxException) {
                    null
                }
                assertNotSame(withSpace, withCharacter)
            }
        }
    }

    @Test
    fun `no unicode ranges`() = runCases(1) {
        case("unicode-range-selector") {
            val page = wptPage("css/css-syntax/unicode-range-selector.html")
            assertSame(page.elementsNamed("a").single(), page.querySelector("u+a"))
        }
    }
}
