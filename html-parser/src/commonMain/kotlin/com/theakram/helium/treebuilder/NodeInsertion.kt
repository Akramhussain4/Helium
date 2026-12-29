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
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.util.appendUnicode

/**
 * The parser has no sanitizer configuration, so the steps that apply one are not implemented.
 *
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#creating-and-inserting-nodes
 */
internal class NodeInsertion(
    private val stack: StackOfOpenElements,
    private val fosterParenting: FosterParenting,
    private val getCurrentNode: () -> TreeNode,
    /** Called before creating a text node. */
    private val countNode: () -> Unit
) {

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insertion-target-redirection-map
     */
    val insertionTargetRedirectionMap: MutableMap<TreeNode, InsertionLocation> = mutableMapOf()

    /** The text nodes that characters were appended to and that still hold their data in a builder. */
    private val textNodesAppendedTo = mutableListOf<TreeNode>()

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#appropriate-place-for-inserting-a-node
     */
    fun appropriatePlaceForInsertingNode(overrideTarget: TreeNode? = null): InsertionLocation {
        // Step 1:
        var targetParent = overrideTarget ?: getCurrentNode()
        // Step 2:
        var referenceChild: TreeNode? = null

        // Step 3:
        if (fosterParenting.isEnabled && TreeConstructionConstants.requiresFosterParenting(targetParent)) {
            // Step 3.1:
            val lastTemplateOrTableIndex = stack.indexOfLastHtmlElement(TEMPLATE_OR_TABLE)
            // Step 3.2:
            if (lastTemplateOrTableIndex == -1) {
                return InsertionLocation(stack[0], null)
            }
            val lastTemplateOrTable = stack[lastTemplateOrTableIndex]
            val lastTemplateOrTableParent = lastTemplateOrTable.parent
            when {
                // Step 3.3:
                lastTemplateOrTable.localName == "template" -> targetParent = lastTemplateOrTable

                // Step 3.4:
                lastTemplateOrTableParent != null -> {
                    targetParent = lastTemplateOrTableParent
                    referenceChild = lastTemplateOrTable
                }

                // Step 3.5:
                else -> targetParent = stack[lastTemplateOrTableIndex - 1]
            }
        }

        // Step 4:
        if (!targetParent.isTemplate) {
            return InsertionLocation(targetParent, referenceChild)
        }
        // Step 5:
        val patchInsertionTarget = targetParent.insertionTarget
        // Step 6:
        if (patchInsertionTarget == null) {
            return InsertionLocation(targetParent.templateContent!!, null)
        }
        // Step 7:
        val insertionEndMarker = targetParent.insertionEndMarker
        if (insertionEndMarker != null && insertionEndMarker.parent === patchInsertionTarget) {
            return InsertionLocation(patchInsertionTarget, insertionEndMarker)
        }
        // Step 8:
        return InsertionLocation(patchInsertionTarget, null)
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#adjusted-insertion-location
     */
    fun adjustedInsertionLocation(insertionLocation: InsertionLocation? = null): InsertionLocation {
        // Steps 1-2:
        val location = insertionLocation ?: appropriatePlaceForInsertingNode()
        // Step 3:
        val redirection = insertionTargetRedirectionMap[location.targetParent] ?: return location
        // Step 4:
        check(location.referenceChild == null) { "A redirected insertion location must not have a reference child" }
        // Steps 5 and 7. Step 6 is N/A: Helium has no streaming parsers, so there are no invalid reference child steps.
        return redirection
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insert-an-element-at-the-adjusted-insertion-location
     */
    fun insertElementAtAdjustedInsertionLocation(element: TreeNode, overrideLocation: InsertionLocation? = null) {
        // Step 1:
        val (targetParent, referenceChild) = adjustedInsertionLocation(overrideLocation)
        // Step 2:
        if (element.parent != null ||
            element.isHostIncludingInclusiveAncestorOf(targetParent) ||
            (targetParent.type == NodeType.DOCUMENT && targetParent.children.any { it.type == NodeType.ELEMENT })
        ) {
            return
        }
        // Step 3: Helium has no parser sanitizer configuration, so there is nothing to sanitize
        // Step 4: N/A. Nothing asks the parser to abort, and without scripts the reference child is still in the target
        // parent.
        // Step 5: An assertion that ensuring pre-insert validity doesn't throw. insertBefore below checks it.
        // Steps 6 and 8: Helium has no custom elements, so there are no custom element reactions to queue or invoke
        // Step 7:
        targetParent.insertBefore(element, referenceChild)
    }

    /**
     * The spec collects characters as pending text and inserts them together later. Helium inserts them at once, which
     * gives the same tree without scripts.
     *
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insert-a-character and
     * https://html.spec.whatwg.org/multipage/parsing.html#flush-pending-text
     */
    fun insertCharacter(codePoint: Int) {
        // Steps 1-2: The data is the one character passed in, codePoint
        // Steps 3 and 5:
        val (targetParent, referenceChild) = adjustedInsertionLocation()
        // Step 6:
        if (targetParent.type == NodeType.DOCUMENT) {
            return
        }
        // Flush pending text, step 5:
        val previousSibling = if (referenceChild != null) referenceChild.previousSibling else targetParent.lastChild
        // Flush pending text, step 6:
        if (previousSibling?.type == NodeType.TEXT) {
            if (!previousSibling.isAppendingData) {
                textNodesAppendedTo += previousSibling
            }
            previousSibling.appendData(codePoint)
        } else {
            countNode()
            val text = TreeNode.createText(StringBuilder(2).appendUnicode(codePoint).toString())
            targetParent.insertBefore(text, referenceChild)
        }
    }

    /**
     * Inserts the characters of [input] from [start] to [end], as [insertCharacter] does for each one: inserting a
     * character doesn't change where the next one goes.
     *
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insert-a-character
     */
    fun insertCharacters(input: String, start: Int, end: Int) {
        // Steps 1-2: A substring can keep all of the input in memory on JS, and toCharArray copies all of it on Wasm
        val data = CharArray(end - start) { input[start + it] }.concatToString()
        // Steps 3 and 5:
        val (targetParent, referenceChild) = adjustedInsertionLocation()
        // Step 6:
        if (targetParent.type == NodeType.DOCUMENT) {
            return
        }
        // Flush pending text, step 5:
        val previousSibling = if (referenceChild != null) referenceChild.previousSibling else targetParent.lastChild
        // Flush pending text, step 6:
        if (previousSibling?.type == NodeType.TEXT) {
            if (!previousSibling.isAppendingData) {
                textNodesAppendedTo += previousSibling
            }
            previousSibling.appendData(data, 0, data.length)
        } else {
            countNode()
            targetParent.insertBefore(TreeNode.createText(data), referenceChild)
        }
    }

    /** Turns the data of every text node that characters were appended to into a string, once parsing has stopped. */
    fun finishAppendingText() {
        textNodesAppendedTo.forEach { it.finishAppendingData() }
        textNodesAppendedTo.clear()
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insert-a-comment
     */
    fun insertComment(data: String, insertionLocation: InsertionLocation? = null) {
        // Step 3:
        val (targetParent, referenceChild) = adjustedInsertionLocation(insertionLocation)
        // Steps 5-6:
        targetParent.insertBefore(TreeNode.createComment(data), referenceChild)
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#insert-a-processing-instruction
     */
    fun insertProcessingInstruction(
        target: String,
        data: String,
        insertionLocation: InsertionLocation? = null
    ): TreeNode {
        // Step 4:
        val (targetParent, referenceChild) = adjustedInsertionLocation(insertionLocation)
        // Steps 6-7:
        val processingInstruction = TreeNode.createProcessingInstruction(target, data)
        targetParent.insertBefore(processingInstruction, referenceChild)
        return processingInstruction
    }

    private companion object {
        val TEMPLATE_OR_TABLE = setOf("template", "table")
    }
}
