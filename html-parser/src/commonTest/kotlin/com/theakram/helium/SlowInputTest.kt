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
 * Each test for them checks the number of parse errors, since a token that finds another element than it should changes
 * it. The last ones are inputs with many templates that each patch other content.
 */
internal class SlowInputTest {

    private fun assertErrorCount(expected: Int, html: String, limits: ParserLimits = ParserLimits()) {
        val parser = HTMLParser(limits = limits)
        parser.parse("<!doctype html>$html")
        assertEquals(expected, parser.errors.size)
    }

    // A count includes one error if elements that must be closed are still open at the end of the file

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
    fun `foreign end tags in a template are ignored in linear time`() =
        assertErrorCount(COUNT + 1, "<template><svg>" + "<g>".repeat(COUNT) + "</x>".repeat(COUNT))

    @Test
    fun `tags that are ignored in SVG template contents are ignored in linear time`() =
        assertErrorCount(
            COUNT + 1,
            "<svg><?marker name='a'></svg><template for=a>" + "<g>".repeat(COUNT) + "<p>".repeat(COUNT)
        )

    @Test
    fun `tags that are ignored in MathML template contents are ignored in linear time`() =
        assertErrorCount(
            COUNT + 1,
            "<math><?marker name='a'></math><template for=a>" + "<annotation-xml>".repeat(COUNT) + "<p>".repeat(COUNT)
        )

    @Test
    fun `selectedcontent elements that each update all of them copy an option only once each`() =
        // 500 copies of 2,500 elements. Copying them again each time would make over 300 million elements.
        assertErrorCount(
            1,
            "<select><option>" + "<b></b>".repeat(2_500) + "</option><button>" +
                "<selectedcontent></selectedcontent>".repeat(500),
            ParserLimits(maxNodes = 1_260_000)
        )

    @Test
    fun `selectedcontent elements of a select multiple copy each option only once each`() =
        // 500 copies of 1,000 options. Copying them again for each selectedcontent element would make over 100 million.
        assertErrorCount(
            0,
            "<select multiple>" + "<option></option>".repeat(1_000) + "<?marker name='a'></select>" +
                "<template for='a'><selectedcontent></selectedcontent><?marker name='a'></template>".repeat(500),
            ParserLimits(maxNodes = 510_000)
        )

    @Test
    fun `selectedcontent elements and options added in turn to a select multiple take time in line with the copies`() =
        // About half a million copies. Looking at each copy again for each patch would be 330 million looks. The marker
        // comes first, so that finding it is quick.
        assertErrorCount(
            0,
            "<select multiple><?marker name='a'></select>" +
                "<template for='a'><?marker name='a'><selectedcontent></selectedcontent><option></option></template>"
                    .repeat(1_000)
        )

    @Test
    fun `options added to a select multiple one at a time are copied once`() =
        assertErrorCount(
            0,
            "<select multiple><selectedcontent></selectedcontent><?marker name='a'></select>" +
                "<template for='a'><option></option><?marker name='a'></template>".repeat(2_000),
            ParserLimits(maxNodes = 11_000)
        )

    @Test
    fun `start tags that look for a p element out of scope parse in linear time`() =
        assertErrorCount(1, "<p><object>" + "<div>".repeat(COUNT))

    @Test
    fun `text in many blocks in a formatting element parses in linear time`() =
        assertErrorCount(1, "<b>" + "<div>".repeat(COUNT) + "x".repeat(3 * COUNT))

    @Test
    fun `li start tags whose li is beyond another special element parse in linear time`() =
        assertErrorCount(1, "<li><ul>" + "<div>".repeat(COUNT) + "<li></li>".repeat(COUNT))

    @Test
    fun `dd start tags whose dd is beyond another special element parse in linear time`() =
        assertErrorCount(1, "<dd><dl>" + "<div>".repeat(COUNT) + "<dd></dd>".repeat(COUNT))

    @Test
    fun `end tags whose element is beyond a special element are ignored in linear time`() =
        assertErrorCount(COUNT + 1, "<x><div>" + "<span>".repeat(COUNT) + "</x>".repeat(COUNT))

    @Test
    fun `tables in many blocks reset the insertion mode in linear time`() =
        assertErrorCount(1, "<div>".repeat(COUNT) + "<table></table>".repeat(COUNT))

    @Test
    fun `body end tags in many open elements parse in linear time`() =
        // An rt element can be open at the end of the body, but each is an error here since it isn't in a ruby element,
        // and so is each end tag but the first, since it comes after the body
        assertErrorCount(2 * COUNT - 1, "<rt>".repeat(COUNT) + "</body>".repeat(COUNT))

    @Test
    fun `html start tags that each add an attribute parse in linear time`() {
        val html = (0 until COUNT).joinToString("") { "<html a$it>" }
        val root = HTMLParser().parse(html).findChildElement("html")!!
        assertEquals(List(COUNT) { "a$it" }, root.attributes.map { it.localName })
    }

    @Test
    fun `templates that each patch a marker far into the tree parse in linear time`() {
        val markers = (0 until PATCH_COUNT).joinToString("") { "<?marker name='$it'>" }
        val templates = (0 until PATCH_COUNT).reversed().joinToString("") { "<template for='$it'><br></template>" }
        assertPatched(PATCH_COUNT, "<body>$markers$templates")
    }

    @Test
    fun `templates that each patch a range far into the tree parse in linear time`() {
        val ranges = (0 until PATCH_COUNT).joinToString("") { "<?start name='$it'><hr><?end>" }
        val templates = (0 until PATCH_COUNT).reversed().joinToString("") { "<template for='$it'><br></template>" }
        assertPatched(PATCH_COUNT, "<body>$ranges$templates")
    }

    @Test
    fun `templates that patch a marker after many copies in selectedcontent parse in linear time`() {
        val select = "<select><option>" + "<b></b>".repeat(1_000) + "</option><button>" +
            "<selectedcontent></selectedcontent>".repeat(100) + "</button></select>"
        val template = "<template for=m><br><?marker name='m'></template>"
        assertPatched(COUNT, "<body>$select<?marker name='m'>" + template.repeat(COUNT))
    }

    @Test
    fun `templates whose marker can not be patched parse in linear time`() {
        val html = "<body><math><mi><?start name='m'>" + "<br>".repeat(COUNT) + "</mi></math>" +
            "<template for=m></template>".repeat(COUNT) + "<br>"
        assertPatched(1, html)
    }

    private fun assertPatched(expected: Int, html: String) {
        val body = HTMLParser().parse(html).findChildElement("html")!!.findChildElement("body")!!
        assertEquals(expected, body.children.count { it.localName == "br" })
    }

    private companion object {
        const val COUNT = 100_000

        // Fewer, since removing nodes from a long list of children moves the ones after them
        const val PATCH_COUNT = 20_000
    }
}
