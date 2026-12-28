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
 * The parser has no sanitizer configuration, so every sanitizer action is "Keep", and pendingRedirects stays empty.
 *
 * [run] returns false where step 4.3 says to act as described in the "any other end tag" entry of the "in body"
 * insertion mode, which its caller then does.
 *
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#adoption-agency-algorithm
 */
internal class AdoptionAgencyAlgorithm(
    private val stack: StackOfOpenElements,
    private val activeFormattingElements: ActiveFormattingElements,
    private val scopeChecker: ScopeChecker,
    private val treeBuilder: TreeBuilder
) {

    fun run(tagName: String): Boolean {
        // Step 1:
        val subject = tagName

        // Step 2:
        val currentNode = stack.currentNode
        if (currentNode != null &&
            currentNode.namespace == Namespaces.HTML &&
            currentNode.localName == subject &&
            !activeFormattingElements.contains(currentNode)
        ) {
            stack.pop()
            return true
        }

        // Step 3:
        var outerLoopCounter = 0

        // Step 4:
        while (true) {
            // Step 4.1:
            if (outerLoopCounter >= 8) {
                return true
            }

            // Step 4.2:
            outerLoopCounter++

            // Step 4.3:
            val formattingElement = activeFormattingElements.findLastElementByTagName(subject)
            if (formattingElement == null) {
                return false
            }

            // Step 4.4:
            if (!stack.contains(formattingElement)) {
                treeBuilder.parseError()
                activeFormattingElements.remove(formattingElement)
                return true
            }

            // Step 4.5:
            if (!scopeChecker.isElementInScope(formattingElement)) {
                treeBuilder.parseError()
                return true
            }

            // Step 4.6:
            if (stack.currentNode !== formattingElement) {
                treeBuilder.parseError()
            }

            // Step 4.7:
            val formattingElementIndex = stack.indexOf(formattingElement)
            var furthestBlockIndex = indexOfFurthestBlock(formattingElementIndex)

            // Step 4.8:
            if (furthestBlockIndex == -1) {
                stack.popUntilElement(formattingElement)
                activeFormattingElements.remove(formattingElement)
                return true
            }

            val furthestBlock = stack[furthestBlockIndex]

            // Step 4.9:
            val commonAncestor = stack[formattingElementIndex - 1]

            // Step 4.10: The bookmark is at formattingElement's position until it is moved after a new node
            var bookmarkAfter: TreeNode? = null

            // Step 4.11:
            var node: TreeNode = furthestBlock
            var lastNode: TreeNode = furthestBlock
            // Removing node from the stack doesn't move the elements above it, so its index keeps finding them
            var nodeIndex = furthestBlockIndex

            // Steps 4.12-4.13: pendingRedirects stays empty without a sanitizer configuration

            // Step 4.14:
            var innerLoopCounter = 0

            // Step 4.15:
            var bookmarkMoved = false

            // Step 4.16:
            while (true) {
                // Step 4.16.1:
                innerLoopCounter++

                // Step 4.16.2:
                nodeIndex--
                node = stack[nodeIndex]

                // Step 4.16.3:
                if (node === formattingElement) {
                    break
                }

                // Step 4.16.4:
                if (innerLoopCounter > 3 && activeFormattingElements.contains(node)) {
                    activeFormattingElements.remove(node)
                }

                // Step 4.16.5:
                if (!activeFormattingElements.contains(node)) {
                    stack.removeAt(nodeIndex)
                    furthestBlockIndex--
                    continue
                }

                // Step 4.16.6:
                val newElement = createElementForTokenOf(node, intendedParent = commonAncestor)
                activeFormattingElements.replace(node, newElement)
                stack.replaceAt(nodeIndex, newElement)
                node = newElement

                // Step 4.16.7:
                if (!bookmarkMoved) {
                    bookmarkAfter = node
                    bookmarkMoved = true
                }

                // Steps 4.16.8-4.16.11: With nodeAction "Keep", append lastNode to node
                node.appendChild(lastNode)
                lastNode = node
            }

            // Step 4.17:
            val insertionLocation = treeBuilder.appropriatePlaceForInsertingNode(commonAncestor)

            // Step 4.18:
            val (target, refNode) = treeBuilder.adjustedInsertionLocation(insertionLocation)

            // Step 4.19: pendingRedirects is empty

            // Step 4.20:
            lastNode.parent?.removeChild(lastNode)

            // Step 4.21:
            if (lastNode.parent == null &&
                !lastNode.isHostIncludingInclusiveAncestorOf(target) &&
                (target.type != NodeType.DOCUMENT || target.children.none { it.type == NodeType.ELEMENT }) &&
                (refNode == null || refNode.parent === target)
            ) {
                target.insertBefore(lastNode, refNode)
            }

            // Step 4.22:
            val newElement = createElementForTokenOf(formattingElement, intendedParent = furthestBlock)

            // Step 4.23:
            if (bookmarkAfter == null) {
                activeFormattingElements.replace(formattingElement, newElement)
            } else {
                val tokenAttributes = activeFormattingElements.tokenAttributesOf(formattingElement)
                activeFormattingElements.remove(formattingElement)
                activeFormattingElements.insertAfter(bookmarkAfter, newElement, tokenAttributes)
            }

            // Step 4.24:
            stack.removeAtAndInsertBelow(formattingElementIndex, furthestBlockIndex, newElement)

            // Steps 4.25-4.27: With sanitizerAction "Keep", move furthestBlock's children into newElement
            furthestBlock.children.toList().forEach { child -> newElement.appendChild(child) }
            val (newElementParent, newElementRefNode) =
                treeBuilder.adjustedInsertionLocation(InsertionLocation(furthestBlock, null))
            newElementParent.insertBefore(newElement, newElementRefNode)

            // Steps 4.28-4.29:
            var belowIndex = furthestBlockIndex + 1
            while (belowIndex < stack.size && treeBuilder.insertionTargetRedirectionMap.containsKey(stack[belowIndex])) {
                treeBuilder.insertionTargetRedirectionMap[stack[belowIndex]] =
                    treeBuilder.adjustedInsertionLocation(InsertionLocation(newElement, null))
                belowIndex++
            }
            treeBuilder.openElementsMoved()
        }
    }

    // The index of the topmost node lower in the stack than the formatting element that is in the special category, or
    // -1 if there is none
    private fun indexOfFurthestBlock(formattingElementIndex: Int): Int {
        for (i in (formattingElementIndex + 1) until stack.size) {
            if (TreeConstructionConstants.isSpecialElement(stack[i])) return i
        }
        return -1
    }

    // Creates an element for the token for which element, an element in the list of active formatting elements, was
    // created, in the HTML namespace
    // "Create an element for the token for which" the element "was created, in the HTML namespace, with" the given
    // node "as the intended parent"
    private fun createElementForTokenOf(element: TreeNode, intendedParent: TreeNode): TreeNode =
        treeBuilder.createElementForToken(
            checkNotNull(element.localName),
            Namespaces.HTML,
            activeFormattingElements.tokenAttributesOf(element),
            intendedParent
        )
}
