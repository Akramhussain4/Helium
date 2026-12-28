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
 * The first option in this select element's list of options whose selectedness is true, or null. Without a multiple
 * attribute, at most one option is selected after the selectedness setting algorithm runs, and every change to which
 * one runs it, so the option it left selected is that option without going through the list.
 */
internal fun TreeNode.firstSelectedOption(): TreeNode? {
    // A select that has never had an option among its descendants has none in its list
    if (!mayContainOption) return null
    if (selectState.hasRunSelectednessSettingAlgorithm && !hasContentAttribute("multiple")) {
        return selectState.selectedOptionAfterLastRun
    }
    forEachInListOfOptions { if (it.selectedness) return it }
    return null
}

/**
 * This select element's descendants that are selectedcontent elements whose disabled is false, in tree order. The list
 * is kept, which spares going through the select's descendants each time its selected option changes. Recalculating an
 * element's disabledness, which inserting and removing it or an ancestor does, adds it to the list or drops the list.
 */
private fun TreeNode.descendantEnabledSelectedcontents(): List<TreeNode> {
    selectState.selectedcontentsInTreeOrder?.let { return it }
    val list = mutableListOf<TreeNode>()
    val pending = arrayListOf(this)
    while (pending.isNotEmpty()) {
        val node = pending.removeAt(pending.lastIndex)
        if (node !== this) {
            if (node.isHtmlElement("selectedcontent") && !node.selectedcontentDisabled) list += node
            // Every selectedcontent element in one of these is disabled
            if (node.isHtmlElement("selectedcontent") || node.isHtmlElement("option") || node.isHtmlElement("select")) continue
        }
        for (index in node.children.indices.reversed()) {
            val child = node.children[index]
            if (child.mayContainSelectedcontent) pending += child
        }
    }
    selectState.selectedcontentsInTreeOrder = list
    return list
}

private fun TreeNode.hasSelectedcontentDescendant(): Boolean {
    val pending = arrayListOf(this)
    while (pending.isNotEmpty()) {
        for (child in pending.removeAt(pending.lastIndex).children) {
            if (child.isHtmlElement("selectedcontent")) return true
            if (child.mayContainSelectedcontent) pending += child
        }
    }
    return false
}

/** Adds [selectedcontent], a new one in this select element, to the list of them if it is the last, or drops the list. */
private fun TreeNode.addToSelectedcontentsInTreeOrder(selectedcontent: TreeNode) {
    val list = selectState.selectedcontentsInTreeOrder ?: return
    if (list.isEmpty() || compareTreeOrder(selectedcontent, list.last(), within = this) > 0) {
        list += selectedcontent
    } else {
        selectState.selectedcontentsInTreeOrder = null
    }
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#update-a-select's-descendant-selectedcontent-elements
 */
internal fun TreeNode.updateDescendantSelectedcontents() {
    // Step 2. Helium doesn't clone the options of a select with a multiple attribute.
    if (hasContentAttribute("multiple")) return

    // Step 1:
    val descendantSelectedcontents = descendantEnabledSelectedcontents()

    // Step 3:
    selectState.hasPendingSelectedcontentUpdate = false

    // Step 4:
    for (selectedcontent in descendantSelectedcontents) updateSelectedcontent(selectedcontent)
}

/**
 * Queues an update of this select element's selectedcontent elements on [root], the root of the tree that is being
 * changed, to run when the outermost insertion or removal in it finishes.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#queue-an-update-of-a-select's-descendant-selectedcontent-elements
 */
internal fun TreeNode.queueSelectedcontentUpdate(root: TreeNode) {
    // Step 1. Helium doesn't clone the options of a select with a multiple attribute, whether it is open or not.
    if (hasContentAttribute("multiple")) return

    // Step 2. In a Document it doesn't matter if the last selectedcontent element has just left: one that joins queues
    // an update itself.
    if (selectState.hasPendingSelectedcontentUpdate || !mayContainSelectedcontent) return
    if (root.type != NodeType.DOCUMENT && !hasSelectedcontentDescendant()) return

    // Step 3:
    selectState.hasPendingSelectedcontentUpdate = true

    // Step 4:
    val queue = root.queuedSelectedcontentUpdates
        ?: mutableListOf<TreeNode>().also { root.queuedSelectedcontentUpdates = it }
    queue += this
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#perform-a-select's-pending-selectedcontent-update
 */
internal fun TreeNode.performPendingSelectedcontentUpdate() {
    // Step 1:
    if (!selectState.hasPendingSelectedcontentUpdate) return

    // Step 2: N/A. A select with a multiple attribute has no pending update here.
    // Step 3:
    updateDescendantSelectedcontents()
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#update-a-selectedcontent
 */
private fun TreeNode.updateSelectedcontent(selectedcontent: TreeNode) {
    // Step 1:
    if (selectedcontent.selectedcontentDisabled) return

    // Step 2:
    val option = firstSelectedOption()

    // Step 3:
    if (option == null) return clearSelectedcontent(selectedcontent)

    // Step 4, unless it would replace a copy with an equal one. Without that check, inserting many selectedcontent
    // elements, each of which updates all of them, would take cubic time even if the option never changes. The only
    // difference is that the nodes stay.
    if (option.contentsVersion != null && selectedcontent.contentsVersion === option.contentsVersion) return
    cloneOptionIntoSelectedcontent(option, selectedcontent)
    if (option.contentsVersion == null) option.trackContents(Any())
    selectedcontent.trackContents(option.contentsVersion)
}

/** Sets this element's [TreeNode.contentsVersion] to [version], until the contents change. */
private fun TreeNode.trackContents(version: Any?) {
    val pending = arrayListOf(this)
    while (pending.isNotEmpty()) {
        val node = pending.removeAt(pending.lastIndex)
        node.isInTrackedContents = true
        for (index in node.children.indices) {
            val child = node.children[index]
            child.isInTrackedContents = true
            if (child.children.isNotEmpty() || child.templateContent != null) pending += child
        }
        node.templateContent?.let { pending += it }
    }
    contentsVersion = version
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#is-excluded-from-a-selectedcontent
 */
private fun TreeNode.isExcludedFromSelectedcontent(): Boolean = when {
    type != NodeType.ELEMENT -> false
    namespace == Namespaces.HTML ->
        localName == "script" || localName == "frame" || localName == "iframe" || localName == "embed" ||
            localName == "object"

    else -> namespace == Namespaces.SVG && localName == "script"
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#clone-an-option-into-a-selectedcontent
 */
private fun cloneOptionIntoSelectedcontent(option: TreeNode, selectedcontent: TreeNode) {
    // Steps 1-2, with the steps to clone an option's children:
    val clones = option.children.filterNot { it.isExcludedFromSelectedcontent() }.map {
        it.cloneNode(
            subtree = true,
            limit = option.nodeLimit,
            excludeDescendant = { node -> node.isExcludedFromSelectedcontent() }
        )
    }

    // Step 3:
    selectedcontent.replaceAllChildren(clones)
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#clear-a-selectedcontent
 */
private fun clearSelectedcontent(selectedcontent: TreeNode) {
    selectedcontent.replaceAllChildren(emptyList())
}

/**
 * Removes this node's children and appends [nodes] in their place. Unlike the DOM's "replace all", which inserts a
 * document fragment's children all at once, each node is inserted on its own.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-replace-all
 */
private fun TreeNode.replaceAllChildren(nodes: List<TreeNode>) {
    while (children.isNotEmpty()) removeChild(children.last())
    for (node in nodes) appendChild(node)
}

/**
 * Sets this selectedcontent element's disabled to whether it is in an option, in another selectedcontent element or in
 * more than one select element, and returns its nearest select ancestor.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#recalculate-a-selectedcontent-element's-disabledness
 */
internal fun TreeNode.recalculateSelectedcontentDisabledness(): TreeNode? {
    val oldSelect = cachedNearestAncestorSelect
    val wasDisabled = selectedcontentDisabled

    // Steps 1-2:
    var nearestSelectAncestor: TreeNode? = null
    selectedcontentDisabled = false

    // Step 3:
    var ancestor = parent
    while (ancestor != null) {
        if (ancestor.isHtmlElement("select")) {
            if (nearestSelectAncestor != null) {
                selectedcontentDisabled = true
                break
            }
            nearestSelectAncestor = ancestor
        } else if (ancestor.isHtmlElement("option") || ancestor.isHtmlElement("selectedcontent")) {
            selectedcontentDisabled = true
            break
        }
        ancestor = ancestor.parent
    }

    // Keep the select elements' lists of enabled selectedcontent elements up to date
    if (selectedcontentDisabled != wasDisabled || nearestSelectAncestor !== oldSelect) {
        if (!wasDisabled) oldSelect?.selectState?.selectedcontentsInTreeOrder = null
        if (!selectedcontentDisabled) nearestSelectAncestor?.addToSelectedcontentsInTreeOrder(this)
    }

    // Step 4:
    cachedNearestAncestorSelect = nearestSelectAncestor

    // Step 5:
    return nearestSelectAncestor
}

/**
 * The selectedcontent element's insertion steps, given the [root] of the tree it is in now.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-selectedcontent-element
 */
internal fun TreeNode.selectedcontentInsertionSteps(root: TreeNode) {
    // Step 1:
    val select = recalculateSelectedcontentDisabledness()

    // Step 2:
    if (root.type != NodeType.DOCUMENT) return

    // Step 3:
    if (selectedcontentDisabled || select == null) return

    // Step 4:
    select.queueSelectedcontentUpdate(root)
}

/**
 * The selectedcontent element's post-connection steps.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-selectedcontent-element
 */
internal fun TreeNode.selectedcontentPostConnectionSteps() {
    // Step 1:
    val select = cachedNearestAncestorSelect

    // Step 2:
    if (select == null) return

    // Step 3:
    select.performPendingSelectedcontentUpdate()
}

/**
 * The option element's children parsed steps, which run when the parser takes this option off the stack of open
 * elements.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-option-element
 */
internal fun TreeNode.updateDescendantSelectedcontentsForOption() {
    // Step 1:
    val select = cachedNearestAncestorSelect

    // Step 2:
    if (select == null || !selectedness) return

    // Step 3:
    select.updateDescendantSelectedcontents()
}
