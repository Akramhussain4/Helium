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

internal class TreeOrderTest {

    @Test
    fun `nodes compare in tree order after nodes were moved and removed`() {
        val random = Random(1)
        repeat(20) {
            val root = TreeNode.createElement("div")
            val nodes = mutableListOf(root)
            repeat(200) { step ->
                // Half of the time the root, so that it gets many children
                val parent = if (random.nextBoolean()) root else nodes.random(random)
                val reference = (parent.children + null).random(random)
                val moved = nodes.random(random)
                when {
                    step < 40 -> TreeNode.createElement("p").let {
                        nodes += it
                        parent.insertBefore(it, reference)
                    }
                    // Removing or moving a node leaves the ones after it with an outdated index
                    step % 5 == 0 -> moved.parent?.removeChild(moved)
                    // Not into itself
                    generateSequence(parent) { it.parent }.none { it === moved } && reference !== moved ->
                        parent.insertBefore(moved, reference)
                }
                if (step % 20 == 19) assertAllInOrder(root)
            }
        }
    }

    @Test
    fun `nodes deep in a tree stay in order when they move`() {
        val nodes = MutableList(400) { TreeNode.createElement("p") }
        val root = nodes.first()
        nodes.zipWithNext { parent, child -> parent.appendChild(child) }
        assertEquals(-1, compareTreeOrder(nodes[398], nodes[399]))

        // Up, and then down again below its old place
        root.insertBefore(nodes[200], nodes[1])
        assertEquals(1, compareTreeOrder(nodes[199], nodes[399]))
        assertEquals(-1, compareTreeOrder(nodes[200], nodes[399]))
        nodes[199].appendChild(nodes[300])
        assertEquals(1, compareTreeOrder(nodes[399], nodes[299]))
        assertEquals(1, compareTreeOrder(nodes[399], nodes[199]))

        // Out of the tree, and back with more nodes above it
        nodes[199].removeChild(nodes[300])
        assertEquals(-1, compareTreeOrder(nodes[300], nodes[399]))
        nodes[299].appendChild(nodes[300])
        assertEquals(-1, compareTreeOrder(nodes[299], nodes[399]))
        assertEquals(1, compareTreeOrder(nodes[199], nodes[399]))
    }

    private fun assertAllInOrder(root: TreeNode) {
        val inOrder = listOf(root) + root.descendants()
        for ((i, a) in inOrder.withIndex()) {
            for ((j, b) in inOrder.withIndex()) {
                assertEquals(i.compareTo(j), compareTreeOrder(a, b))
            }
        }
    }
}
