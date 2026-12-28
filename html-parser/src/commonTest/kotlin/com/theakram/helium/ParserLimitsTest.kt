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

import com.theakram.helium.ParserLimitExceededException.Limit
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class ParserLimitsTest {

    private fun assertExceeds(limit: Limit, block: () -> Unit) =
        assertEquals(limit, assertFailsWith<ParserLimitExceededException> { block() }.limit)

    /** Asserts that [maxDepth] is the least limit that [html] parses with, and that it then gives the same tree. */
    private fun assertMaxDepth(maxDepth: Int, html: String) {
        val limited = HTMLParser(ParserLimits(maxDepth = maxDepth))
        val unlimited = HTMLParser()
        assertEquals(unlimited.parse(html).outerHtml(), limited.parse(html).outerHtml())
        assertEquals(unlimited.errors, limited.errors)
        assertExceeds(Limit.DEPTH) { HTMLParser(ParserLimits(maxDepth = maxDepth - 1)).parse(html) }
    }

    private fun assertMaxFragmentDepth(maxDepth: Int, html: String, target: TreeNode) {
        val expected = HTMLParser().parseFragment(html, target).innerHtml()
        assertEquals(expected, HTMLParser(ParserLimits(maxDepth = maxDepth)).parseFragment(html, target).innerHtml())
        assertExceeds(Limit.DEPTH) {
            HTMLParser(ParserLimits(maxDepth = maxDepth - 1)).parseFragment(html, target)
        }
    }

    @Test
    fun `there are no limits by default`() {
        val html = "<div>".repeat(20_000)
        val expected = HTMLParser().parse(html).outerHtml()
        assertEquals(expected, HTMLParser(ParserLimits()).parse(html).outerHtml())
        assertTrue(expected.length > html.length)
    }

    @Test
    fun `limits combine with either scripting mode`() {
        val html = "<noscript><p>"
        for (scriptingEnabled in listOf(true, false)) {
            assertEquals(
                HTMLParser(scriptingEnabled).parse(html).outerHtml(),
                HTMLParser(ParserLimits(maxDepth = 10), scriptingEnabled).parse(html).outerHtml()
            )
        }
    }

    @Test
    fun `limits below 1 are rejected`() {
        for (value in listOf(0, -1, Int.MIN_VALUE)) {
            assertFailsWith<IllegalArgumentException> { ParserLimits(maxInputLength = value) }
            assertFailsWith<IllegalArgumentException> { ParserLimits(maxDepth = value) }
        }
    }

    @Test
    fun `an input of the maximum length parses and a longer one does not`() {
        val parser = HTMLParser(ParserLimits(maxInputLength = 5))
        val div = TreeNode.createElement("div")
        assertEquals("<html><head></head><body>12345</body></html>", parser.parse("12345").outerHtml())
        assertEquals("12345", parser.parseFragment("12345", div).innerHtml())
        assertExceeds(Limit.INPUT_LENGTH) { parser.parse("123456") }
        assertExceeds(Limit.INPUT_LENGTH) { parser.parseFragment("123456", div) }
    }

    @Test
    fun `the input length is in UTF-16 code units before newlines are normalized`() {
        val parser = HTMLParser(ParserLimits(maxInputLength = 3))
        for (html in listOf("\r\na", "\uD83D\uDE00a")) {
            parser.parse(html)
            assertExceeds(Limit.INPUT_LENGTH) { parser.parse(html + "b") }
        }
    }

    @Test
    fun `the html element has depth 1`() {
        // The parser adds the html and body elements itself here
        assertMaxDepth(2, "")
        assertMaxDepth(3, "<p>")
        assertMaxDepth(12, "<div>".repeat(10))
    }

    @Test
    fun `siblings text and comments do not add depth`() {
        assertMaxDepth(3, "<p>a<p><!--b-->".repeat(100))
    }

    @Test
    fun `elements without content and elements the parser adds count`() {
        assertMaxDepth(4, "<div><br></div>")
        // table > tbody > tr > td
        assertMaxDepth(6, "<table><td></table>")
    }

    @Test
    fun `foreign elements count`() {
        assertMaxDepth(5, "<svg><g><path/></g></svg>")
        assertMaxDepth(6, "<math><mi><b><i>")
    }

    @Test
    fun `template contents are one deeper than the template`() {
        assertMaxDepth(5, "<body><template><p><b></b></p></template>")
        assertMaxDepth(12, "<body>" + "<template>".repeat(10))
    }

    @Test
    fun `an element moved out of a table counts where it is inserted`() {
        // The tr element has depth 5, and the b element goes before the table, in the body, with depth 3
        assertMaxDepth(5, "<table><tr><b><i><u>")
        assertMaxDepth(6, "<table><tr><b><i><u><s>")
    }

    @Test
    fun `elements in a form that is no longer open count`() {
        // The end tag takes the form element off the stack of open elements, but the div elements stay in it
        assertMaxDepth(6, "<form><div></form><div><div>")
    }

    @Test
    fun `reconstructed formatting elements count`() {
        assertMaxDepth(6, "<p><b><i></p><p><u>")
    }

    @Test
    fun `elements that are only too deep after parsing are found`() {
        // The selectedcontent element's copy of the b and i elements is one deeper than the option has them
        val html = "<select><button><div><selectedcontent></selectedcontent></div></button>" +
                "<option><b><i>x</i></b></option>"
        assertMaxDepth(8, html)
        assertMaxFragmentDepth(6, html, TreeNode.createElement("div"))
        // In a template, the copies are only reached through its contents
        assertMaxDepth(9, "<body><template>$html</template>")
    }

    @Test
    fun `parsing stops at the first element that is too deep`() {
        for (tag in listOf("<div>", "<svg>", "<template>")) {
            val parser = HTMLParser(ParserLimits(maxDepth = 10))
            assertExceeds(Limit.DEPTH) { parser.parse("<!doctype html><body>" + tag.repeat(9) + "</x>".repeat(5)) }
            assertEquals(emptyList(), parser.errors, tag)
        }
    }

    @Test
    fun `an element whose ancestors are removed as it is inserted is not too deep`() {
        // Inserting the option replaces what is in the outer selectedcontent element, which includes the option itself
        assertMaxDepth(6, "<select><selectedcontent><selectedcontent><button><option>")
    }

    @Test
    fun `a high depth limit takes linear time in deep trees`() {
        val parser = HTMLParser(ParserLimits(maxDepth = 200_000))
        parser.parse("<!doctype html>" + "<div>".repeat(100_000) + "<br>".repeat(100_000))
        // The div elements that are still open at the end of the file
        assertEquals(1, parser.errors.size)
    }

    @Test
    fun `the depth in a fragment starts at 1 for its elements`() {
        val div = HTMLParser().parse("<div>".repeat(10)).let { document ->
            val body = document.findChildElement("html")!!.findChildElement("body")!!
            generateSequence(body) { it.findChildElement("div") }.last()
        }
        assertMaxFragmentDepth(3, "<p><b><i>", div)
        assertMaxFragmentDepth(3, "<g><g><g>", TreeNode.createElement("svg", Namespaces.SVG))
        assertMaxFragmentDepth(2, "<tr><td>", TreeNode.createElement("tbody"))
        val template = TreeNode.createElement("template")
        assertMaxFragmentDepth(2, "<p><b>", template)
    }

    @Test
    fun `a parser can be used again after a limit is exceeded`() {
        val parser = HTMLParser(ParserLimits(maxInputLength = 200, maxDepth = 8))
        val html = "<!doctype html><title>a</title><p>b<b>c</p><table><td>d</table>"
        val expected = HTMLParser().parse(html)
        val div = TreeNode.createElement("div")
        val deep = "<div>".repeat(10)
        val inputs = listOf(
            deep, "<b><i>$deep", "<table>x<tr>$deep", "<template><tr>$deep", "<form><select><option>$deep",
            "<svg><title>$deep", "<pre><textarea>\n</textarea>$deep", "x".repeat(201)
        )
        for (input in inputs) {
            assertFailsWith<ParserLimitExceededException>(input) { parser.parse(input) }
            assertEquals(emptyList(), parser.document.children, input)
            assertFailsWith<ParserLimitExceededException>(input) { parser.parseFragment("<p>$input", div) }
            assertEquals(emptyList(), div.children, input)

            assertEquals(expected.outerHtml(), parser.parse(html).outerHtml(), input)
            assertEquals("<p>e</p>", parser.parseFragment("<p>e", div).innerHtml(), input)
            assertEquals(emptyList(), parser.errors, input)
        }
    }

    @Test
    fun `the errors up to the exceeded limit are kept`() {
        val parser = HTMLParser(ParserLimits(maxInputLength = 100, maxDepth = 4))
        assertExceeds(Limit.DEPTH) { parser.parse("<!doctype html></p><div><div><div></p>") }
        assertEquals(1, parser.errors.size)
        assertExceeds(Limit.INPUT_LENGTH) { parser.parse("</p>".repeat(100)) }
        assertEquals(emptyList(), parser.errors)
        parser.parse("</p>")
        assertExceeds(Limit.INPUT_LENGTH) { parser.parseFragment("</p>".repeat(100), TreeNode.createElement("div")) }
        assertEquals(emptyList(), parser.errors)
    }

    @Test
    fun `a depth limit stops inputs whose tree would be far too deep`() {
        val parser = HTMLParser(ParserLimits(maxDepth = 256))
        // Without the limit, each paragraph would repeat all the b elements before it
        val html = (0 until 100_000).joinToString("") { "<p><b a$it>" }
        assertExceeds(Limit.DEPTH) { parser.parse(html) }
        assertExceeds(Limit.DEPTH) { parser.parse("<div>".repeat(1_000_000)) }
    }
}
