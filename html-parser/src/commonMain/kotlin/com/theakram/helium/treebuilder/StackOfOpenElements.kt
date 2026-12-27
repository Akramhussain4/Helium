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
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.tree.isHtmlElement
import com.theakram.helium.tree.updateDescendantSelectedcontentsForOption

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#the-stack-of-open-elements
 */
internal class StackOfOpenElements {

    private val elements = mutableListOf<TreeNode>()

    /**
     * How many HTML elements with each tag name are on the stack, so that looking for one that isn't there, as most
     * start tags do for a p element in button scope, needn't go through the whole stack.
     */
    private val htmlElementCounts = HashMap<String, Int>()

    /** Whether the stack has an HTML element whose tag name is [tagName]. */
    fun hasHtmlElement(tagName: String): Boolean = tagName in htmlElementCounts

    private fun countAdded(element: TreeNode) {
        val name = element.localName
        if (name == null || element.namespace != Namespaces.HTML) return
        htmlElementCounts[name] = (htmlElementCounts[name] ?: 0) + 1
    }

    private fun countRemoved(element: TreeNode) {
        val name = element.localName
        if (name == null || element.namespace != Namespaces.HTML) return
        val count = htmlElementCounts[name] ?: return
        if (count == 1) htmlElementCounts.remove(name) else htmlElementCounts[name] = count - 1
    }

    val currentNode: TreeNode?
        get() = elements.lastOrNull()

    val size: Int
        get() = elements.size

    fun isEmpty(): Boolean = elements.isEmpty()

    fun isNotEmpty(): Boolean = elements.isNotEmpty()

    fun push(element: TreeNode) {
        elements.add(element)
        countAdded(element)
    }

    fun pop(): TreeNode? = elements.removeLastOrNull()?.also { popped ->
        countRemoved(popped)
        // "When an option element option is popped off the stack of open elements of an HTML parser or XML parser,
        // update descendant selectedcontent elements for an option given option."
        // (https://html.spec.whatwg.org/multipage/form-elements.html#the-option-element)
        if (popped.isHtmlElement("option")) popped.updateDescendantSelectedcontentsForOption()
    }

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

    // An element is on the stack at most once, and the ones looked for are mostly near the current node
    fun indexOf(element: TreeNode): Int = elements.lastIndexOf(element)

    fun indexOfLastTagName(tagName: String): Int {
        return elements.indexOfLast {
            it.namespace == Namespaces.HTML && it.localName == tagName
        }
    }

    fun insertAfter(afterElement: TreeNode, newElement: TreeNode) {
        val index = indexOf(afterElement)
        require(index >= 0) { "Element not found in stack" }
        elements.add(index + 1, newElement)
        countAdded(newElement)
    }

    fun replace(oldElement: TreeNode, newElement: TreeNode): Boolean {
        val index = indexOf(oldElement)
        return if (index >= 0) {
            elements[index] = newElement
            countRemoved(oldElement)
            countAdded(newElement)
            true
        } else {
            false
        }
    }


    inline fun findLast(predicate: (TreeNode) -> Boolean): TreeNode? {
        return elements.findLast(predicate)
    }

    inline fun indexOfLast(predicate: (TreeNode) -> Boolean): Int = elements.indexOfLast(predicate)

    operator fun get(index: Int): TreeNode = elements[index]

    fun remove(element: TreeNode): Boolean {
        val index = indexOf(element)
        if (index < 0) return false
        elements.removeAt(index)
        countRemoved(element)
        return true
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
        htmlElementCounts.clear()
    }

    override fun toString(): String {
        return elements.joinToString(" -> ") { "<${it.localName}>" }
    }
}
