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

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The text of the web-platform-tests file at [path], which starts at the root of their repository. */
internal fun readWptFile(path: String): String =
    SystemFileSystem.source(Path(TEST_RESOURCES_DIR, "wpt/$path")).buffered().use { it.readString() }

internal fun wptPage(path: String): TreeNode = parsePage(readWptFile(path))

internal fun wptXmlPage(path: String): TreeNode = WptXmlReader(readWptFile(path)).read()

internal val TreeNode.body: TreeNode
    get() = documentElement.childElements.first { it.localName == "body" }

internal fun assertValid(selector: String) {
    parsePage("<!DOCTYPE html>").querySelector(selector)
}

internal fun assertInvalid(selector: String, root: TreeNode = parsePage("<!DOCTYPE html>")) {
    assertFailsWith<SelectorSyntaxException> { root.querySelector(selector) }
}

/** Like [assertSelects] for the tests that sort the IDs before they compare them. */
internal fun TreeNode.assertSelectsSorted(selector: String, ids: String) {
    assertEquals(ids, querySelectorAll(selector).ids().sorted().joinToString(" "), selector)
}

/** Checks that [selector] matches the elements with these [ids], which are separated by spaces. */
internal fun TreeNode.assertMatches(selector: String, ids: String) {
    for (id in ids.split(' ')) assertTrue(byId(id).matches(selector), "$selector should match #$id")
}

internal fun TreeNode.assertNotMatches(selector: String, ids: String) {
    for (id in ids.split(' ')) assertFalse(byId(id).matches(selector), "$selector should not match #$id")
}

internal fun TreeNode.elementsNamed(localName: String): List<TreeNode> =
    descendants().filter { it.type == NodeType.ELEMENT && it.localName == localName }.toList()

/** Does what classList.add() does. */
internal fun TreeNode.addClass(name: String) {
    setAttribute("class", (classNames() + name).distinct().joinToString(" "))
}

/** Does what classList.remove() does. */
internal fun TreeNode.removeClass(name: String) {
    setAttribute("class", (classNames() - name).joinToString(" "))
}

private fun TreeNode.classNames() = getAttribute("class").orEmpty().split(' ').filter { it.isNotEmpty() }

/** Reads the small XML files of web-platform-tests, which have no DTD and use few entities. */
internal class WptXmlReader(private val text: String) {
    private var position = 0
    private val document = TreeNode.createDocument(QuirksMode.NO_QUIRKS)

    fun read(): TreeNode {
        var parent = document
        val namespaces = ArrayDeque(listOf(mapOf("xml" to Namespaces.XML)))
        while (position < text.length) {
            when {
                skip("<!--") -> parent.appendChild(TreeNode.createComment(readUntil("-->")))
                skip("<![CDATA[") -> parent.appendChild(TreeNode.createText(readUntil("]]>")))
                skip("<!DOCTYPE") -> readUntil(">")
                skip("<?") -> {
                    val instruction = readUntil("?>")
                    val target = instruction.substringBefore(' ')
                    val data = instruction.substringAfter(' ', "")
                    if (target != "xml") parent.appendChild(TreeNode.createProcessingInstruction(target, data))
                }
                skip("</") -> {
                    val name = readUntil(">").trim()
                    check(name == parent.name) { "</$name> closes <${parent.name}>" }
                    parent = parent.parent!!
                    namespaces.removeLast()
                }
                skip("<") -> {
                    val name = readName()
                    val attributes = readAttributes()
                    val scope = namespaces.last() + attributes
                        .filter { (key, _) -> key == "xmlns" || key.startsWith("xmlns:") }
                        .map { (key, value) -> key.substringAfter("xmlns:", "") to value }
                    val element = createElement(name, attributes, scope)
                    parent.appendChild(element)
                    if (!skip("/>")) {
                        check(skip(">")) { "<$name> isn't closed at $position" }
                        parent = element
                        namespaces.addLast(scope)
                    }
                }
                else -> {
                    val data = text.substring(position).substringBefore('<')
                    position += data.length
                    if (parent !== document) parent.appendChild(TreeNode.createText(decode(data)))
                }
            }
        }
        check(parent === document) { "<${parent.name}> isn't closed" }
        return document
    }

    private fun createElement(
        name: String,
        attributes: List<Pair<String, String>>,
        namespaces: Map<String, String>
    ): TreeNode {
        val prefix = name.substringBefore(':', "")
        val element = TreeNode.createElement(
            name.substringAfter(':'),
            namespaces[prefix]?.ifEmpty { null },
            prefix.ifEmpty { null }
        )
        for ((key, value) in attributes) {
            val namespace = when {
                key == "xmlns" || key.startsWith("xmlns:") -> Namespaces.XMLNS
                ':' in key -> namespaces.getValue(key.substringBefore(':'))
                else -> null
            }
            element.setAttributeNS(namespace, key, value)
        }
        return element
    }

    private fun readAttributes(): List<Pair<String, String>> {
        val attributes = mutableListOf<Pair<String, String>>()
        while (true) {
            skipWhitespace()
            if (text[position] == '>' || text[position] == '/') return attributes
            val name = readName()
            skipWhitespace()
            check(skip("=")) { "$name has no value at $position" }
            skipWhitespace()
            val quote = text[position++].toString()
            attributes += name to decode(readUntil(quote))
        }
    }

    private fun readName(): String {
        val name = text.substring(position).takeWhile { it !in " \t\r\n=/>" }
        position += name.length
        return name
    }

    private fun skipWhitespace() {
        while (text[position] in " \t\r\n") position++
    }

    private fun skip(expected: String): Boolean {
        if (!text.startsWith(expected, position)) return false
        position += expected.length
        return true
    }

    private fun readUntil(end: String): String {
        val index = text.indexOf(end, position)
        check(index != -1) { "No $end after $position" }
        return text.substring(position, index).also { position = index + end.length }
    }

    private fun decode(data: String): String = data
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
}
