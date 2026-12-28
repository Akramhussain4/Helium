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

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Siblings are the nodes next to a node in its parent's children, whatever happened to the tree before, and going from
 * one to the next doesn't search through all of them: each walk over [SIBLINGS] siblings takes tens of seconds to
 * minutes if it does.
 */
internal class TreeNodeSiblingTest {

    private fun parentOf(count: Int): TreeNode {
        val parent = TreeNode.createElement("div")
        repeat(count) { parent.appendChild(TreeNode.createText("")) }
        return parent
    }

    private fun insertFirst(parent: TreeNode, count: Int) =
        repeat(count) { parent.insertBefore(TreeNode.createComment(""), parent.firstChild) }

    private fun assertSiblingsMatchChildren(parent: TreeNode) {
        val children = parent.children
        for (child in children) {
            val index = children.indexOf(child)
            assertSame(children.getOrNull(index - 1), child.previousSibling)
            assertSame(children.getOrNull(index + 1), child.nextSibling)
        }
    }

    @Test
    fun `siblings are walked in linear time from either end`() {
        val parent = parentOf(SIBLINGS)
        assertEquals(SIBLINGS, generateSequence(parent.firstChild) { it.nextSibling }.count())
        assertEquals(SIBLINGS, generateSequence(parent.lastChild) { it.previousSibling }.count())
    }

    @Test
    fun `siblings are walked in linear time after insertions and removals before them`() {
        val parent = parentOf(SIBLINGS)
        insertFirst(parent, 1_000)
        assertEquals(SIBLINGS + 1_000, generateSequence(parent.lastChild) { it.previousSibling }.count())
        repeat(1_000) { parent.removeChild(parent.firstChild!!) }
        assertEquals(SIBLINGS, generateSequence(parent.firstChild) { it.nextSibling }.count())
    }

    @Test
    fun `siblings of nodes reached by index are found in linear time in any order`() {
        val parent = parentOf(SIBLINGS)
        val children = parent.children
        // Each order starts with every node away from where it was when its siblings were last looked up
        insertFirst(parent, 1_000)
        for (index in 1 until children.size) assertSame(children[index - 1], children[index].previousSibling)
        insertFirst(parent, 1_000)
        for (index in children.size - 2 downTo 0) assertSame(children[index + 1], children[index].nextSibling)
        insertFirst(parent, 1_000)
        val random = Random(SEED)
        repeat(SIBLINGS) {
            val index = random.nextInt(children.size)
            assertSame(children.getOrNull(index + 1), children[index].nextSibling)
        }
    }

    @Test
    fun `a node far from where it was finds its siblings`() {
        val parent = parentOf(1_000)
        val last = parent.lastChild!!
        while (parent.firstChild !== last) parent.removeChild(parent.firstChild!!)
        assertEquals(null, last.previousSibling)
        assertEquals(null, last.nextSibling)
        insertFirst(parent, 1_000)
        assertSame(parent.children[999], last.previousSibling)
        assertEquals(null, last.nextSibling)
        assertSiblingsMatchChildren(parent)
    }

    @Test
    fun `nodes can be removed and inserted while walking their siblings`() {
        val parent = parentOf(1_000)
        val nodes = parent.children.toList()
        var index = 0
        var node = parent.firstChild
        while (node != null) {
            assertSame(nodes[index], node)
            val next = node.nextSibling
            when (index % 3) {
                0 -> parent.removeChild(node)
                1 -> insertFirst(parent, 2)
            }
            node = next
            index++
        }
        assertEquals(1_000, index)
        assertEquals(nodes.filterIndexed { i, _ -> i % 3 != 0 }, parent.children.filter { it.type == NodeType.TEXT })
        assertSiblingsMatchChildren(parent)
    }

    @Test
    fun `a node without a parent has no siblings`() {
        val parent = parentOf(3)
        val middle = parent.children[1]
        parent.removeChild(middle)
        assertEquals(null, middle.previousSibling)
        assertEquals(null, middle.nextSibling)
        assertEquals(null, parent.nextSibling)
        val template = TreeNode.createElement("template")
        assertEquals(null, template.templateContent!!.nextSibling)
    }

    /**
     * Makes random changes to a few parents, one of them a template's contents, and to lists of what their children
     * should be, and compares them and the siblings of some of the nodes after each change.
     */
    @Test
    fun `siblings match the children after random changes`() {
        val random = Random(SEED)
        val template = TreeNode.createElement("template")
        val parents = listOf(TreeNode.createElement("div"), TreeNode.createElement("p"), template.templateContent!!)
        val expected = parents.map { mutableListOf<TreeNode>() }

        fun newNode() = TreeNode.createText("")

        fun insert(target: Int, nodes: List<TreeNode>, inserted: TreeNode) {
            val list = expected[target]
            val index = when (random.nextInt(4)) {
                0 -> 0
                1, 2 -> list.size
                else -> random.nextInt(list.size + 1)
            }
            parents[target].insertBefore(inserted, list.getOrNull(index))
            // A node inserted before itself stays where it is
            val reference = list.drop(index).firstOrNull { it !in nodes }
            for (siblings in expected) siblings.removeAll(nodes)
            list.addAll(if (reference == null) list.size else list.indexOf(reference), nodes)
        }

        repeat(10_000) { step ->
            val target = random.nextInt(parents.size)
            val source = random.nextInt(parents.size)
            when (random.nextInt(10)) {
                0, 1, 2 -> newNode().let { insert(target, listOf(it), it) }

                3, 4 -> expected[source].randomOrNull(random)?.let { insert(target, listOf(it), it) }

                5, 6 -> expected[target].randomOrNull(random)?.let {
                    parents[target].removeChild(it)
                    expected[target].remove(it)
                }

                7 -> {
                    val fragment = TreeNode.createDocumentFragment()
                    val nodes = List(random.nextInt(20)) { newNode() }
                    nodes.forEach { fragment.appendChild(it) }
                    insert(target, nodes, fragment)
                    assertEquals(emptyList(), fragment.children)
                }

                8 -> if (expected[target].size > 100) {
                    repeat(random.nextInt(100)) {
                        val removed = if (random.nextBoolean()) parents[target].firstChild!! else parents[target].lastChild!!
                        parents[target].removeChild(removed)
                        expected[target].remove(removed)
                    }
                }

                else -> assertSiblingsMatchChildren(parents[target].cloneNode(subtree = true))
            }
            for ((parent, children) in parents.zip(expected)) {
                assertEquals(children, parent.children)
                // Only a few nodes, so that the others are looked up after any number of changes
                repeat(2) {
                    if (children.isNotEmpty()) {
                        val index = random.nextInt(children.size)
                        assertSame(children.getOrNull(index - 1), children[index].previousSibling, "Step $step")
                        assertSame(children.getOrNull(index + 1), children[index].nextSibling, "Step $step")
                    }
                }
            }
        }
        parents.forEach(::assertSiblingsMatchChildren)
        assertSiblingsMatchChildren(template.cloneNode(subtree = true).templateContent!!)
    }

    private companion object {
        const val SIBLINGS = 400_000
        const val SEED = 20261228
    }
}
