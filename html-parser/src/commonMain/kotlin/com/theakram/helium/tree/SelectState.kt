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

    /** Whether the select element is on a parser's stack of open elements. */
    var isOpen: Boolean = false

    /** The updates that the parser which created the select element runs when it finishes, or null if none did. */
    var updatesAfterParsing: SelectedcontentUpdatesAfterParsing? = null

    /**
     * For a select element with a multiple attribute, the [TreeNode.contentsVersion] of the selectedcontent elements that
     * have a copy of each option as it is now. Null once an option joined or left its list of options or has changed,
     * other than in its selectedness, which the copies follow at once.
     */
    var optionsVersion: Any? = null

    /** The select element's enabled selectedcontent descendants in tree order, or null if they need finding. */
    var selectedcontentsInTreeOrder: MutableList<TreeNode>? = null
}

/**
 * The selectedcontent updates of select elements with a multiple attribute that were queued while a parser was changing
 * their options. The spec queues them as microtasks. An inserted option's contents are parsed after its insertion, so
 * the updates wait until the parser finishes, and so an update for each of many options isn't needed either.
 */
internal class SelectedcontentUpdatesAfterParsing {
    private val selects = mutableListOf<TreeNode>()

    /** Whether the parser is still parsing. After that, updates run when the change that queued them finishes. */
    var isParsing: Boolean = true
        private set

    fun add(select: TreeNode) {
        selects += select
    }

    /** Must be called once the parser has parsed all of its input. */
    fun run() {
        isParsing = false
        for (select in selects) select.performPendingSelectedcontentUpdate()
        selects.clear()
    }
}
