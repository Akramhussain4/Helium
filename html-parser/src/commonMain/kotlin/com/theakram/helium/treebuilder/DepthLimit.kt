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

package com.theakram.helium.treebuilder

import com.theakram.helium.ParserLimitExceededException
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

/**
 * Checks that no element is deeper than [maxDepth], as [com.theakram.helium.ParserLimits.maxDepth] defines it. That is
 * the depth in the tree, which the stack of open elements doesn't give: a form element can leave the stack while it is
 * still open, for example, and a template element with a for attribute puts its contents somewhere else.
 */
internal class DepthLimit(private val maxDepth: Int) {

    /**
     * The depth of some nodes far below the root, or for template contents, the depth of the template. That spares going
     * up to the root for each element, which would take quadratic time in a deep tree.
     */
    private var depths = HashMap<TreeNode, Int>()

    /** Checks [element], which the parser has just inserted, so it has no descendants. */
    fun checkInserted(element: TreeNode) {
        // An element that couldn't be inserted has no parent
        val parent = element.parent ?: return
        if (depthOf(parent) < maxDepth) return
        // The parent can be less deep than it was, if the parser has removed a node it is in from the tree
        forgetDepths()
        if (depthOf(parent) >= maxDepth) fail()
    }

    private fun depthOf(parent: TreeNode): Int {
        var depth = 0
        var steps = 0
        var node: TreeNode? = parent
        // Most trees aren't deep, and going up a few nodes is faster than looking them up
        while (node != null && steps < STEPS_BEFORE_LOOKUP) {
            if (node.type == NodeType.ELEMENT) depth++
            node = node.parent ?: node.host
            steps++
        }
        return if (node == null) depth else depth + rememberedDepthOf(node)
    }

    private fun rememberedDepthOf(start: TreeNode): Int {
        var depth = 0
        var node: TreeNode? = start
        while (node != null) {
            val known = depths[node]
            if (known != null) {
                depth += known
                break
            }
            if (node.type == NodeType.ELEMENT) depth++
            node = node.parent ?: node.host
        }
        if (node !== start) depths[start] = depth
        return depth
    }

    /** Must be called once the parser has moved nodes that it can still insert elements into, and between parses. */
    fun forgetDepths() {
        if (depths.isNotEmpty()) depths = HashMap()
    }

    /**
     * Checks every element under [root], a document or document fragment, once parsing is done. Most were checked when
     * they were inserted, but the adoption agency algorithm and selectedcontent elements move and copy whole subtrees.
     */
    fun checkTree(root: TreeNode) {
        // The nodes left to go through, each with the depth of the elements among its children
        val nodes = arrayListOf(root)
        val depths = arrayListOf(1)
        while (nodes.isNotEmpty()) {
            val node = nodes.removeAt(nodes.lastIndex)
            val depth = depths.removeAt(depths.lastIndex)
            for (child in node.children) {
                if (child.type != NodeType.ELEMENT) continue
                if (depth > maxDepth) fail()
                if (child.children.isNotEmpty()) {
                    nodes.add(child)
                    depths.add(depth + 1)
                }
                child.templateContent?.let {
                    nodes.add(it)
                    depths.add(depth + 1)
                }
            }
        }
    }

    private fun fail(): Nothing = throw ParserLimitExceededException(
        ParserLimitExceededException.Limit.DEPTH,
        "The input has an element nested deeper than ParserLimits.maxDepth, $maxDepth"
    )

    private companion object {
        const val STEPS_BEFORE_LOOKUP = 32
    }
}
