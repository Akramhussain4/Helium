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
import com.theakram.helium.tree.SelectedcontentUpdatesAfterParsing
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.tree.isHtmlElement
import com.theakram.helium.tree.selectChildrenParsedSteps
import com.theakram.helium.tree.updateDescendantSelectedcontentsForOption

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#the-stack-of-open-elements
 */
internal class StackOfOpenElements {

    private val elements = mutableListOf<TreeNode>()

    /** The rank of each element in [elements]. */
    private val elementRanks = SortedInts()

    /** The kind of each element in [elements]. */
    private val kinds = ArrayList<OpenElementRanks.Kind>()

    /** Where the last element of each kind is, for the steps that look for one. */
    val ranks = OpenElementRanks()

    /** The updates that the select elements which were on the stack wait for the end of the parse with. */
    var updatesAfterParsing = SelectedcontentUpdatesAfterParsing()
        private set

    /** Whether the stack has an HTML element whose tag name is [tagName]. */
    fun hasHtmlElement(tagName: String): Boolean = ranks.countOfHtml(tagName) > 0

    val currentNode: TreeNode?
        get() = elements.lastOrNull()

    val size: Int
        get() = elements.size

    fun isEmpty(): Boolean = elements.isEmpty()

    fun isNotEmpty(): Boolean = elements.isNotEmpty()

    fun push(element: TreeNode) {
        val rank = elementRanks.lastOrMinusOne() + 1
        elements.add(element)
        elementRanks.add(rank)
        kinds.add(ranks.add(element, rank))
        if (element.isHtmlElement("select")) {
            element.selectState.isOpen = true
            element.selectState.updatesAfterParsing = updatesAfterParsing
        }
    }

    fun pop(): TreeNode? = currentNode?.also { removeAt(lastIndex) }

    fun popUntil(tagName: String) {
        while (elements.isNotEmpty()) {
            val element = pop()
            if (element?.namespace == Namespaces.HTML && element.localName == tagName) {
                break
            }
        }
    }

    fun popUntilElement(element: TreeNode) {
        while (elements.isNotEmpty()) {
            val popped = pop()
            if (popped === element) break
        }
    }

    inline fun popWhile(predicate: (TreeNode) -> Boolean) {
        while (elements.isNotEmpty() && currentNode?.let(predicate) == true) {
            pop()
        }
    }

    operator fun contains(element: TreeNode): Boolean = indexOf(element) >= 0

    fun indexOf(element: TreeNode): Int {
        val rank = ranks.rankOf(element)
        if (rank != -1) return indexOfRank(rank)
        // An element is on the stack at most once. Those that aren't looked up are mostly near the current node.
        val firstIndex = OpenElementRanks.FIRST_RANK_LOOKED_UP
        var index = if (size > firstIndex && ranks.isLookedUp(element)) firstIndex - 1 else lastIndex
        while (index >= 0 && elements[index] !== element) index--
        return index
    }

    fun rankAt(index: Int): Int = elementRanks[index]

    /** The index of the element whose rank is [rank], or -1 if [rank] is -1. */
    fun indexOfRank(rank: Int): Int = if (rank == -1) -1 else elementRanks.indexOf(rank)

    /** The index of the last HTML element whose tag name is one of [tagNames], or -1 if there is none. */
    fun indexOfLastHtmlElement(tagNames: Set<String>): Int = indexOfRank(ranks.lastHtml(tagNames))

    fun replaceAt(index: Int, element: TreeNode) {
        val rank = elementRanks[index]
        ranks.remove(elements[index], kinds[index], rank)
        elements[index] = element
        kinds[index] = ranks.add(element, rank)
    }

    /**
     * Removes the element at [index] and inserts [element] immediately below the one at [belowIndex], no lesser index,
     * on the stack. Only the elements between the two move, by one, each taking the rank of the one before it.
     */
    fun removeAtAndInsertBelow(index: Int, belowIndex: Int, element: TreeNode) {
        ranks.remove(elements[index], kinds[index], elementRanks[index])
        for (i in index until belowIndex) {
            val moved = elements[i + 1]
            val kind = kinds[i + 1]
            ranks.move(moved, kind, elementRanks[i + 1], elementRanks[i])
            elements[i] = moved
            kinds[i] = kind
        }
        kinds[belowIndex] = ranks.add(element, elementRanks[belowIndex])
        elements[belowIndex] = element
    }

    inline fun findLast(predicate: (TreeNode) -> Boolean): TreeNode? {
        return elements.findLast(predicate)
    }

    operator fun get(index: Int): TreeNode = elements[index]

    fun remove(element: TreeNode): Boolean {
        val index = indexOf(element)
        if (index < 0) return false
        removeAt(index)
        return true
    }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#remove-an-element-from-the-stack-of-open-elements
     */
    fun removeAt(index: Int) {
        // Step 1:
        val element = elements.removeAt(index)
        ranks.remove(element, kinds.removeAt(index), elementRanks[index])
        elementRanks.removeAt(index)

        // Step 2: Finish parsing the children of the element. Only the option and select elements' steps for that are run
        // here.
        if (element.isHtmlElement("option")) {
            element.updateDescendantSelectedcontentsForOption()
        } else if (element.isHtmlElement("select")) {
            element.selectState.isOpen = false
            element.selectChildrenParsedSteps()
        }
    }

    /**
     * The stack as a read-only list, from the topmost element (the html element) to the current node, without copying
     * it. It is a view, so pushing or popping changes it: a loop over it that changes the stack must stop iterating
     * right after.
     */
    fun asList(): List<TreeNode> = elements

    val lastIndex: Int
        get() = elements.lastIndex

    fun clear() {
        elements.clear()
        kinds.clear()
        elementRanks.clear()
        ranks.clear()
        updatesAfterParsing = SelectedcontentUpdatesAfterParsing()
    }

    override fun toString(): String {
        return elements.joinToString(" -> ") { "<${it.localName}>" }
    }
}
