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

package com.theakram.helium.tree

import com.theakram.helium.HTMLParser
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class NameValidationTest {

    private fun assertRejects(names: List<String>, create: (String) -> Unit) {
        for (name in names) assertFailsWith<IllegalArgumentException>("\"$name\"") { create(name) }
    }

    @Test
    fun `createElement rejects names that are not valid element local names`() {
        assertRejects(
            listOf(
                "img onerror=alert(1) ", "", " ", "a b", "a\tb", "a\nb", "a\u000Cb", "a\rb", "a/b", "a>", "a\u0000",
                "1a", "-a", ".a", "<a", "=", "_a<", "_a\"", ":a=", "\u00E9 ", "\u00E9<", "\u007Fa", "_\u007F"
            )
        ) { TreeNode.createElement(it) }
    }

    @Test
    fun `createElement accepts every valid element local name`() {
        val names = listOf(
            "a", "Z", "h1", "my-element", "a:b", "a<b", "a\"b", "a=b", "a\u007F", "_", ":", "_a-1.b:c_", "\u0080",
            "\u00E9", "\uD83D\uDE00", "_\uD83D\uDE00", "\uD83D\uDE00-1", "a$LONE_SURROGATE", LONE_SURROGATE
        )
        for (name in names) assertEquals(name, TreeNode.createElement(name).localName)
    }

    @Test
    fun `createElement rejects prefixes that are not valid namespace prefixes`() {
        assertRejects(listOf("", "a b", "a/", "a>", "a\u0000")) { TreeNode.createElement("a", "urn:x", it) }
        assertEquals("p=:a", TreeNode.createElement("a", "urn:x", "p=").name)
    }

    @Test
    fun `createElement rejects attributes with names that are not valid`() {
        assertRejects(INVALID_ATTRIBUTE_NAMES) {
            TreeNode.createElement("p", attributes = listOf(Attribute(localName = it, value = "")))
        }
        assertRejects(listOf("", "a b", "a/", "a>")) {
            val valid = Attribute(localName = "a", value = "")
            TreeNode.createElement("p", attributes = listOf(valid, Attribute("urn:x", it, "a", "")))
        }
    }

    @Test
    fun `setAttributeNS with a prefix and local name rejects names that are not valid`() {
        val p = TreeNode.createElement("p")
        assertRejects(INVALID_ATTRIBUTE_NAMES) { p.setAttributeNS(null, null, it, "") }
        assertRejects(listOf("", "a b", "a/", "a>")) { p.setAttributeNS("urn:x", it, "a", "") }
        assertEquals(emptyList(), p.attributes)
    }

    @Test
    fun `createDocumentType rejects names that are not valid doctype names`() {
        assertRejects(listOf("html><img>", "a b", "a\n", "a\u0000")) { TreeNode.createDocumentType(it) }
        assertEquals("", TreeNode.createDocumentType("").localName)
        assertEquals("a/<", TreeNode.createDocumentType("a/<").localName)
    }

    @Test
    fun `createProcessingInstruction rejects targets that are not XML names and data that ends it`() {
        assertRejects(listOf("", "a b", "a>", "1a", "-a", "a?", "\u00D7", "a$LONE_SURROGATE")) {
            TreeNode.createProcessingInstruction(it, "")
        }
        assertRejects(listOf("?>", "a?>b")) { TreeNode.createProcessingInstruction("a", it) }
        for (target in listOf("a", "_a-1.b", ":a", "xml", "\u00E9\u00B7", "\uD83D\uDE00")) {
            assertEquals(target, TreeNode.createProcessingInstruction(target, "? >").localName)
        }
    }

    @Test
    fun `the parser and cloning keep names that the create functions reject`() {
        val html = "<p =a=\"1\" b=\"2\"></p><a<b \"=\"3\"></a<b>"
        val fragment = HTMLParser().parseFragment(html, TreeNode.createElement("div"))
        assertEquals(html, fragment.innerHtml())
        assertEquals(html, fragment.cloneNode(subtree = true).innerHtml())

        val instruction = TreeNode.createProcessingInstruction("a", "").also { it.data = "?>" }
        assertEquals("?>", instruction.cloneNode(subtree = false).data)
    }

    @Test
    fun `an attribute the parser made with a name that is not valid can be read and removed`() {
        val p = HTMLParser().parseFragment("<p =a=1>", TreeNode.createElement("div")).firstChild!!
        assertEquals("1", p.getAttribute("=a"))
        p.removeAttribute("=a")
        assertEquals("<p></p>", p.outerHtml())
    }

    @Test
    fun `an element with an attribute name that is not valid is copied into selectedcontent`() {
        val html = "<select><button><selectedcontent></selectedcontent></button><option><b =b=1>x</b></option></select>"
        val fragment = HTMLParser().parse("<!DOCTYPE html><body>$html")
        val copy = fragment.descendants().first { it.localName == "selectedcontent" }
        assertEquals("<b =b=\"1\">x</b>", copy.innerHtml())
    }

    @Test
    fun `every element and doctype and processing instruction the parser makes has a valid name`() {
        // Creating a doctype or processing instruction checks it, so parsing must not throw either
        val random = Random(1)
        val pieces = listOf(
            "a", "Z", "1", "-", "_", ":", ".", "=", "?", ">", "<", "/", "!", "\"", "'", " ", "\t", "\n", "\u000C", "\r",
            "\u0000", "\u007F", "\u0080", "\u00D7", "\uD83D\uDE00", LONE_SURROGATE, "\uFFFF", "&gt;", "svg", "math",
            "<svg>", "<math>", "</", "]]>", "?>", "xml"
        )
        val starts = listOf("<a", "<", "<!DOCTYPE ", "<!DOCTYPE", "<?", "<?a", "<?a ", "<svg><", "<math><a")
        var instructions = 0
        repeat(20_000) {
            val html = starts.random(random) + (0..random.nextInt(8)).joinToString("") { pieces.random(random) } + ">"
            for (node in HTMLParser().parse(html).descendants()) {
                val name = node.localName.orEmpty()
                when (node.type) {
                    NodeType.ELEMENT -> assertTrue(isValidElementLocalName(name), html)
                    NodeType.DOCUMENT_TYPE -> assertTrue(isValidDoctypeName(name), html)
                    NodeType.PROCESSING_INSTRUCTION -> {
                        TreeNode.createProcessingInstruction(name, node.data!!)
                        instructions++
                    }
                    else -> {}
                }
            }
        }
        assertTrue(instructions > 1_000, "$instructions")
    }

    private companion object {
        // Built at run time, since incremental Kotlin/JS builds turn a lone surrogate in a string literal into "?"
        val LONE_SURROGATE = charArrayOf('\uD800').concatToString()

        val INVALID_ATTRIBUTE_NAMES =
            listOf("", "a b", "a\tb", "a\nb", "a\u000Cb", "a\rb", "a\u0000", "a/b", "a=b", "a>")
    }
}
