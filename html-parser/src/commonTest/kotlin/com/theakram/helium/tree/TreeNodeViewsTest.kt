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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class TreeNodeViewsTest {
    private val nodesOfEachType = listOf(
        TreeNode.createDocument(),
        TreeNode.createDocumentType("html"),
        TreeNode.createElement("p"),
        TreeNode.createText("a"),
        TreeNode.createComment("a"),
        TreeNode.createProcessingInstruction("a", "b"),
        TreeNode.createDocumentFragment()
    )

    @Test
    fun childrenObtainedBeforeTheFirstChildReflectLaterChanges() {
        val parent = TreeNode.createElement("p")
        val children = parent.children
        assertTrue(children.isEmpty())

        val a = TreeNode.createText("a")
        val b = TreeNode.createText("b")
        parent.appendChild(b)
        assertEquals(listOf(b), children)
        parent.insertBefore(a, b)
        assertEquals(listOf(a, b), children)
        assertEquals(1, children.indexOf(b))
        assertSame(a, children.first())

        parent.removeChild(a)
        assertEquals(listOf(b), children)
        parent.removeChild(b)
        assertTrue(children.isEmpty())
        parent.appendChild(a)
        assertEquals(listOf(a), children)
        assertEquals(parent.children, children)
        assertEquals(parent.children.hashCode(), children.hashCode())
    }

    @Test
    fun childrenOfAFragmentReflectMovingThemOut() {
        val fragment = TreeNode.createDocumentFragment()
        val parent = TreeNode.createElement("p")
        val fragmentChildren = fragment.children
        val children = parent.children
        val nodes = List(20) { TreeNode.createComment("$it") }
        nodes.forEach(fragment::appendChild)
        assertEquals(nodes, fragmentChildren)
        parent.appendChild(fragment)
        assertTrue(fragmentChildren.isEmpty())
        assertEquals(nodes, children)
    }

    @Test
    fun attributesObtainedBeforeTheFirstAttributeReflectLaterChanges() {
        val element = TreeNode.createElement("p")
        val attributes = element.attributes
        assertTrue(attributes.isEmpty())
        element.setAttribute("a", "1")
        element.setAttributeNS(Namespaces.XLINK, "xlink:href", "2")
        assertEquals(listOf("1", "2"), attributes.map { it.value })
        element.setAttribute("a", "3")
        assertEquals("3", attributes[0].value)
        element.removeAttribute("a")
        element.removeAttributeNS(Namespaces.XLINK, "href")
        assertTrue(attributes.isEmpty())
        element.setAttribute("b", "4")
        assertEquals(listOf("b"), attributes.map { it.name })
    }

    @Test
    fun anElementCopiesTheAttributesItIsCreatedWith() {
        val given = mutableListOf(Attribute(localName = "a", value = "1"))
        val element = TreeNode.createElement("p", attributes = given)
        given.clear()
        val other = TreeNode.createElement("p", attributes = element.attributes)
        element.removeAttribute("a")
        assertEquals("1", other.getAttribute("a"))
    }

    @Test
    fun nodesOfOneTypeDoNotShareChildrenOrAttributes() {
        val first = TreeNode.createElement("p")
        val second = TreeNode.createElement("p")
        first.appendChild(TreeNode.createText("a"))
        first.setAttribute("a", "1")
        assertTrue(second.children.isEmpty())
        assertTrue(second.attributes.isEmpty())
    }

    @Test
    fun theViewsAreNotMutable() {
        val filled = HTMLParser().parse("<p id=a class=b>x<b>y</b></p>").getElementById("a")!!
        for (node in nodesOfEachType + filled) {
            for (list in listOf(node.children, node.attributes)) {
                assertNull(list as? MutableList<*>)
                assertNull(list as? MutableCollection<*>)
                assertNull(list.iterator() as? MutableIterator<*>)
                assertNull(list.listIterator() as? MutableListIterator<*>)
                assertNull(list.subList(0, list.size) as? MutableList<*>)
                assertNull(list.subList(0, list.size).iterator() as? MutableIterator<*>)
            }
        }
    }

    @Test
    fun theViewsWorkAsLists() {
        val parent = TreeNode.createElement("p")
        val nodes = List(5) { TreeNode.createText("$it") }
        nodes.forEach(parent::appendChild)
        val children = parent.children
        assertEquals(nodes.subList(1, 4), children.subList(1, 4))
        assertEquals(nodes.subList(2, 3), children.subList(1, 4).subList(1, 2))
        assertEquals(nodes.reversed(), children.asReversed())
        assertEquals(nodes, children.toList())
        val iterator = children.listIterator(5)
        assertFalse(iterator.hasNext())
        assertSame(nodes[4], iterator.previous())
        assertEquals(4, iterator.nextIndex())
        assertFailsWith<IndexOutOfBoundsException> { children[5] }
        assertFailsWith<IndexOutOfBoundsException> { TreeNode.createElement("p").children[0] }
        assertFailsWith<IndexOutOfBoundsException> { children.subList(0, 6) }
    }

    @Test
    fun changingTheTreeWhileGoingThroughChildrenActsAsForAnyMutableList() {
        // Whether that throws a ConcurrentModificationException depends on the platform
        fun visited(list: List<TreeNode>, add: (TreeNode) -> Unit): Pair<Int, Boolean> {
            var count = 0
            val result = runCatching {
                for (item in list) if (count++ < 5) add(TreeNode.createText("x"))
            }
            return count to (result.exceptionOrNull() is ConcurrentModificationException)
        }

        val parent = TreeNode.createElement("p")
        repeat(3) { parent.appendChild(TreeNode.createText("$it")) }
        val list = parent.children.toMutableList()
        assertEquals(visited(list) { list.add(it) }, visited(parent.children, parent::appendChild))
    }
}
