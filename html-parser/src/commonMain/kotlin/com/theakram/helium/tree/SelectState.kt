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

/**
 * What a [TreeNode] keeps if it is a select element. It is an object of its own because most nodes aren't, and each
 * field in [TreeNode] takes memory for all of them.
 */
internal class SelectState {

    /**
     * Whether the selectedness setting algorithm has run for the select element, and the option it left selected, so
     * that an option appended to it needn't go through its whole list of options.
     */
    var hasRunSelectednessSettingAlgorithm: Boolean = false
    var selectedOptionAfterLastRun: TreeNode? = null

    /**
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#select-pending-selectedcontent-update
     */
    var hasPendingSelectedcontentUpdate: Boolean = false

    /** The select element's enabled selectedcontent descendants in tree order, or null if they need finding. */
    var selectedcontentsInTreeOrder: MutableList<TreeNode>? = null
}
