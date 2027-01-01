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

package com.theakram.helium.select

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

/** Thrown for a string that is not a valid list of selectors, where the DOM throws a "SyntaxError" DOMException. */
public class SelectorSyntaxException internal constructor(message: String) : IllegalArgumentException(message)

/**
 * Returns the first descendant element, in tree order, that matches [selectors], or null if there is none.
 *
 * Spec: https://dom.spec.whatwg.org/#dom-parentnode-queryselector
 *
 * @throws SelectorSyntaxException if [selectors] is not valid
 * @throws IllegalArgumentException if this is not a document, a document fragment or an element
 */
public fun TreeNode.querySelector(selectors: String): TreeNode? = selectFrom(this, selectors).firstOrNull()

/**
 * Returns all descendant elements that match [selectors], in tree order.
 *
 * Spec: https://dom.spec.whatwg.org/#dom-parentnode-queryselectorall
 *
 * @throws SelectorSyntaxException if [selectors] is not valid
 * @throws IllegalArgumentException if this is not a document, a document fragment or an element
 */
public fun TreeNode.querySelectorAll(selectors: String): List<TreeNode> = selectFrom(this, selectors).toList()

/**
 * Whether this element matches [selectors].
 *
 * Spec: https://dom.spec.whatwg.org/#dom-element-matches
 *
 * @throws SelectorSyntaxException if [selectors] is not valid
 * @throws IllegalArgumentException if this is not an element
 */
public fun TreeNode.matches(selectors: String): Boolean {
    requireElement(this)
    return Matcher(this).matchesAny(SelectorParser(selectors).parse(), this)
}

/**
 * Returns the nearest element that matches [selectors], out of this element and its ancestors, or null if there is none.
 *
 * Spec: https://dom.spec.whatwg.org/#dom-element-closest
 *
 * @throws SelectorSyntaxException if [selectors] is not valid
 * @throws IllegalArgumentException if this is not an element
 */
public fun TreeNode.closest(selectors: String): TreeNode? {
    requireElement(this)
    val parsed = SelectorParser(selectors).parse()
    val matcher = Matcher(this)
    return generateSequence(this) { it.parent }
        .firstOrNull { it.type == NodeType.ELEMENT && matcher.matchesAny(parsed, it) }
}

private fun requireElement(node: TreeNode) {
    require(node.type == NodeType.ELEMENT) { "The node is not an element" }
}

// https://dom.spec.whatwg.org/#scope-match-a-selectors-string
private fun selectFrom(node: TreeNode, selectors: String): Sequence<TreeNode> {
    require(node.type == NodeType.ELEMENT || node.type == NodeType.DOCUMENT || node.type == NodeType.DOCUMENT_FRAGMENT) {
        "Only documents, document fragments and elements can be searched"
    }
    val parsed = SelectorParser(selectors).parse()
    val matcher = Matcher(node)
    return node.descendants().filter { it.type == NodeType.ELEMENT && matcher.matchesAny(parsed, it) }
}
