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

import com.theakram.helium.tree.ContentMarkers
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.treebuilder.TreeBuilder
import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

internal class ParserMemoryTest {

    @Test
    fun `a parser with limits does not keep the trees it has parsed`() {
        val parser = HTMLParser(ParserLimits(maxDepth = 100))
        val deep = "<!doctype html>" + "<div>".repeat(80) + "<br>"
        val tree = WeakReference(parser.parse(deep))
        assertSame(tree.get(), parser.document)
        parser.parse("")
        assertCollected(tree)
    }

    @Test
    fun `a parsed tree does not keep markers that were removed from it`() {
        val document = HTMLParser().parse("<body><?marker name='a'><?marker name='b'>")
        val body = document.findChildElement("html")!!.findChildElement("body")!!
        val removed = WeakReference(body.children.first())
        body.removeChild(removed.get()!!)
        assertCollected(removed)
        // The other marker, which was in the same parse, is still there
        assertSame(body, body.children.single().parent)
    }

    @Test
    fun `the markers of a parse do not keep copies`() {
        val marker = TreeNode.createProcessingInstruction("marker", "name='a'")
        val scope = TreeNode.createElement("div").also { it.appendChild(marker) }
        val markers = ContentMarkers().also { it.add(marker) }
        assertCollected(WeakReference(marker.cloneNode(subtree = true)))
        assertSame(marker, markers.first(scope, "a"))
    }

    @Test
    fun `a parser stopped by a limit does not keep the markers it has parsed`() {
        val parser = HTMLParser(ParserLimits(maxNodes = 10))
        assertFailsWith<ParserLimitExceededException> { parser.parse("<body>" + "<?marker name='a'>".repeat(20)) }
        val field = HTMLParser::class.java.getDeclaredField("treeBuilder").apply { isAccessible = true }
        val contentMarkers = (field.get(parser) as TreeBuilder).contentMarkers
        val markers = ContentMarkers::class.java.getDeclaredField("markersByName").apply { isAccessible = true }
        assertEquals(emptyMap<Any, Any>(), markers.get(contentMarkers))
    }

    private fun assertCollected(reference: WeakReference<*>) {
        // Asking for a garbage collection doesn't guarantee that it has happened yet
        repeat(100) {
            System.gc()
            if (reference.get() == null) return
            Thread.sleep(20)
        }
        assertNull(reference.get())
    }
}
