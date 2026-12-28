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

import com.theakram.helium.ParserLimitExceededException

/**
 * Counts the nodes that one parse creates, as [com.theakram.helium.ParserLimits.maxNodes] defines them, and stops it at
 * [maxNodes]. The parser counts those it creates itself. The elements it creates have this limit too, so that copying
 * them into a selectedcontent element, which can happen in the middle of any insertion, counts the copies.
 */
internal class NodeLimit(private val maxNodes: Int) {
    private var count = 0
    private var isParsing = true

    /** Must be called before creating a node with [attributeCount] attributes. */
    fun countNode(attributeCount: Int = 0) = count(1 + attributeCount)

    /**
     * Must be called before copying [node], without what is in it. Text can go on after it was copied, which copies all
     * of it again, so its length counts too.
     */
    fun countCopy(node: TreeNode) {
        if (!isParsing) return
        val textLength = if (node.type == NodeType.TEXT) node.data.orEmpty().length else 0
        count(1 + node.attributes.size + textLength / COPIED_CHARACTERS_PER_NODE)
    }

    private fun count(added: Int) {
        if (!isParsing) return
        // Compared like this so that it can't overflow
        if (added > maxNodes - count) {
            // Nothing more can be created, whatever still runs before the exception reaches the parser's caller
            count = maxNodes
            throw ParserLimitExceededException(
                ParserLimitExceededException.Limit.NODES,
                "The input makes the parser create more nodes than ParserLimits.maxNodes, $maxNodes"
            )
        }
        count += added
    }

    /** Must be called once the tree is finished, so that changing it afterwards doesn't count. */
    fun parsingStopped() {
        isParsing = false
    }

    private companion object {
        const val COPIED_CHARACTERS_PER_NODE = 100
    }
}
