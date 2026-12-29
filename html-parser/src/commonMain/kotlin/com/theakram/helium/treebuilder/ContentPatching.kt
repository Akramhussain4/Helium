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

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

/**
 * Lets a template element with a for attribute replace the content between processing instruction markers,
 * for declarative out-of-order streaming.
 */
internal object ContentPatching {

    /**
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#prepare-content-patching
     */
    fun prepareContentPatching(scope: TreeNode, template: TreeNode, treeBuilder: TreeBuilder): Boolean {
        // Steps 1 and 3 (step 2 is about custom elements, which Helium doesn't have):
        val markerName = checkNotNull(template.getAttribute("for")) { "The template must have a for attribute" }

        // Step 4:
        if (markerName.isEmpty()) return false

        // Steps 5 and 6. The end marker is only looked for below, once the start marker is one that can be patched:
        // otherwise every template with this name would go through the nodes after it again.
        val start = treeBuilder.contentMarkers.first(scope, markerName) ?: return false

        // Step 7:
        var patchTarget = start.parent

        // Step 8:
        if (patchTarget?.type == NodeType.DOCUMENT_FRAGMENT && patchTarget.host == null) {
            patchTarget = treeBuilder.contextElement
        }

        // Step 9:
        if (patchTarget != null &&
            (IntegrationPoints.isMathMLAnnotationXml(patchTarget) ||
                IntegrationPoints.isMathMLTextIntegrationPoint(patchTarget))
        ) {
            return false
        }

        val end = findEndMarker(start)

        // Steps 10-14:
        template.insertionTarget = start.parent
        template.insertionStartMarker = start
        template.insertionEndMarker = end
        template.templateContentNamespace = resolveParserContextNamespace(patchTarget, treeBuilder)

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
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#resolve-a-parser-context-namespace
     */
    private fun resolveParserContextNamespace(node: TreeNode?, treeBuilder: TreeBuilder): String {
        // Step 1:
        val element = if (node?.type == NodeType.DOCUMENT_FRAGMENT) node.host else node
        return when {
            // Step 2:
            element == null || element.type != NodeType.ELEMENT -> Namespaces.HTML
            // Step 3:
            element.isTemplate -> element.templateContentNamespace
            // Step 4:
            treeBuilder.isHTMLIntegrationPoint(element) -> Namespaces.HTML
            // Step 5:
            element.namespace == Namespaces.SVG -> Namespaces.SVG
            element.namespace == Namespaces.MATHML -> Namespaces.MATHML
            // Step 6:
            else -> Namespaces.HTML
        }
    }

    /**
     * Steps 1.3 and 1.4 of finding markers, given the [start] marker that [ContentMarkers.first] found.
     *
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#find-markers
     */
    private fun findEndMarker(start: TreeNode): TreeNode? {
        // Step 1.3:
        if (start.name == "marker") return start
        // Step 1.4:
        var nestingLevel = 0
        for (sibling in followingSiblings(start)) {
            if (sibling.type == NodeType.PROCESSING_INSTRUCTION) {
                if (sibling.name == "start") nestingLevel++
                if (sibling.name == "end") {
                    if (nestingLevel == 0) return sibling
                    nestingLevel--
                }
            }
        }
        return null
    }

    private fun followingSiblings(node: TreeNode): Sequence<TreeNode> =
        generateSequence(node.nextSibling) { it.nextSibling }
}
