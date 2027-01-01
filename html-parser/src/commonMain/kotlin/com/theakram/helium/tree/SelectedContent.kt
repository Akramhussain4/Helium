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
        for (index in node.childList.indices.reversed()) {
            val child = node.childList[index]
            if (child.mayContainSelectedcontent) pending += child
        }
    }
    selectState.selectedcontentsInTreeOrder = list
    return list
}

private fun TreeNode.hasSelectedcontentDescendant(): Boolean {
    val pending = arrayListOf(this)
    while (pending.isNotEmpty()) {
        for (child in pending.removeAt(pending.lastIndex).childList) {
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
    // Step 1:
    val descendantSelectedcontents = descendantEnabledSelectedcontents()

    // Step 2:
    if (hasContentAttribute("multiple")) {
        for (selectedcontent in descendantSelectedcontents) updateSelectednessOfClonedOptions(selectedcontent)
        return
    }

    // Step 3:
    selectState.hasPendingSelectedcontentUpdate = false

    // Step 4:
    for (selectedcontent in descendantSelectedcontents) updateSelectedcontent(selectedcontent)
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#clone-a-select's-options-into-its-descendant-selectedcontent-elements
 */
internal fun TreeNode.cloneOptionsIntoDescendantSelectedcontents() {
    // Step 1:
    selectState.hasPendingSelectedcontentUpdate = false

    // Step 2:
    if (selectState.isOpen) return

    // Step 3:
    val descendantSelectedcontents = descendantEnabledSelectedcontents()
    if (descendantSelectedcontents.isEmpty()) return

    // Step 4, unless it would replace the copies with equal ones, as when updating a selectedcontent element does
    val version = selectState.optionsVersion
    val outdated =
        if (version == null) descendantSelectedcontents
        else descendantSelectedcontents.filter { it.contentsVersion !== version }
    if (outdated.isEmpty()) return
    val options = buildList { forEachInListOfOptions { add(it) } }
    val newVersion = version ?: Any()
    var unchanged: UnchangedCopies? = null
    for (selectedcontent in outdated) {
        // Those with the same version have the same copies, so many of them don't take a look at each copy in each
        val oldVersion = selectedcontent.contentsVersion
        if (unchanged == null || oldVersion == null || unchanged.version !== oldVersion) {
            unchanged = findUnchangedCopies(options, selectedcontent)
        }
        cloneOptionsIntoSelectedcontent(options, selectedcontent, unchanged)
        // The copies in it are tracked already
        selectedcontent.isInTrackedContents = true
        selectedcontent.contentsVersion = newVersion
    }
    selectState.optionsVersion = newVersion
}

/**
 * Queues an update of this select element's selectedcontent elements on [root], the root of the tree that is being
 * changed, to run when the outermost insertion or removal in it finishes. While a parser is changing it, those of a
 * select element with a multiple attribute wait until the parser finishes instead.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#queue-an-update-of-a-select's-descendant-selectedcontent-elements
 */
internal fun TreeNode.queueSelectedcontentUpdate(root: TreeNode) {
    // Step 1:
    val isMultiple = hasContentAttribute("multiple")
    if (isMultiple && selectState.isOpen) return

    // Step 2. In a Document it doesn't matter if the last selectedcontent element has just left: one that joins queues
    // an update itself.
    if (selectState.hasPendingSelectedcontentUpdate || !mayContainSelectedcontent) return
    if (root.type != NodeType.DOCUMENT && !hasSelectedcontentDescendant()) return

    // Step 3:
    selectState.hasPendingSelectedcontentUpdate = true

    // Step 4:
    val updatesAfterParsing = selectState.updatesAfterParsing
    if (isMultiple && updatesAfterParsing != null && updatesAfterParsing.isParsing) {
        updatesAfterParsing.add(this)
        return
    }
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

    // Step 2:
    if (hasContentAttribute("multiple")) return cloneOptionsIntoDescendantSelectedcontents()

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
        for (index in node.childList.indices) {
            val child = node.childList[index]
            child.isInTrackedContents = true
            if (child.childList.isNotEmpty() || child.templateContent != null) pending += child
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
    val clones = option.childList.filterNot { it.isExcludedFromSelectedcontent() }.map {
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
 * How many of the first and of the last copies in a selectedcontent element whose [TreeNode.contentsVersion] was [version]
 * are the same as new copies of the select element's first and last options would be.
 */
private class UnchangedCopies(val version: Any?, val first: Int, val last: Int)

/** Finds the copies in [selectedcontent] that can stay, and updates their selectedness. */
private fun findUnchangedCopies(options: List<TreeNode>, selectedcontent: TreeNode): UnchangedCopies {
    val copies = selectedcontent.children
    fun isUnchanged(copy: TreeNode, option: TreeNode): Boolean {
        if (!copy.isUnchangedCopyOf(option)) return false
        copy.selectedness = option.selectedness
        return true
    }

    val size = minOf(options.size, copies.size)
    var first = 0
    while (first < size && isUnchanged(copies[first], options[first])) first++
    var last = 0
    while (last < size - first && isUnchanged(copies[copies.lastIndex - last], options[options.lastIndex - last])) last++
    return UnchangedCopies(selectedcontent.contentsVersion, first, last)
}

/**
 * Makes copies of [options], the select element's list of options, the children of [selectedcontent]. Those that are
 * [unchanged] stay, so that adding or removing many options, one at a time, doesn't copy all of them each time.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#clone-multiple-options-into-a-selectedcontent
 */
private fun cloneOptionsIntoSelectedcontent(
    options: List<TreeNode>,
    selectedcontent: TreeNode,
    unchanged: UnchangedCopies
) {
    // Step 1:
    val documentFragment = TreeNode.createDocumentFragment()

    // Step 2:
    for (index in unchanged.first until options.size - unchanged.last) {
        val option = options[index]
        // Steps 2.1 and 2.4:
        val optionClone = option.cloneNode(
            subtree = true,
            limit = option.nodeLimit,
            excludeDescendant = { node -> node.isExcludedFromSelectedcontent() }
        )
        // Step 2.2:
        optionClone.sourceOption = option
        // Step 2.3:
        optionClone.selectedness = option.selectedness
        // Step 2.5:
        documentFragment.appendChild(optionClone)

        if (option.contentsVersion == null) option.trackContents(Any())
        optionClone.trackContents(option.contentsVersion)
    }

    // Step 3:
    val copies = selectedcontent.children
    while (copies.size > unchanged.first + unchanged.last) {
        selectedcontent.removeChild(copies[copies.lastIndex - unchanged.last])
    }
    selectedcontent.insertBefore(documentFragment, copies.getOrNull(unchanged.first))
}

/** Whether this is a copy of [option] that neither has changed since, except for the selectedness of [option]. */
private fun TreeNode.isUnchangedCopyOf(option: TreeNode): Boolean =
    sourceOption === option && contentsVersion != null && contentsVersion === option.contentsVersion

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#update-the-selectedness-of-a-selectedcontent's-cloned-options
 */
private fun updateSelectednessOfClonedOptions(selectedcontent: TreeNode) {
    for (child in selectedcontent.childList) {
        // Step 1.1. Only an option element has a source option.
        val sourceOption = child.sourceOption ?: continue
        // Step 1.2:
        child.selectedness = sourceOption.selectedness
    }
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
    while (childList.isNotEmpty()) removeChild(childList.last())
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
        if (!wasDisabled && oldSelect != null) {
            oldSelect.selectState.selectedcontentsInTreeOrder = null
            // From now on, its copies don't follow the selectedness of the options any more
            if (oldSelect.hasContentAttribute("multiple")) contentsVersion = null
        }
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
    if (select == null || select.hasContentAttribute("multiple") || !selectedness) return

    // Step 3:
    select.updateDescendantSelectedcontents()
}

/**
 * The select element's children parsed steps, which run when the parser takes this select off the stack of open
 * elements.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-select-element
 */
internal fun TreeNode.selectChildrenParsedSteps() {
    if (hasContentAttribute("multiple")) cloneOptionsIntoDescendantSelectedcontents()
}
