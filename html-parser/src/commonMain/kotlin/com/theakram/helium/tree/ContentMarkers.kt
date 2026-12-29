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

/**
 * The processing instructions in a parser's input that can start a content patch, by their name attribute. Finding one
 * by going through the tree each time would take quadratic time with many patches.
 *
 * It doesn't know where they are, so moving nodes doesn't change it.
 */
internal class ContentMarkers {
    private var markersByName = HashMap<String, LinkedHashSet<TreeNode>>()

    // The names of markers that were copied into a selectedcontent element. The copies themselves aren't kept: that
    // would keep every replaced copy in memory.
    private var copiedNames = HashSet<String>()

    private var isParsing = true

    /** Must be called for each processing instruction the parser creates. */
    fun add(processingInstruction: TreeNode) {
        if (!processingInstruction.isStartOrMarker()) return
        val name = ProcessingInstructionAttributes.get(processingInstruction, "name") ?: return
        markersByName.getOrPut(name) { LinkedHashSet() } += processingInstruction
        processingInstruction.contentMarkers = this
    }

    /** Must be called when [marker], which [add] was called for, is copied. */
    fun copied(marker: TreeNode) {
        if (!isParsing) return
        ProcessingInstructionAttributes.get(marker, "name")?.let { copiedNames += it }
        // Once is enough. The data can be long, and there can be many copies.
        marker.contentMarkers = null
    }

    /**
     * The first marker or start marker called [name] among the descendants of [scope], in tree order, or null.
     *
     * It goes up from each marker with that name to find those in the scope, and at the same time through the
     * scope's descendants. Whichever is done first has the answer, so neither markers that are deep in the tree or
     * outside the scope nor a scope with many nodes make it slow on their own. If a marker with that name was copied,
     * it only goes through the descendants.
     */
    fun first(scope: TreeNode, name: String): TreeNode? {
        val markers = markersByName[name] ?: return null
        if (name in copiedNames) {
            return scope.descendants().firstOrNull {
                it.isStartOrMarker() && ProcessingInstructionAttributes.get(it, "name") == name
            }
        }
        val descendants = scope.descendants().iterator()
        // For each node above a marker, its first child that is or has one
        val firstChildWithMarker = HashMap<TreeNode, TreeNode>()
        val iterator = markers.iterator()
        while (iterator.hasNext()) {
            var node = iterator.next()
            // The parser never inserts a processing instruction again that was removed on its own
            if (node.parent == null) iterator.remove()
            while (node !== scope) {
                val parent = node.parent ?: break
                repeat(DESCENDANTS_PER_ANCESTOR) {
                    if (!descendants.hasNext()) return null
                    val descendant = descendants.next()
                    if (descendant.type == NodeType.PROCESSING_INSTRUCTION && descendant in markers) return descendant
                }
                val other = firstChildWithMarker[parent]
                if (other == null || parent.indexOfChild(node) < parent.indexOfChild(other)) {
                    firstChildWithMarker[parent] = node
                }
                // Another marker went up from here before
                if (other != null) break
                node = parent
            }
        }
        var first = firstChildWithMarker[scope] ?: return null
        while (true) first = firstChildWithMarker[first] ?: return first
    }

    /** Must be called once the tree is finished. Lets go of all nodes, some of which may not be in the tree. */
    fun parsingStopped() {
        isParsing = false
        // New ones, since clearing them would keep their capacity
        markersByName = HashMap()
        copiedNames = HashSet()
    }

    private fun TreeNode.isStartOrMarker(): Boolean =
        type == NodeType.PROCESSING_INSTRUCTION && (localName == "marker" || localName == "start")

    private companion object {
        // Going up takes about this many times as long for each node as going through the descendants
        const val DESCENDANTS_PER_ANCESTOR = 8
    }
}
