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

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.ProcessingInstructionAttributes
import com.theakram.helium.tree.TreeNode

/**
 * Lets a template element with a for attribute replace the content between processing instruction markers,
 * for declarative out-of-order streaming.
 */
internal object ContentPatching {

    /**
     * [fragmentContext] is the parser's fragment context element, or null if it isn't parsing a fragment.
     *
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#prepare-content-patching
     */
    fun prepareContentPatching(scope: TreeNode, template: TreeNode, fragmentContext: TreeNode?): Boolean {
        // Steps 1 and 3 (step 2 is about custom elements, which Helium doesn't have):
        val markerName = checkNotNull(template.getAttribute("for")) { "The template must have a for attribute" }

        // Step 4:
        if (markerName.isEmpty()) return false

        // Step 5:
        val (start, end) = findMarkers(scope, markerName)

        // Step 6:
        if (start == null) return false

        // Step 7:
        var patchTarget = start.parent

        // Step 8:
        if (patchTarget?.type == NodeType.DOCUMENT_FRAGMENT && patchTarget.host == null) patchTarget = fragmentContext

        // Step 9:
        if (patchTarget != null &&
            (IntegrationPoints.isMathMLAnnotationXml(patchTarget) ||
                IntegrationPoints.isMathMLTextIntegrationPoint(patchTarget))
        ) {
            return false
        }

        // Steps 10-14, without the template content namespace: the contents are always parsed as HTML
        template.insertionTarget = start.parent
        template.insertionStartMarker = start
        template.insertionEndMarker = end

        // Step 15:
        if (start === end) return true

        // Steps 16-18:
        val removedNodes = mutableListOf<TreeNode>()
        for (currentNode in followingSiblings(start)) {
            if (currentNode === end) break
            removedNodes.add(currentNode)
        }

        // Step 23 (steps 19-22, 24 and 25 keep scripts from changing the document):
        for (node in removedNodes) {
            node.parent?.removeChild(node)
        }

        // Step 26:
        return true
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#find-markers
     */
    private fun findMarkers(scope: TreeNode, name: String): Pair<TreeNode?, TreeNode?> {
        // Step 1:
        for (descendant in descendants(scope)) {
            // Step 1.1:
            if (descendant.type != NodeType.PROCESSING_INSTRUCTION) continue
            // Step 1.2:
            if (ProcessingInstructionAttributes.get(descendant, "name") != name) continue
            // Step 1.3:
            if (descendant.name == "marker") return descendant to descendant
            // Step 1.4:
            if (descendant.name == "start") {
                val start = descendant
                var nestingLevel = 0
                for (sibling in followingSiblings(start)) {
                    if (sibling.type == NodeType.PROCESSING_INSTRUCTION) {
                        if (sibling.name == "start") nestingLevel++
                        if (sibling.name == "end") {
                            if (nestingLevel == 0) return start to sibling
                            nestingLevel--
                        }
                    }
                }
                return start to null
            }
        }
        // Step 2:
        return null to null
    }

    // The siblings after node, which must have a parent. Unlike nextSibling, this looks node up only once.
    private fun followingSiblings(node: TreeNode): List<TreeNode> {
        val siblings = node.parent!!.children
        return siblings.subList(siblings.indexOf(node) + 1, siblings.size)
    }

    // The descendants of node, in tree order, without recursing. It goes through children one at a time, instead of
    // putting them all on a stack first, so that finding a marker early skips the rest of a long list.
    private fun descendants(node: TreeNode): Sequence<TreeNode> = sequence {
        val iterators = ArrayDeque<Iterator<TreeNode>>()
        iterators.addLast(node.children.iterator())
        while (iterators.isNotEmpty()) {
            val children = iterators.last()
            if (children.hasNext()) {
                val child = children.next()
                yield(child)
                if (child.hasChildren()) iterators.addLast(child.children.iterator())
            } else {
                iterators.removeLast()
            }
        }
    }
}
