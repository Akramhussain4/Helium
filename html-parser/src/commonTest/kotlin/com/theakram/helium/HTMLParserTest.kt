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

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

internal class HTMLParserTest {

    @Test
    fun `parsing again leaves the previous document intact`() {
        val parser = HTMLParser()

        val first = parser.parse("<!DOCTYPE html><p>first</p>")
        val firstTree = first.toTreeString()
        val firstQuirksMode = first.quirksMode

        val second = parser.parse("<p>second</p>")

        assertNotSame(first, second)
        assertEquals(firstTree, first.toTreeString())
        assertEquals(firstQuirksMode, first.quirksMode)
        assertEquals(QuirksMode.NO_QUIRKS, first.quirksMode)
        assertEquals(QuirksMode.QUIRKS, second.quirksMode)
    }

    @Test
    fun `document property returns the latest parse result`() {
        val parser = HTMLParser()

        parser.parse("<p>first</p>")
        val second = parser.parse("<p>second</p>")

        assertEquals(second, parser.document)
    }

    @Test
    fun `newline at the start of pre listing and textarea is dropped`() {
        val body = HTMLParser()
            .parse("<pre>\nA</pre><listing>\nB</listing><textarea>\nC</textarea><pre>\n\nD</pre>")
            .findChildElement("html")!!
            .findChildElement("body")!!

        assertEquals(listOf("A", "B", "C", "\nD"), body.children.map { it.children.single().data })
    }

    @Test
    fun `svg and mathml content is parsed in its own namespace`() {
        val body = HTMLParser()
            .parse("<svg><lineargradient/><foreignObject><b>x</b></foreignObject></svg><math><mi><b>y</b></mi></math>")
            .findChildElement("html")!!
            .findChildElement("body")!!
        val (svg, math) = body.children

        assertEquals(Namespaces.SVG, svg.namespace)
        assertEquals(listOf("linearGradient", "foreignObject"), svg.children.map { it.localName })
        assertEquals(Namespaces.HTML, svg.children[1].children.single().namespace)
        assertEquals(Namespaces.MATHML, math.children.single().namespace)
        assertEquals(Namespaces.HTML, math.children.single().children.single().namespace)
    }

    @Test
    fun `html start tag breaks out of svg`() {
        val body = HTMLParser()
            .parse("<svg><circle><p>text")
            .findChildElement("html")!!
            .findChildElement("body")!!

        assertEquals(listOf("svg", "p"), body.children.map { it.localName })
        assertEquals(Namespaces.HTML, body.children[1].namespace)
    }

    @Test
    fun `cdata is text in svg and a bogus comment in html`() {
        val body = HTMLParser()
            .parse("<svg><![CDATA[a<b]]></svg><![CDATA[c]]>")
            .findChildElement("html")!!
            .findChildElement("body")!!
        val (svg, comment) = body.children

        assertEquals("a<b", svg.children.single().data)
        assertEquals(NodeType.COMMENT, comment.type)
        assertEquals("[CDATA[c]]", comment.data)
    }

    @Test
    fun `noscript content is text with scripting enabled and markup with scripting disabled`() {
        val html = "<noscript><b>off</b></noscript>"

        val enabled = HTMLParser().parse(html).findChildElement("html")!!.findChildElement("head")!!
        val disabled = HTMLParser(scriptingEnabled = false).parse(html)
            .findChildElement("html")!!.findChildElement("head")!!

        assertEquals("<b>off</b>", enabled.findChildElement("noscript")!!.children.single().data)
        assertEquals("noscript", disabled.children.single().localName)
        assertEquals(emptyList(), disabled.findChildElement("noscript")!!.children)
    }

    @Test
    fun `parseFragment parses markup as the contents of the target into a document fragment`() {
        val parser = HTMLParser()
        val target = TreeNode.createElement(localName = "tr")

        val fragment = parser.parseFragment("<td>a<td>b&notit;", target)

        assertEquals(NodeType.DOCUMENT_FRAGMENT, fragment.type)
        assertEquals(listOf("td", "td"), fragment.children.map { it.localName })
        assertEquals(emptyList(), target.children)
        assertEquals(listOf("missing-semicolon-after-character-reference"), parser.errors.map { it.code })
    }

    @Test
    fun `quirks mode public identifiers match case-insensitively`() {
        val document = HTMLParser().parse("<!DOCTYPE html PUBLIC \"html\"><p>")

        assertEquals(QuirksMode.QUIRKS, document.quirksMode)
    }

    @Test
    fun `comment in a template goes into its content`() {
        val template = HTMLParser().parse("<body><template><!--comment--></template>")
            .findChildElement("html")!!
            .findChildElement("body")!!
            .findChildElement("template")!!

        assertEquals(emptyList(), template.children)
        assertEquals("comment", template.templateContent!!.children.single().data)
    }

    @Test
    fun `input closes an open select and is inserted after it`() {
        val body = HTMLParser().parse("<select><input>X")
            .findChildElement("html")!!
            .findChildElement("body")!!

        assertEquals(listOf("select", "input", null), body.children.map { it.localName })
    }

    // U+0131 (dotless i) and U+017F (long s) uppercase to ASCII I and S, so Unicode case folding
    // would make them match ASCII keywords; the spec only ever folds ASCII letters

    @Test
    fun `tag names with non-ASCII letters do not match ASCII tag names`() {
        val head = HTMLParser().parse("<head><t\u0131tle>a<b>")
            .findChildElement("html")!!
            .findChildElement("head")!!

        assertEquals(emptyList(), head.children)
    }

    @Test
    fun `doctype keywords and identifiers compare ASCII case-insensitively`() {
        val publicKeyword = HTMLParser().parse("<!DOCTYPE html PUBL\u0131C \"-//W3O//DTD W3 HTML Strict 3.0//EN//\">")
        val identifier = HTMLParser().parse("<!DOCTYPE html PUBLIC \"-//W3C//DTD HTML 4.01 Trans\u0131t\u0131onal//\">")

        // PUBLıC isn't the PUBLIC keyword, so there is no public identifier, which the doctype stores as ""
        assertEquals("", publicKeyword.children.first().publicId)
        assertEquals(QuirksMode.NO_QUIRKS, identifier.quirksMode)
    }

    @Test
    fun `input type compares ASCII case-insensitively with hidden`() {
        val html = HTMLParser().parse("<p><input type=h\u0131dden><frameset>").findChildElement("html")!!

        assertEquals(listOf("head", "body"), html.children.map { it.localName })
    }

    @Test
    fun `attribute names are only ASCII lowercased`() {
        val element = HTMLParser().parse("<a \u0130D=1>")
            .findChildElement("html")!!
            .findChildElement("body")!!
            .findChildElement("a")!!

        assertEquals("\u0130d", element.attributes.single().localName)
    }

    @Test
    fun `processing instructions are parsed except the xml targets`() {
        val document = HTMLParser().parse("<?php echo 1 ?><?xml version=\"1.0\"?><p>")
        val (processingInstruction, comment) = document.children

        assertEquals(NodeType.PROCESSING_INSTRUCTION, processingInstruction.type)
        assertEquals("php", processingInstruction.name)
        assertEquals("echo 1 ", processingInstruction.data)
        assertEquals(NodeType.COMMENT, comment.type)
        assertEquals("?xml version=\"1.0\"?", comment.data)
    }

    @Test
    fun `adoption agency acts as any other end tag when no formatting element follows the last marker`() {
        // The marquee's marker stays in the list after </table>, hiding the first nobr from the second
        val body = HTMLParser().parse("<nobr><table><marquee></table><nobr>")
            .findChildElement("html")!!
            .findChildElement("body")!!

        assertEquals(listOf("nobr", "nobr"), body.children.map { it.localName })
    }

    @Test
    fun `parse ignores a leading byte order mark`() {
        val inputs = listOf(
            "", "text", "\r\ntext", "<!DOCTYPE html><title>x</title><p>y", "<!-- c --><p>x", "<html lang=en><p>x",
            "<p></b>&amp \u0001", "<?pi x>"
        )
        for (html in inputs) {
            val expected = HTMLParser()
            val actual = HTMLParser()

            expected.parse(html)
            actual.parse("\uFEFF$html")

            assertEquals(expected.document.toTreeString(), actual.document.toTreeString(), html)
            assertEquals(expected.document.quirksMode, actual.document.quirksMode, html)
            assertEquals(expected.errors, actual.errors, html)
        }
    }

    @Test
    fun `a doctype after a byte order mark is kept`() {
        val document = HTMLParser().parse("\uFEFF<!DOCTYPE html><p>x")

        assertEquals("<!DOCTYPE html><html><head></head><body><p>x</p></body></html>", document.outerHtml())
        assertEquals(QuirksMode.NO_QUIRKS, document.quirksMode)
    }

    @Test
    fun `only the first byte order mark is removed`() {
        assertEquals(
            "<html><head></head><body>\uFEFFx\uFEFF</body></html>",
            HTMLParser().parse("\uFEFF\uFEFFx\uFEFF").outerHtml()
        )
        assertEquals("<html><head></head><body>x\uFEFF</body></html>", HTMLParser().parse("x\uFEFF").outerHtml())
    }

    @Test
    fun `parseFragment keeps a byte order mark`() {
        assertEquals("\uFEFFx", HTMLParser().parseFragment("\uFEFFx", TreeNode.createElement("p")).innerHtml())
    }
}
