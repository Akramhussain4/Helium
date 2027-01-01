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

import com.theakram.helium.tree.TreeNode

/**
 * Whether the element's directionality is 'ltr' rather than 'rtl'.
 *
 * Spec: https://html.spec.whatwg.org/multipage/dom.html#the-directionality
 */
internal fun isLeftToRight(element: TreeNode, parentIsLeftToRight: Boolean): Boolean = when (element.dirState()) {
    "ltr" -> true
    "rtl" -> false
    "auto" -> autoDirection(element) ?: true
    else -> when {
        element.htmlName == "bdi" -> autoDirection(element) ?: true
        element.htmlName == "input" && element.inputType() == "tel" -> true
        else -> parentIsLeftToRight
    }
}

/** The dir attribute's keyword, or null if it is missing or has another value. */
private fun TreeNode.dirState(): String? {
    if (htmlName == null) return null
    return attribute("dir")?.asciiLowercase()?.takeIf { it == "ltr" || it == "rtl" || it == "auto" }
}

/**
 * True for 'ltr', false for 'rtl', and null if the contents don't tell.
 *
 * Spec: https://html.spec.whatwg.org/multipage/dom.html#auto-directionality
 */
private fun autoDirection(element: TreeNode): Boolean? {
    val value = when (element.htmlName) {
        "textarea" -> element.textareaValue()
        "input" -> when (element.inputType()) {
            "hidden", "text", "search", "tel", "url", "email", "password", "submit", "reset", "button" ->
                element.inputValue()
            else -> return null
        }
        else -> return containedTextDirection(element)
    }
    return if (value.isEmpty()) null else isFirstStrongLeftToRight(value) ?: true
}

/** Spec: https://html.spec.whatwg.org/multipage/dom.html#contained-text-auto-directionality */
private fun containedTextDirection(element: TreeNode): Boolean? {
    var node = element.firstChild
    while (node != null) {
        if (node.isText) isFirstStrongLeftToRight(node.data.orEmpty())?.let { return it }
        val isSkipped = when (node.htmlName) {
            "bdi", "script", "style", "textarea" -> true
            else -> node.dirState() != null
        }
        node = node.nextIn(element, isSkipped)
    }
    return null
}
