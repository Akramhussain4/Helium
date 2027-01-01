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
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.fail

/**
 * web-platform-tests dom/nodes/ParentNode-querySelector-escapes.html
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomEscapesTest {

    private val matched = listOf(
        "nonescaped" to "#nonescaped",
        "0nextIsWhiteSpace" to "#\\30 nextIsWhiteSpace",
        "0nextIsNotHexLetters" to "#\\30nextIsNotHexLetters",
        "0connectHexMoreThan6Hex" to "#\\000030connectHexMoreThan6Hex",
        "0spaceMoreThan6Hex" to "#\\000030 spaceMoreThan6Hex",
        "zero\uFFFD" to "#zero\\0",
        "zero\uFFFD" to "#zero\\000000",
        "\uFFFDsurrogateFirst" to "#\\d83d surrogateFirst",
        "surrogateSecond\uFFFD" to "#surrogateSecond\\dd11",
        "surrogatePair\uFFFD\uFFFD" to "#surrogatePair\\d83d\\dd11",
        "outOfRange\uFFFD" to "#outOfRange\\110000",
        "outOfRange\uFFFD" to "#outOfRange\\110030",
        "outOfRange\uFFFD" to "#outOfRange\\555555",
        "outOfRange\uFFFD" to "#outOfRange\\ffffff",
        ".comma" to "#\\.comma",
        "-minus" to "#\\-minus",
        "g" to "#\\g",
        "aBMPRegular" to "#\\61 BMPRegular",
        "\uD83D\uDD11nonBMP" to "#\\1f511 nonBMP",
        "00continueEscapes" to "#\\30\\30 continueEscapes",
        "00continueEscapes" to "#\\30 \\30 continueEscapes",
        "continueEscapes00" to "#continueEscapes\\30 \\30 ",
        "continueEscapes00" to "#continueEscapes\\30 \\30",
        "continueEscapes00" to "#continueEscapes\\30\\30 ",
        "continueEscapes00" to "#continueEscapes\\30\\30",
        "hello" to "#hel\\6Co",
        "&B" to "#\\26 B",
        "hello" to "#hel\\6C o",
        "spaces" to "#spac\\65\r\ns",
        "spaces" to "#sp\\61\tc\\65\u000Cs",
        "test\uD799" to "#test\\D799",
        "\uE000" to "#\\E000",
        "test" to "#te\\s\\t",
        "spaces in\tident" to "#spaces\\ in\\\tident",
        ".,:!" to "#\\.\\,\\:\\!",
        "null\uFFFD" to "#null\\0",
        "null\uFFFD" to "#null\\0000",
        "large\uFFFD" to "#large\\110000",
        "large\uFFFD" to "#large\\23456a",
        "surrogate\uFFFD" to "#surrogate\\D800",
        "surrogate\uFFFD" to "#surrogate\\0DBAC",
        "\uFFFDsurrogate" to "#\\00DFFFsurrogate",
        "\uDBFF\uDFFF" to "#\\10fFfF",
        "\uDBFF\uDFFF0" to "#\\10fFfF0",
        "\uDBC0\uDC0000" to "#\\10000000",
        "eof\uFFFD" to "#eof\\",
        "simple-ident" to "#simple-ident",
        "testing123" to "#testing123",
        "_underscore" to "#_underscore",
        "-text" to "#-text",
        "-m" to "#-\\6d",
        "--abc" to "#--abc",
        "--" to "#--",
        "--11" to "#--11",
        "---" to "#---",
        "\u2003" to "#\u2003",
        "\u00A0" to "#\u00A0",
        "\u1234" to "#\u1234",
        "\uD808\uDF45" to "#\uD808\uDF45",
        "\uFFFD" to "#\u0000",
        "ab\uFFFDc" to "#ab\u0000c"
    )

    // Lone surrogates are made from chars at run time: a string literal doesn't keep them on every platform
    private val neverMatched = listOf(
        "zero\u0000" to "#zero\\0",
        "zero\u0000" to "#zero\\000000",
        Char(0xD83D).toString() + "surrogateFirst" to "#\\d83d surrogateFirst",
        "surrogateSecond" + Char(0xDD11) to "#surrogateSecond\\dd11",
        "surrogatePair\uD83D\uDD11" to "#surrogatePair\\d83d\\dd11",
        "outOfRange0" to "#outOfRange\\110030",
        "eof\\" to "#eof\\"
    )

    @Test
    fun `selectors with escapes match the ID`() = runCases(expectedCount = 61) {
        for ((id, selector) in matched) {
            case("$id should match with $selector") {
                val (container, child) = containerWithChild(id)
                val found = try {
                    container.querySelector(selector)
                } catch (e: SelectorSyntaxException) {
                    fail("$selector is invalid: ${e.message}")
                }
                assertSame(child, found)
            }
        }
    }

    @Test
    fun `selectors with escapes do not match the ID`() = runCases(expectedCount = 7) {
        for ((id, selector) in neverMatched) {
            case("$id should never match with $selector") {
                val (container, _) = containerWithChild(id)
                assertNull(container.querySelector(selector))
            }
        }
    }

    private fun containerWithChild(id: String): Pair<TreeNode, TreeNode> {
        val container = TreeNode.createElement("div")
        val child = TreeNode.createElement("span")
        child.setAttribute("id", id)
        container.appendChild(child)
        return container to child
    }
}
