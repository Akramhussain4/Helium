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

// How far apart the nodes that keep their Ancestors are. Few trees are deep enough to need any.
private const val CACHE_INTERVAL = 128

/**
 * The root of a node's tree, how many ancestors the node has, and the nearest form element and the nearest option
 * container among the node and its ancestors. [version] is the root's [TreeNode.ancestorsVersion] when they were looked
 * up.
 */
internal class Ancestors(
    val root: TreeNode,
    val depth: Int,
    val nearestForm: TreeNode?,
    val nearestOptionContainer: TreeNode?,
    val version: Any?
)

/**
 * Looks up this node's [Ancestors]. In a deep tree some nodes on the way up keep theirs, so that the parser doesn't go
 * up to the root for each element it inserts.
 */
internal fun TreeNode.ancestors(): Ancestors {
    nearbyAncestors()?.let { return it }

    val nodesToCache = mutableListOf<TreeNode>()
    var node = this
    var distance = 0
    while (node.currentAncestors() == null) {
        if (distance++ % CACHE_INTERVAL == 0) nodesToCache.add(node)
        val parent = node.parent
        if (parent == null) {
            if (node.ancestorsVersion == null) node.ancestorsVersion = Any()
            break
        }
        node = parent
    }
    // From the top, so that each finds the one before it nearby
    for (nodeToCache in nodesToCache.asReversed()) nodeToCache.cachedAncestors = nodeToCache.nearbyAncestors()
    return cachedAncestors!!
}

/** This node's [Ancestors] if the root or a node that keeps its own is at most [CACHE_INTERVAL] nodes up. */
private fun TreeNode.nearbyAncestors(): Ancestors? {
    var nearestForm: TreeNode? = null
    var nearestOptionContainer: TreeNode? = null
    var node = this
    for (distance in 0..CACHE_INTERVAL) {
        node.currentAncestors()?.let {
            if (distance == 0) return it
            return Ancestors(
                it.root,
                it.depth + distance,
                nearestForm ?: it.nearestForm,
                nearestOptionContainer ?: it.nearestOptionContainer,
                it.version
            )
        }
        if (nearestForm == null && node.isHtmlForm()) nearestForm = node
        if (nearestOptionContainer == null && node.isOptionContainer()) nearestOptionContainer = node
        node = node.parent
            ?: return Ancestors(node, distance, nearestForm, nearestOptionContainer, node.ancestorsVersion)
    }
    return null
}

/** What this node keeps, unless its ancestors may have changed since. */
private fun TreeNode.currentAncestors(): Ancestors? =
    cachedAncestors?.takeIf { it.version === it.root.ancestorsVersion }
