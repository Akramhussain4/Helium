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
 * Spec: https://html.spec.whatwg.org/multipage/forms.html#form-associated-element
 */
private val FORM_ASSOCIATED_ELEMENTS =
    setOf("button", "fieldset", "input", "object", "output", "select", "textarea", "img")

/**
 * Spec: https://html.spec.whatwg.org/multipage/forms.html#category-listed
 */
private val LISTED_ELEMENTS = setOf("button", "fieldset", "input", "object", "output", "select", "textarea")

internal val TreeNode.isFormAssociated: Boolean
    get() = type == NodeType.ELEMENT && namespace == Namespaces.HTML && localName in FORM_ASSOCIATED_ELEMENTS

internal val TreeNode.isListed: Boolean
    get() = type == NodeType.ELEMENT && namespace == Namespaces.HTML && localName in LISTED_ELEMENTS

/** The value of the form content attribute, or null if it is not present. */
internal val TreeNode.formContentAttributeValue: String?
    get() = attributes.firstOrNull { it.namespace == null && it.localName == "form" }?.value

private fun TreeNode.isHtmlForm(): Boolean =
    type == NodeType.ELEMENT && namespace == Namespaces.HTML && localName == "form"

/**
 * The element's ID: the value of its id attribute, if it has one that is not empty.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-id
 */
private val TreeNode.id: String?
    get() = if (type != NodeType.ELEMENT) null else
        attributes.firstOrNull { it.namespace == null && it.localName == "id" }?.value?.ifEmpty { null }

/**
 * Compares [a] and [b] by tree order: negative if [a] comes first. They must be in the same tree, and if [within] is
 * given, both inclusive descendants of it, which spares going up from it to the root.
 *
 * Spec: https://dom.spec.whatwg.org/#concept-tree-order
 */
internal fun compareTreeOrder(a: TreeNode, b: TreeNode, within: TreeNode? = null): Int {
    if (a === b) return 0
    // Go up from both to the siblings that hold them. Most compared nodes are siblings, so check that first
    var aChild = a
    var bChild = b
    if (a.parent == null || a.parent !== b.parent) {
        var aDepth = a.depth(within)
        var bDepth = b.depth(within)
        while (aDepth > bDepth) {
            aChild = aChild.parent!!
            aDepth--
        }
        while (bDepth > aDepth) {
            bChild = bChild.parent!!
            bDepth--
        }
        // An ancestor comes before its descendants
        if (aChild === bChild) return if (aChild === a) -1 else 1
        while (aChild.parent !== bChild.parent) {
            aChild = aChild.parent!!
            bChild = bChild.parent!!
        }
    }
    // Look for the two siblings from both ends of their parent's children at once, which tells which comes first in
    // time proportional to how far the nearer of them is from an end, rather than to where they are
    val siblings = checkNotNull(aChild.parent) { "The nodes are not in the same tree" }.children
    var front = 0
    var back = siblings.lastIndex
    while (front <= back) {
        val first = siblings[front++]
        if (first === aChild) return -1
        if (first === bChild) return 1
        val last = siblings[back--]
        if (last === aChild) return 1
        if (last === bChild) return -1
    }
    throw IllegalStateException("Nodes are not siblings of their common ancestor's children")
}

/** How many ancestors this node has, up to and including [within] if it is given. */
private fun TreeNode.depth(within: TreeNode?): Int {
    var depth = 0
    var node = this
    while (node !== within) {
        node = node.parent ?: break
        depth++
    }
    return depth
}

/** Calls [action] with this node and each of its descendants, in tree order, without recursing. */
private inline fun TreeNode.forEachInclusiveDescendant(action: (TreeNode) -> Unit) {
    val pending = ArrayDeque<TreeNode>()
    pending.addLast(this)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        action(node)
        for (index in node.children.indices.reversed()) pending.addLast(node.children[index])
    }
}

/** This node and its descendants that have an ID, by their ID, each list in tree order. */
private fun TreeNode.inclusiveDescendantsById(): Map<String, List<TreeNode>> {
    // Most nodes the parser inserts have no children
    if (children.isEmpty()) return id?.let { mapOf(it to listOf(this)) }.orEmpty()
    val byId = LinkedHashMap<String, MutableList<TreeNode>>()
    forEachInclusiveDescendant { node -> node.id?.let { byId.getOrPut(it) { mutableListOf() }.add(node) } }
    return byId
}

/**
 * Calls [action] with each form-associated element among this node and its descendants, in tree order, skipping the
 * subtrees that have never held one.
 */
private inline fun TreeNode.forEachFormAssociatedInclusiveDescendant(action: (TreeNode) -> Unit) {
    if (!mayContainFormPart) return
    val pending = ArrayDeque<TreeNode>()
    pending.addLast(this)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        if (node.isFormAssociated) action(node)
        for (index in node.children.indices.reversed()) {
            val child = node.children[index]
            if (child.mayContainFormPart) pending.addLast(child)
        }
    }
}

/** Sets [TreeNode.mayContainFormPart] on this node and its ancestors. */
private fun TreeNode.setMayContainFormPart() {
    var node: TreeNode? = this
    while (node != null && !node.mayContainFormPart) {
        node.mayContainFormPart = true
        node = node.parent
    }
}

/**
 * The elements a form element owns because the parser associated them with it, other than its descendants, for example
 * those in the cells of a table that the form is an empty child of. Removing the form leaves them behind, and keeping
 * them here spares looking for them in the whole tree. An element is only here while its parser inserted flag is set.
 */
internal class ElementsOutsideForm {
    val elements = LinkedHashSet<TreeNode>()
}

/** Elements of a Document that have the same ID. */
private class ElementsWithId {
    private val elements = ArrayDeque<TreeNode>()

    // Most IDs are never looked up, so the elements are only put in tree order once this one is
    private var isInTreeOrder = false

    // Where elements were last added or removed. The parser moves elements one after the other, so the next change is
    // mostly there too, and looking there first spares going through all the elements for each
    private var lastChange = 0

    /**
     * Adds [added], which must be in the Document already, in tree order. None of the elements here may come between
     * them, which holds for those in a subtree that was just inserted, so finding where the first goes is enough.
     */
    fun addAll(added: List<TreeNode>) {
        lastChange = if (isInTreeOrder) indexInTreeOrder(added.first()) else elements.size
        elements.addAll(lastChange, added)
    }

    /** The index of the first element that comes after [element], or the number of elements. */
    private fun indexInTreeOrder(element: TreeNode): Int {
        // It is somewhere from low to high
        var low = 0
        var high = elements.size
        fun compareWith(index: Int) {
            if (index !in low until high) return
            if (compareTreeOrder(elements[index], element) < 0) low = index + 1 else high = index
        }
        // The element that was added last, or the two around the one that was removed last
        compareWith(lastChange)
        compareWith(lastChange - 1)
        compareWith(elements.lastIndex)
        while (low < high) compareWith((low + high) / 2)
        return low
    }

    fun removeAll(removed: List<TreeNode>) {
        for (element in removed) {
            val index = when (element) {
                elements.getOrNull(lastChange) -> lastChange
                elements.getOrNull(lastChange - 1) -> lastChange - 1
                else -> elements.indexOf(element)
            }
            if (index == -1) continue
            elements.removeAt(index)
            lastChange = index
        }
    }

    fun first(): TreeNode? {
        if (!isInTreeOrder) {
            elements.sortWith(::compareTreeOrder)
            isInTreeOrder = true
        }
        return elements.firstOrNull()
    }
}

/**
 * A Document's index of what resetting form owners looks up: its listed elements with a form attribute, by the
 * attribute's value, and, once a form attribute needs one, its elements by ID. A Document has one only after a listed
 * element with a form attribute was connected to it, so other documents pay nothing for it.
 */
internal class FormOwnerIndex(private val document: TreeNode) {
    private val formAttributeElements = HashMap<String, LinkedHashSet<TreeNode>>()
    private var elementsById: HashMap<String, ElementsWithId>? = null

    fun addFormAttributeElement(element: TreeNode, value: String) {
        formAttributeElements.getOrPut(value) { LinkedHashSet() }.add(element)
    }

    fun removeFormAttributeElement(element: TreeNode, value: String) {
        formAttributeElements[value]?.remove(element)
    }

    /** Adds [elements], which have the ID [id] and are all in one subtree that was inserted, in tree order. */
    fun addId(id: String, elements: List<TreeNode>) {
        elementsById?.getOrPut(id) { ElementsWithId() }?.addAll(elements)
    }

    fun removeId(id: String, elements: List<TreeNode>) {
        elementsById?.get(id)?.removeAll(elements)
    }

    /**
     * The form owner of the Document's listed elements whose form attribute is [id]: "the first element in element's
     * tree, in tree order, to have an ID that is identical to" it, if that is a form element.
     */
    fun formNamed(id: String): TreeNode? {
        val byId = elementsById ?: HashMap<String, ElementsWithId>().also { built ->
            for ((key, elements) in document.inclusiveDescendantsById()) {
                built[key] = ElementsWithId().also { it.addAll(elements) }
            }
            elementsById = built
        }
        return byId[id]?.first()?.takeIf { it.isHtmlForm() }
    }

    /**
     * "Reset the form owners with a form attribute" for the ID [id], after an element with it was added or removed.
     *
     * The listed elements whose form attribute is [id] all have the same form owner, so nothing needs doing if the
     * first has the right one. This check, and setting them all at once, keep it fast when many elements have the same
     * ID.
     */
    fun resetFormOwnersNaming(id: String) {
        val elements = formAttributeElements[id]
        if (elements.isNullOrEmpty()) return
        val form = formNamed(id)
        // Elements that are being inserted come last, and get their form owner after this
        if (elements.first().formOwner === form) return
        for (element in elements) element.formOwner = form
    }
}

private fun TreeNode.formOwnerIndex(): FormOwnerIndex =
    formOwnerIndex ?: FormOwnerIndex(this).also { formOwnerIndex = it }

/**
 * Spec: https://html.spec.whatwg.org/multipage/form-control-infrastructure.html#reset-the-form-owner
 */
internal fun TreeNode.resetFormOwner() {
    // Steps 2 to 4:
    // Every input a parser inserts outside a form comes here, so go up the tree once for both the form and the root
    var nearestFormAncestor: TreeNode? = null
    var root = this
    while (true) {
        root = root.parent ?: break
        if (nearestFormAncestor == null && root.isHtmlForm()) nearestFormAncestor = root
    }
    val formAttribute = if (isListed) formContentAttributeValue else null
    val newForm = if (formAttribute != null && root.type == NodeType.DOCUMENT) {
        root.formOwnerIndex().formNamed(formAttribute)
    } else {
        nearestFormAncestor
    }

    resetFormOwnerTo(newForm)
}

/** The other steps of resetting the form owner, with the form that steps 2 to 4 find. */
private fun TreeNode.resetFormOwnerTo(newForm: TreeNode?) {
    // Step 1:
    if (parserInserted) formOwner?.elementsOutsideForm?.elements?.remove(this)
    parserInserted = false

    // Steps 5 and 6:
    formOwner = newForm
}

/**
 * The form owner parts of inserting [inserted] into a tree, which the HTML Standard's insertion steps run for it and
 * each of its descendants: "If the form-associated element's parser inserted flag is not set, then reset the form owner
 * of the form-associated element", and, for an element with an ID, "reset the form owners with a form attribute".
 *
 * Spec: https://html.spec.whatwg.org/multipage/infrastructure.html#html-insertion-steps
 */
internal fun formOwnerNodeInserted(inserted: TreeNode) {
    if (inserted.isFormAssociated) inserted.mayContainFormPart = true
    if (inserted.mayContainFormPart) inserted.parent?.setMayContainFormPart()

    // Only form-associated elements and elements with an ID need anything, so a new element with neither, which is
    // what the parser mostly inserts, is done without walking up to the root
    if (!inserted.mayContainFormPart && inserted.children.isEmpty() && inserted.id == null) return

    // An element that the parser associated with a form is inserted on its own the first time. If it later stops being
    // a descendant of the form, one of the two was removed from the other's tree, which resets its form owner.
    val parserOwner = if (inserted.parserInserted) inserted.formOwner else null
    var isInParserOwner = false
    var root = inserted
    while (true) {
        root = root.parent ?: break
        if (root === parserOwner) isInParserOwner = true
    }
    if (parserOwner != null && !isInParserOwner) {
        val outside = parserOwner.elementsOutsideForm
            ?: ElementsOutsideForm().also { parserOwner.elementsOutsideForm = it }
        outside.elements.add(inserted)
        parserOwner.setMayContainFormPart()
    }

    if (root.type == NodeType.DOCUMENT) {
        inserted.forEachFormAssociatedInclusiveDescendant { element ->
            val value = element.formContentAttributeValue
            if (element.isListed && value != null) root.formOwnerIndex().addFormAttributeElement(element, value)
        }
        root.formOwnerIndex?.let { index ->
            val insertedById = inserted.inclusiveDescendantsById()
            for ((id, elements) in insertedById) index.addId(id, elements)
            for (id in insertedById.keys) index.resetFormOwnersNaming(id)
        }
    }

    inserted.forEachFormAssociatedInclusiveDescendant { if (!it.parserInserted) it.resetFormOwner() }
}

/**
 * The form owner parts of removing [removed], which has no parent any more, from a tree whose root was [oldRoot]. The
 * HTML Standard's removing steps run them for it and each of its descendants.
 *
 * Spec: https://html.spec.whatwg.org/multipage/infrastructure.html#html-removing-steps
 */
internal fun formOwnerNodeRemoved(removed: TreeNode, oldRoot: TreeNode) {
    val wasConnected = oldRoot.type == NodeType.DOCUMENT
    if (wasConnected) {
        oldRoot.formOwnerIndex?.let { index ->
            removed.forEachFormAssociatedInclusiveDescendant { element ->
                element.formContentAttributeValue?.let { index.removeFormAttributeElement(element, it) }
            }
            // "If removedNode is an Element with an ID, then reset the form owners with a form attribute given
            // oldAncestor's root and << removedNode's ID >>"
            val removedById = removed.inclusiveDescendantsById()
            for ((id, elements) in removedById) index.removeId(id, elements)
            for (id in removedById.keys) index.resetFormOwnersNaming(id)
        }
    }

    if (!removed.mayContainFormPart) return
    // Each node to go through, and its nearest form ancestor, which spares walking up from each element that is reset
    val pending = ArrayDeque<TreeNode>()
    val nearestFormAncestors = ArrayDeque<TreeNode?>()
    pending.addLast(removed)
    nearestFormAncestors.addLast(null)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        val nearestFormAncestor = nearestFormAncestors.removeLast()

        // The form HTML element removing steps: "For each form-associated element element that is an inclusive
        // descendant of oldAncestor's root and whose form owner is removedNode, in tree order: Reset the form owner of
        // element."
        // Those whose form attribute names the form were reset above
        node.elementsOutsideForm?.let { outside ->
            for (element in outside.elements.toList()) {
                if (element.root !== removed) element.resetFormOwner()
            }
        }

        // "If either of the following is true: removedNode is a form-associated element with a non-null form owner and
        // removedNode and its form owner are no longer in the same tree; or removedNode is a listed form-associated
        // element with a form attribute and oldAncestor is connected, then reset the form owner of removedNode"
        if (node.isFormAssociated) {
            val owner = node.formOwner
            if ((owner != null && owner !== nearestFormAncestor && owner.root !== removed) ||
                (wasConnected && node.isListed && node.formContentAttributeValue != null)
            ) {
                // removedNode is not connected any more, so its form attribute doesn't matter
                node.resetFormOwnerTo(nearestFormAncestor)
            }
        }

        val nearestForm = if (node.isHtmlForm()) node else nearestFormAncestor
        for (index in node.children.indices.reversed()) {
            val child = node.children[index]
            if (!child.mayContainFormPart) continue
            pending.addLast(child)
            nearestFormAncestors.addLast(nearestForm)
        }
    }
}

/**
 * The form owner parts of the HTML Standard's attribute change steps: "If localName is form and element is a listed
 * form-associated element, then reset the form owner of element", and "if localName is id, then reset the form owners
 * with a form attribute given element's root and << oldValue, value >>". [oldValue] and [newValue] are null when the
 * attribute is absent.
 *
 * Spec: https://html.spec.whatwg.org/multipage/infrastructure.html#html-attribute-change-steps
 */
internal fun TreeNode.formOwnerAttributeChanged(
    namespace: String?,
    localName: String,
    oldValue: String?,
    newValue: String?
) {
    if (namespace != null) return
    val root = root
    val index = if (root.type == NodeType.DOCUMENT) root.formOwnerIndex else null
    // What is indexed is the value of the first such attribute, which is not always the changed one: setAttributeNS can
    // give an element several
    when (localName) {
        "form" -> if (isListed) {
            if (root.type == NodeType.DOCUMENT) {
                oldValue?.let { root.formOwnerIndex?.removeFormAttributeElement(this, it) }
                formContentAttributeValue?.let { root.formOwnerIndex().addFormAttributeElement(this, it) }
            }
            resetFormOwner()
        }

        // An ID set to the value it has doesn't change
        "id" -> if (index != null && oldValue != newValue) {
            val oldId = oldValue?.ifEmpty { null }
            val newId = id
            val changedIds = listOfNotNull(oldId, newId)
            changedIds.forEach { index.removeId(it, listOf(this)) }
            newId?.let { index.addId(it, listOf(this)) }
            changedIds.forEach { index.resetFormOwnersNaming(it) }
        }
    }
}
