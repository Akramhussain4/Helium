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

import com.theakram.helium.tree.TreeNode

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#has-an-element-in-scope
 */
internal class ScopeChecker(private val stack: StackOfOpenElements) {

    fun hasElementInScope(tagName: String): Boolean {
        return hasTagNameInScopeWithBoundaries(tagName, DEFAULT_SCOPE_BOUNDARIES)
    }

    fun hasElementInListItemScope(tagName: String): Boolean {
        return hasTagNameInScopeWithBoundaries(tagName, LIST_ITEM_SCOPE_BOUNDARIES)
    }

    fun hasElementInButtonScope(tagName: String): Boolean {
        return hasTagNameInScopeWithBoundaries(tagName, BUTTON_SCOPE_BOUNDARIES)
    }

    fun hasElementInTableScope(tagName: String): Boolean {
        return hasTagNameInScopeWithBoundaries(tagName, TABLE_SCOPE_BOUNDARIES)
    }

    /** Whether the stack has an element in scope that is an HTML element whose tag name is one of [tagNames]. */
    fun hasElementInScope(tagNames: Set<String>): Boolean =
        isInScope(stack.ranks.lastHtml(tagNames), DEFAULT_SCOPE_BOUNDARIES)

    fun isElementInScope(element: TreeNode): Boolean {
        val index = stack.indexOf(element)
        return index >= 0 && isInScope(stack.rankAt(index), DEFAULT_SCOPE_BOUNDARIES)
    }

    // If any element with the tag name is in scope, the last one is
    private fun hasTagNameInScopeWithBoundaries(tagName: String, boundaries: Set<String>): Boolean =
        isInScope(stack.ranks.lastHtml(tagName), boundaries)

    /**
     * Whether the element whose rank is [rank], or -1 if there is none, is in the scope that ends at [boundaries]: the
     * steps go up the stack from the current node and look for the element before they look for a boundary, so it is
     * unless a boundary is below it.
     */
    private fun isInScope(rank: Int, boundaries: Set<String>): Boolean {
        val ranks = stack.ranks
        if (rank == -1) return false
        // Every boundary is one of these, and mostly none is below the element
        if (rank >= ranks.lastSpecialExceptAddressDivOrP()) return true
        if (ranks.lastHtml(boundaries) > rank) return false
        // Table scope is the only scope whose boundaries are all HTML elements. The others also end at a MathML mi,
        // mo, mn, ms, mtext or annotation-xml element and an SVG foreignObject, desc or title element, which are the
        // elements in the special category that aren't HTML elements.
        return boundaries === TABLE_SCOPE_BOUNDARIES || ranks.lastForeignSpecial() <= rank
    }

    companion object {
        private val DEFAULT_SCOPE_BOUNDARIES = setOf(
            "applet", "caption", "html", "table", "td", "th",
            "marquee", "object", "select", "template"
        )

        private val LIST_ITEM_SCOPE_BOUNDARIES = DEFAULT_SCOPE_BOUNDARIES + setOf("ol", "ul")

        private val BUTTON_SCOPE_BOUNDARIES = DEFAULT_SCOPE_BOUNDARIES + setOf("button")

        private val TABLE_SCOPE_BOUNDARIES = setOf("html", "table", "template")
    }
}
