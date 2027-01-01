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

import com.theakram.helium.util.parseNonNegativeInteger

internal fun TreeNode.isHtmlElement(localName: String): Boolean =
    type == NodeType.ELEMENT && namespace == Namespaces.HTML && this.localName == localName

private fun TreeNode.contentAttributeValue(localName: String): String? =
    attributeList.firstOrNull { it.namespace == null && it.localName == localName }?.value

internal fun TreeNode.hasContentAttribute(localName: String): Boolean =
    attributeList.any { it.namespace == null && it.localName == localName }

/** Whether this is an HTML element whose descendants are left out of a select's list of options. */
private fun TreeNode.endsListOfOptionsSearch(): Boolean =
    type == NodeType.ELEMENT && namespace == Namespaces.HTML &&
        (localName == "select" || localName == "hr" || localName == "option" || localName == "datalist" ||
            localName == "selectedcontent")

/**
 * Calls [action] with each option element in this select element's list of options, in tree order.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-select-option-list
 */
internal inline fun TreeNode.forEachInListOfOptions(action: (TreeNode) -> Unit) {
    // The nodes whose children are being gone through, each with the index of its next child and whether it is or is
    // in an optgroup, whose optgroup descendants' descendants are skipped. Going through children one at a time,
    // instead of putting them all on a stack first, lets a caller that returns at the first option it wants skip the
    // rest of a long list.
    val parents = ArrayList<TreeNode>()
    val nextIndices = ArrayList<Int>()
    val parentsInOptgroup = ArrayList<Boolean>()
    parents.add(this)
    nextIndices.add(0)
    parentsInOptgroup.add(false)
    while (parents.isNotEmpty()) {
        val level = parents.lastIndex
        val parent = parents[level]
        val index = nextIndices[level]
        if (index >= parent.childList.size) {
            parents.removeAt(level)
            nextIndices.removeAt(level)
            parentsInOptgroup.removeAt(level)
            continue
        }
        nextIndices[level] = index + 1
        val node = parent.childList[index]
        if (node.isHtmlElement("option")) action(node)
        val inOptgroup = parentsInOptgroup[level]
        val isOptgroup = node.isHtmlElement("optgroup")
        if (node.endsListOfOptionsSearch() || (isOptgroup && inOptgroup) || node.childList.isEmpty()) continue
        parents.add(node)
        nextIndices.add(0)
        parentsInOptgroup.add(inOptgroup || isOptgroup)
    }
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-option-disabled
 */
private fun TreeNode.isDisabledOption(): Boolean {
    if (hasContentAttribute("disabled")) return true
    var ancestor = parent
    while (ancestor != null) {
        if (ancestor.isHtmlElement("select") || ancestor.isHtmlElement("hr") || ancestor.isHtmlElement("datalist") ||
            ancestor.isHtmlElement("option")
        ) {
            return false
        }
        if (ancestor.isHtmlElement("optgroup")) return ancestor.hasContentAttribute("disabled")
        ancestor = ancestor.parent
    }
    return false
}

/**
 * Whether this select element's display size is 1: its size attribute's value, if it parses as a non-negative
 * integer, and otherwise 4 if it has a multiple attribute and 1 if not.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-select-size
 */
private fun TreeNode.hasDisplaySizeOne(): Boolean {
    val size = contentAttributeValue("size")?.let(::parseNonNegativeInteger)
    return if (size != null) size == 1 else !hasContentAttribute("multiple")
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#option-element-nearest-ancestor-select
 */
internal fun TreeNode.nearestAncestorSelect(): TreeNode? {
    // Step 1:
    var ancestorOptgroup: TreeNode? = null

    // Step 2:
    var ancestor = parent
    while (ancestor != null) {
        if (ancestor.isHtmlElement("datalist") || ancestor.isHtmlElement("hr") || ancestor.isHtmlElement("option") ||
            ancestor.isHtmlElement("selectedcontent")
        ) {
            return null
        }
        if (ancestor.isHtmlElement("optgroup")) {
            if (ancestorOptgroup != null) return null
            ancestorOptgroup = ancestor
        }
        if (ancestor.isHtmlElement("select")) return ancestor
        ancestor = ancestor.parent
    }

    // Step 3:
    return null
}

/**
 * Runs the selectedness setting algorithm for this select element, returning whether it changed the selectedness of
 * any option.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#selectedness-setting-algorithm
 */
internal fun TreeNode.runSelectednessSettingAlgorithm(): Boolean {
    // Step 1:
    if (hasContentAttribute("multiple")) return false

    // Steps 2-4:
    var hasChanged = false
    var firstEnabledOption: TreeNode? = null
    var lastSelectedOption: TreeNode? = null

    // Step 5:
    forEachInListOfOptions { option ->
        if (option.selectedness) {
            lastSelectedOption?.let {
                it.selectedness = false
                hasChanged = true
            }
            lastSelectedOption = option
        }
        if (firstEnabledOption == null && !option.isDisabledOption()) firstEnabledOption = option
    }

    // Step 6:
    val first = firstEnabledOption
    if (lastSelectedOption == null && first != null && hasDisplaySizeOne()) {
        first.selectedness = true
        lastSelectedOption = first
        hasChanged = true
    }

    selectState.selectedOptionAfterLastRun = lastSelectedOption
    selectState.hasRunSelectednessSettingAlgorithm = true

    // Step 7:
    return hasChanged
}

/**
 * Whether the option the selectedness setting algorithm left selected the last time it ran for this select element,
 * [SelectState.selectedOptionAfterLastRun], can stand in for going through its list of options.
 *
 * After the algorithm runs, at most one option in the list is selected, that one, and if none is and the display
 * size is 1, none is enabled. That still holds when the next run starts: every change to an option's selectedness or
 * to whether it is enabled, and to the display size, runs the algorithm, and so does every option joining or leaving
 * the list, which the shortcuts below handle by comparing the option with the one left selected. The insertion steps
 * run for an inserted subtree's options in tree order, so the options that join the list with an option and haven't
 * been compared yet all come after it, and an option that a run for an earlier one already went through is left as
 * that run left it.
 */
private fun TreeNode.canUseSelectedOptionAfterLastRun(): Boolean {
    if (!selectState.hasRunSelectednessSettingAlgorithm) return false
    // The option left selected may have left the list in the same removal, before its removing steps ran
    val selected = selectState.selectedOptionAfterLastRun
    return selected == null || isAncestorOf(selected)
}

/**
 * Runs the selectedness setting algorithm for this select element after [option] joined its list of options, as one
 * of the options in [inserted], the node whose insertion runs the steps.
 */
private fun TreeNode.runSelectednessSettingAlgorithmAfterInserting(option: TreeNode, inserted: TreeNode): Boolean {
    if (hasContentAttribute("multiple")) return false
    if (!canUseSelectedOptionAfterLastRun()) return runSelectednessSettingAlgorithm()
    val selected = selectState.selectedOptionAfterLastRun
    return when {
        // An earlier option inserted with it already ran the whole algorithm, which left this one selected
        option === selected -> false

        // Of two selected options, the one later in tree order stays selected
        option.selectedness && selected == null -> {
            selectState.selectedOptionAfterLastRun = option
            false
        }

        option.selectedness -> {
            // An option left selected that was inserted with this one had its steps run first, so it comes before
            val optionIsLater = option.isLastInListOfOptionsOf(this) ||
                inserted.isInclusiveAncestorWithin(selected!!, this) ||
                compareTreeOrder(option, selected, within = this) > 0
            if (optionIsLater) {
                selected!!.selectedness = false
                selectState.selectedOptionAfterLastRun = option
            } else {
                option.selectedness = false
            }
            true
        }

        // With no option selected and none enabled, an enabled option is the first enabled option
        selected == null && hasDisplaySizeOne() && !option.isDisabledOption() -> {
            option.selectedness = true
            selectState.selectedOptionAfterLastRun = option
            true
        }

        else -> false
    }
}

/**
 * Runs the selectedness setting algorithm for this select element after [option] left its list of options. Unless it
 * was the selected option, the one selected stays selected, and if none was, none is enabled still. If it was, no
 * option in the list is selected any more, so the algorithm selects the first enabled one if the display size is 1.
 */
private fun TreeNode.runSelectednessSettingAlgorithmAfterRemoving(option: TreeNode): Boolean {
    if (hasContentAttribute("multiple")) return false
    if (selectState.hasRunSelectednessSettingAlgorithm && option === selectState.selectedOptionAfterLastRun) {
        selectState.selectedOptionAfterLastRun = null
        if (!hasDisplaySizeOne()) return false
        forEachInListOfOptions { listed ->
            if (!listed.isDisabledOption()) {
                listed.selectedness = true
                selectState.selectedOptionAfterLastRun = listed
                return true
            }
        }
        return false
    }
    if (!canUseSelectedOptionAfterLastRun()) return runSelectednessSettingAlgorithm()
    return false
}

/** Whether nothing follows this node in [select] in tree order but its own descendants. */
private fun TreeNode.isLastInListOfOptionsOf(select: TreeNode): Boolean {
    var node = this
    while (node !== select) {
        val parent = node.parent ?: return false
        if (parent.childList.last() !== node) return false
        node = parent
    }
    return true
}

/** Whether this is [node] or an ancestor of it, looking no further up than [limit], an ancestor of [node]. */
private fun TreeNode.isInclusiveAncestorWithin(node: TreeNode, limit: TreeNode): Boolean {
    var current: TreeNode? = node
    while (current != null && current !== limit) {
        if (current === this) return true
        current = current.parent
    }
    return this === limit
}

internal fun TreeNode.isAncestorOf(node: TreeNode): Boolean {
    var ancestor = node.parent
    while (ancestor != null) {
        if (ancestor === this) return true
        ancestor = ancestor.parent
    }
    return false
}

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#reset-a-select's-selectedness
 */
internal fun TreeNode.resetSelectedness(hasChanged: Boolean) {
    // Step 1:
    val changed = runSelectednessSettingAlgorithm() || hasChanged

    // Step 2:
    if (!changed) return

    // Step 3:
    updateDescendantSelectedcontents()
}

/**
 * Updates this option element's cached nearest ancestor select element, and returns the select elements whose
 * selectedcontent elements need updating.
 *
 * [inserted] is the node whose insertion runs the steps, if it is an insertion.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#update-an-option's-nearest-ancestor-select
 */
internal fun TreeNode.updateNearestAncestorSelect(inserted: TreeNode? = null): List<TreeNode> {
    // Steps 1-3:
    val oldSelect = cachedNearestAncestorSelect
    val newSelect = nearestAncestorSelect()
    cachedNearestAncestorSelect = newSelect

    // Step 4:
    if (oldSelect === newSelect) return emptyList()

    // Steps 5-6:
    val result = mutableListOf<TreeNode>()
    for (select in listOf(oldSelect, newSelect)) {
        if (select == null) continue
        select.selectState.optionsVersion = null
        val hasChanged =
            if (select === newSelect && inserted != null) select.runSelectednessSettingAlgorithmAfterInserting(this, inserted)
            else if (select === newSelect) select.runSelectednessSettingAlgorithm()
            else select.runSelectednessSettingAlgorithmAfterRemoving(this)
        if (selectedness || hasChanged || select.hasContentAttribute("multiple")) result += select
    }

    // Step 7:
    return result
}

/**
 * Marks [inserted] and its ancestors as possibly containing an option or selectedcontent element if it is one or
 * contains one.
 */
private fun markMayContainSelectParts(inserted: TreeNode) {
    if (inserted.isHtmlElement("option")) inserted.mayContainOption = true
    if (inserted.isHtmlElement("selectedcontent")) inserted.mayContainSelectedcontent = true
    var ancestor = inserted.parent
    while (ancestor != null &&
        ((inserted.mayContainOption && !ancestor.mayContainOption) ||
            (inserted.mayContainSelectedcontent && !ancestor.mayContainSelectedcontent))
    ) {
        if (inserted.mayContainOption) ancestor.mayContainOption = true
        if (inserted.mayContainSelectedcontent) ancestor.mayContainSelectedcontent = true
        ancestor = ancestor.parent
    }
}

/**
 * Calls [action] with this node and each of its descendants in tree order, skipping the subtrees for which [mayContain]
 * is false.
 */
internal inline fun TreeNode.forEachInclusiveDescendantIn(
    mayContain: (TreeNode) -> Boolean,
    action: (TreeNode) -> Unit
) {
    if (!mayContain(this)) return
    val pending = ArrayDeque<TreeNode>()
    pending.addLast(this)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        action(node)
        for (index in node.childList.indices.reversed()) {
            val child = node.childList[index]
            if (mayContain(child)) pending.addLast(child)
        }
    }
}

internal fun TreeNode.mayContainSelectPart(): Boolean =
    mayContainOption || mayContainSelectedcontent || isHtmlElement("option") || isHtmlElement("selectedcontent")

/**
 * The insertion steps of the option and selectedcontent elements among [inserted] and its descendants, run in tree
 * order. Adds those elements to [staticNodeList], for [runSelectPostConnectionSteps] once every node of the insertion
 * is in the tree, whose root is [root]. That is null only if [inserted] has no such element.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-insert
 */
internal fun selectNodeInserted(inserted: TreeNode, root: TreeNode?, staticNodeList: MutableList<TreeNode>) {
    markMayContainSelectParts(inserted)
    if (root == null || !inserted.mayContainSelectPart()) return
    inserted.forEachInclusiveDescendantIn({ it.mayContainSelectPart() }) { node ->
        if (node.isHtmlElement("option")) {
            node.optionInsertionSteps(inserted, root)
            staticNodeList += node
        } else if (node.isHtmlElement("selectedcontent")) {
            node.selectedcontentInsertionSteps(root)
            staticNodeList += node
        }
    }
}

/**
 * The option element's insertion steps, given [inserted], the node whose insertion runs them, and the [root] of the
 * tree it is in now.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-option-element
 */
private fun TreeNode.optionInsertionSteps(inserted: TreeNode, root: TreeNode) {
    // Step 1:
    val selects = updateNearestAncestorSelect(inserted)

    // Step 2:
    if (root.type != NodeType.DOCUMENT) return

    // Step 3:
    for (select in selects) select.queueSelectedcontentUpdate(root)
}

/**
 * The option element's post-connection steps.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-option-element
 */
private fun TreeNode.optionPostConnectionSteps() {
    // Step 1:
    val select = cachedNearestAncestorSelect

    // Step 2:
    if (select == null || !select.selectState.hasPendingSelectedcontentUpdate ||
        select.hasContentAttribute("multiple")
    ) {
        return
    }

    // Step 3:
    select.updateDescendantSelectedcontents()
}

/**
 * The post-connection steps, which can change the tree: "For each node of staticNodeList, if node is connected, then
 * run the post-connection steps with node."
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-insert
 */
internal fun runSelectPostConnectionSteps(staticNodeList: List<TreeNode>) {
    for (node in staticNodeList) {
        // Those of an option without a select do nothing. A selectedcontent element can have many, however deep it is.
        val isOption = node.isHtmlElement("option")
        if (isOption && node.cachedNearestAncestorSelect == null) continue
        if (node.root.type != NodeType.DOCUMENT) continue
        if (isOption) node.optionPostConnectionSteps() else node.selectedcontentPostConnectionSteps()
    }
}

/**
 * The removing steps of the option and selectedcontent elements among [removed] and its descendants, run in tree order.
 * [oldRoot] is the root of the tree [removed] was in.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-node-remove
 */
internal fun selectNodeRemoved(removed: TreeNode, oldRoot: TreeNode) {
    removed.forEachInclusiveDescendantIn({ it.mayContainSelectPart() }) { node ->
        if (node.isHtmlElement("option")) {
            for (select in node.updateNearestAncestorSelect()) select.queueSelectedcontentUpdate(oldRoot)
        } else if (node.isHtmlElement("selectedcontent")) {
            node.recalculateSelectedcontentDisabledness()
        }
    }
}

/** Runs the selectedcontent updates queued on this tree root, as the microtasks the spec queues would run. */
internal fun TreeNode.runQueuedSelectedcontentUpdates() {
    val queue = queuedSelectedcontentUpdates ?: return
    queuedSelectedcontentUpdates = null
    for (select in queue) select.performPendingSelectedcontentUpdate()
}

/**
 * The steps the option, optgroup and select elements run when one of their attributes is added, changed or removed.
 * [oldValue] and [newValue] are null when the attribute is absent.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#the-option-element
 */
internal fun TreeNode.selectednessAttributeChanged(
    namespace: String?,
    localName: String,
    oldValue: String?,
    newValue: String?
) {
    if (namespace != null || type != NodeType.ELEMENT || this.namespace != Namespaces.HTML) return
    val addedOrRemoved = (oldValue == null) != (newValue == null)
    when (this.localName) {
        "option" -> when (localName) {
            // The option element's attribute change steps, steps 1-3:
            "selected" -> if (addedOrRemoved) {
                var hasChanged = false
                // Step 4:
                if (!dirtiness) {
                    if (newValue != null && !selectedness) {
                        selectedness = true
                        hasChanged = true
                    }
                    if (newValue == null && selectedness) {
                        selectedness = false
                        hasChanged = true
                    }
                }
                // Steps 5-7:
                cachedNearestAncestorSelect?.resetSelectedness(hasChanged)
            }

            // The same steps, in which hasChanged stays false
            "disabled" -> if (addedOrRemoved) cachedNearestAncestorSelect?.resetSelectedness(false)
        }

        // The optgroup element's attribute change steps, steps 1-4:
        "optgroup" -> if (localName == "disabled" && addedOrRemoved) {
            nearestAncestorSelect()?.resetSelectedness(false)
        }

        "select" -> when (localName) {
            // The select element's attribute change steps, step 1:
            "size" -> resetSelectedness(false)

            // Step 2:
            "multiple" -> if (addedOrRemoved) {
                // Step 3:
                if (newValue == null) {
                    var foundSelected = false
                    forEachInListOfOptions { option ->
                        if (option.selectedness) {
                            if (foundSelected) option.selectedness = false
                            foundSelected = true
                        }
                    }
                }
                // Step 4:
                resetSelectedness(true)
                // Step 5:
                if (oldValue == null) cloneOptionsIntoDescendantSelectedcontents()
            }
        }
    }
}
