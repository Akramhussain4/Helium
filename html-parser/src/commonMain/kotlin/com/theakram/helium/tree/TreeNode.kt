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

import com.theakram.helium.util.appendUnicode
import com.theakram.helium.util.asciiLowercase
import com.theakram.helium.util.equalsAsciiCaseInsensitive

/**
 * A node of a parsed tree: a document, an element, text, a comment and so on, as [type] says.
 *
 * Create nodes with the companion object's functions, and change a tree with [appendChild], [insertBefore],
 * [removeChild], [setAttribute], [removeAttribute] and their NS variants, which keep its links consistent. [children]
 * and [attributes] are read-only views that reflect those changes: copy them with `toList()` to change the tree while
 * going through them.
 *
 * Spec references:
 * - Tree construction: https://html.spec.whatwg.org/multipage/parsing.html#tree-construction
 * - DOM Node interface: https://dom.spec.whatwg.org/#interface-node
 * - Element interface: https://dom.spec.whatwg.org/#interface-element
 */
public class TreeNode internal constructor(
    public val type: NodeType,
    public val namespace: String? = null,
    public val localName: String? = null,
    prefix: String? = null,
    publicId: String? = null,
    systemId: String? = null,
    data: String? = null,
    attributes: List<Attribute> = emptyList(),
    quirksMode: QuirksMode? = null
) {
    /** The state that most nodes don't have, or null while this node has none of it. */
    private var rareData: RareData? =
        if (prefix == null && publicId == null && systemId == null && quirksMode == null) {
            null
        } else {
            RareData(prefix, publicId, systemId, quirksMode)
        }

    public val prefix: String?
        get() = rareData?.prefix

    public val publicId: String?
        get() = rareData?.publicId

    public val systemId: String?
        get() = rareData?.systemId

    private fun ensureRareData(): RareData = rareData ?: RareData().also { rareData = it }

    /** The properties of [TreeNode] with the same names, which explain them. */
    private class RareData(
        val prefix: String? = null,
        val publicId: String? = null,
        val systemId: String? = null,
        var quirksMode: QuirksMode? = null
    ) {
        var parserCannotChangeMode = false
        var isIframeSrcdoc = false
        var templateContent: TreeNode? = null
        var host: TreeNode? = null
        var insertionTarget: TreeNode? = null
        var insertionStartMarker: TreeNode? = null
        var insertionEndMarker: TreeNode? = null
        var isInertTemplateDocument = false
        var associatedInertTemplateDocument: TreeNode? = null
        var formOwner: TreeNode? = null
        var parserInserted = false
        var ancestorsVersion: Any? = null
        var cachedAncestors: Ancestors? = null
        var stateOfKind: Any? = null
        var selectedness = false
        var dirtiness = false
        var cachedNearestAncestorSelect: TreeNode? = null
        var selectedcontentDisabled = false
        var contentsVersion: Any? = null
        var nodeLimit: NodeLimit? = null
        var mutationDepth = 0
        var queuedSelectedcontentUpdates: MutableList<TreeNode>? = null
    }

    // Null until there is something to put in them, which for text there never is
    private var mutableAttributes: MutableList<Attribute>? = if (attributes.isEmpty()) null else attributes.toMutableList()
    private var mutableChildren: MutableList<TreeNode>? = null

    // The lists themselves, without a view. Don't keep them: adding the first item replaces the empty list.
    internal val attributeList: List<Attribute>
        get() = mutableAttributes ?: emptyList()
    internal val childList: List<TreeNode>
        get() = mutableChildren ?: emptyList()

    /** An element's attributes, in the order they were added. Other nodes have none. */
    public val attributes: List<Attribute>
        get() = AttributesView()

    /** The node's children, in tree order. A template element's parsed contents are in [templateContent] instead. */
    public val children: List<TreeNode>
        get() = ChildrenView()

    private inner class AttributesView : ReadOnlyView<Attribute>() {
        override val list get() = attributeList
    }

    private inner class ChildrenView : ReadOnlyView<TreeNode>() {
        override val list get() = childList
    }

    /** The node's parent, or null if it has none. */
    public var parent: TreeNode? = null
        private set

    /**
     * Where this node was among its parent's children when it was inserted, or when [indexOfChild] last corrected
     * this. Insertions and removals before it don't update it, so it is only a hint of where to look first.
     */
    private var indexHint: Int = 0

    /** Whether a document is in quirks mode, which its doctype decides. Null for other nodes. */
    public var quirksMode: QuirksMode?
        get() = rareData?.quirksMode
        internal set(value) {
            if (value != null || rareData != null) ensureRareData().quirksMode = value
        }

    /** Spec: https://html.spec.whatwg.org/multipage/parsing.html#parser-cannot-change-the-mode-flag */
    internal var parserCannotChangeMode: Boolean
        get() = rareData?.parserCannotChangeMode == true
        set(value) {
            if (value || rareData != null) ensureRareData().parserCannotChangeMode = value
        }

    /** Spec: https://html.spec.whatwg.org/multipage/iframe-embed-object.html#an-iframe-srcdoc-document */
    internal var isIframeSrcdoc: Boolean
        get() = rareData?.isIframeSrcdoc == true
        set(value) {
            if (value || rareData != null) ensureRareData().isIframeSrcdoc = value
        }

    /**
     * A template element's template contents, the document fragment its parsed children go in. Setting it makes this
     * node the fragment's host, so the fragment's nodes belong to an inert template document, as those of the
     * contents [createElement] gives a template do.
     *
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#template-contents
     */
    public var templateContent: TreeNode?
        get() = rareData?.templateContent
        internal set(value) {
            templateContent?.let { if (it.host === this) it.host = null }
            if (value != null || rareData != null) ensureRareData().templateContent = value
            value?.host = this
        }

    /**
     * The data: a String, or a StringBuilder while [appendData] appends to it, so that appending doesn't copy what is
     * there each time. The builder is kept only until the data is read or [finishAppendingData] is called, so a parsed
     * tree holds no builders and their spare capacity.
     */
    private var dataOrBuilder: CharSequence? = data

    /**
     * The data of a text, CDATA section, comment or processing instruction node. Setting it on another node, such as an
     * element, doesn't change the tree or its markup: insert a text node instead.
     */
    public var data: String?
        get() {
            finishAppendingData()
            return dataOrBuilder as String?
        }
        set(value) {
            dataOrBuilder = value
            contentsChanged()
        }

    /** Whether [appendData] has appended to the data since it was last read or set. */
    internal val isAppendingData: Boolean
        get() = dataOrBuilder is StringBuilder

    /**
     * Appends [codePoint] to [data], in amortized constant time: the parser appends each character of a text run to
     * its Text node, and a new string each time would make that quadratic.
     */
    internal fun appendData(codePoint: Int) {
        startAppendingData().appendUnicode(codePoint)
    }

    /** Appends the characters of [input] from [start] to [end], as [appendData] does for each one. */
    internal fun appendData(input: String, start: Int, end: Int) {
        startAppendingData().append(input, start, end)
    }

    private fun startAppendingData(): StringBuilder {
        contentsChanged()
        val data = dataOrBuilder
        return data as? StringBuilder ?: StringBuilder(data ?: "").also { dataOrBuilder = it }
    }

    /** Turns the data that [appendData] appended into a string, letting go of the builder. */
    internal fun finishAppendingData() {
        if (isAppendingData) dataOrBuilder = dataOrBuilder.toString()
    }

    /**
     * The template element whose template contents this document fragment is.
     *
     * Spec: https://dom.spec.whatwg.org/#concept-documentfragment-host
     */
    internal var host: TreeNode?
        get() = rareData?.host
        set(value) {
            if (value != null || rareData != null) ensureRareData().host = value
        }

    /**
     * Where a template element with a for attribute inserts its contents, and the markers around them.
     *
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#insertion-target
     */
    internal var insertionTarget: TreeNode?
        get() = rareData?.insertionTarget
        set(value) {
            if (value != null || rareData != null) ensureRareData().insertionTarget = value
        }
    internal var insertionStartMarker: TreeNode?
        get() = rareData?.insertionStartMarker
        set(value) {
            if (value != null || rareData != null) ensureRareData().insertionStartMarker = value
        }
    internal var insertionEndMarker: TreeNode?
        get() = rareData?.insertionEndMarker
        set(value) {
            if (value != null || rareData != null) ensureRareData().insertionEndMarker = value
        }

    /**
     * The Document a tree root other than a Document still belongs to: a node removed from its parent keeps its
     * node document, and a fragment returned by fragment parsing belongs to its target's. Null for a node created on
     * its own.
     */
    internal var rootNodeDocument: TreeNode? = null

    /**
     * Whether this Document was created by the appropriate template contents owner document algorithm, whose
     * documents have no browsing context.
     */
    internal var isInertTemplateDocument: Boolean
        get() = rareData?.isInertTemplateDocument == true
        set(value) {
            if (value || rareData != null) ensureRareData().isInertTemplateDocument = value
        }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#associated-inert-template-document
     */
    private var associatedInertTemplateDocument: TreeNode?
        get() = rareData?.associatedInertTemplateDocument
        set(value) {
            if (value != null || rareData != null) ensureRareData().associatedInertTemplateDocument = value
        }

    /**
     * The Document this node belongs to, found from the node's root since nodes don't link to it: the root itself if
     * it is a Document, the template's appropriate template contents owner document for template contents, or the
     * Document a removed node or parsed fragment was left with. Null for a node that was never in a document.
     *
     * Spec: https://dom.spec.whatwg.org/#concept-node-document
     */
    internal val nodeDocument: TreeNode?
        get() = nodeDocumentOfRoot(root)

    private fun nodeDocumentOfRoot(root: TreeNode): TreeNode? {
        // Go up through the hosts in a loop, so that nested templates don't recurse, until a root is a document, was
        // left with one or has no host
        var outermost = root
        while (outermost.type != NodeType.DOCUMENT && outermost.rootNodeDocument == null) {
            outermost = outermost.host?.root ?: break
        }
        val document = if (outermost.type == NodeType.DOCUMENT) outermost else outermost.rootNodeDocument
        // Template contents belong to the inert document of the document their template is in. Templates in them use
        // that same inert document for their own contents, however deep they are nested.
        return if (outermost === root) document else appropriateTemplateContentsOwnerDocument(document)
    }

    /**
     * The form element this form-associated element is associated with, or null. The parser associates elements with
     * the form element pointer as it creates them, and inserting and removing nodes, changing a form attribute and
     * changing IDs reset it, as the HTML spec says, when made through TreeNode's methods.
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-control-infrastructure.html#form-owner
     */
    public var formOwner: TreeNode?
        get() = rareData?.formOwner
        internal set(value) {
            if (value != null || rareData != null) ensureRareData().formOwner = value
        }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/form-control-infrastructure.html#parser-inserted-flag
     */
    internal var parserInserted: Boolean
        get() = rareData?.parserInserted == true
        set(value) {
            if (value || rareData != null) ensureRareData().parserInserted = value
        }

    // Set once this node or a descendant is a form-associated element, or a form with [elementsOutsideForm], so form
    // owner updates can skip the rest. It isn't cleared when such an element is removed, which only costs a needless
    // look.
    internal var mayContainFormPart: Boolean = false

    /**
     * For a tree's root, an object that [cachedAncestors] in the tree have too if they are up to date. Null if there
     * are none. It must be cleared when a node is removed from the tree, and when the root gets a parent.
     */
    internal var ancestorsVersion: Any?
        get() = rareData?.ancestorsVersion
        set(value) {
            if (value != null || rareData != null) ensureRareData().ancestorsVersion = value
        }

    /** For some nodes of a deep tree, what [ancestors] last found. */
    internal var cachedAncestors: Ancestors?
        get() = rareData?.cachedAncestors
        set(value) {
            if (value != null || rareData != null) ensureRareData().cachedAncestors = value
        }

    /**
     * What Helium keeps for some kinds of nodes only: the [formOwnerIndex] of a Document, the [elementsOutsideForm] of
     * a form element, the [selectState] of a select element, the [sourceOption] of an option element, the
     * [templateContentNamespace] of a template element and the [contentMarkers] of a processing instruction. No
     * node is of two of these kinds, so they share a field.
     */
    private var stateOfKind: Any?
        get() = rareData?.stateOfKind
        set(value) {
            if (value != null || rareData != null) ensureRareData().stateOfKind = value
        }

    // For a Document, what resetting form owners looks up, once it has a listed element with a form attribute
    internal var formOwnerIndex: FormOwnerIndex?
        get() = stateOfKind as? FormOwnerIndex
        set(value) {
            stateOfKind = value
        }

    // For a form element, once the parser associated an element with it that isn't its descendant
    internal var elementsOutsideForm: ElementsOutsideForm?
        get() = stateOfKind as? ElementsOutsideForm
        set(value) {
            stateOfKind = value
        }

    // For a processing instruction that a parser created and that can start a content patch
    internal var contentMarkers: ContentMarkers?
        get() = stateOfKind as? ContentMarkers
        set(value) {
            stateOfKind = value
        }

    /**
     * For a template element, the namespace its contents are parsed in: the HTML namespace unless it patches an SVG or
     * MathML element.
     *
     * Spec: https://html.spec.whatwg.org/multipage/scripting.html#template-content-namespace
     */
    internal var templateContentNamespace: String
        get() = stateOfKind as? String ?: Namespaces.HTML
        set(value) {
            stateOfKind = value
        }

    /**
     * For an element, the namespace that the parser goes by when the element is the adjusted current node.
     *
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#parser-namespace
     */
    internal val parserNamespace: String?
        get() = if (isTemplate) templateContentNamespace else namespace

    /**
     * Whether this option element is selected. Helium keeps it up to date as the HTML spec says when nodes are
     * inserted and removed and attributes added through TreeNode's methods, as it does [formOwner].
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-option-selectedness
     */
    internal var selectedness: Boolean
        get() = rareData?.selectedness == true
        set(value) {
            if (value || rareData != null) ensureRareData().selectedness = value
        }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-option-dirtiness
     */
    internal var dirtiness: Boolean
        get() = rareData?.dirtiness == true
        set(value) {
            if (value || rareData != null) ensureRareData().dirtiness = value
        }

    /**
     * For an option element, its cached nearest ancestor select element. For a selectedcontent element, its cached
     * select.
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#cached-nearest-ancestor-select-element and
     * https://html.spec.whatwg.org/multipage/form-elements.html#selectedcontent-cached-select
     */
    internal var cachedNearestAncestorSelect: TreeNode?
        get() = rareData?.cachedNearestAncestorSelect
        set(value) {
            if (value != null || rareData != null) ensureRareData().cachedNearestAncestorSelect = value
        }

    /** What Helium keeps for this select element. */
    internal val selectState: SelectState
        get() = stateOfKind as? SelectState ?: SelectState().also { stateOfKind = it }

    /**
     * For an option element that is a copy in the selectedcontent element of a select element with a multiple attribute,
     * the option element it is a copy of.
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#source-option
     */
    internal var sourceOption: TreeNode?
        get() = stateOfKind as? TreeNode
        set(value) {
            stateOfKind = value
        }

    /**
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#selectedcontent-disabled
     */
    internal var selectedcontentDisabled: Boolean
        get() = rareData?.selectedcontentDisabled == true
        set(value) {
            if (value || rareData != null) ensureRareData().selectedcontentDisabled = value
        }

    /**
     * For an option element that was copied into a selectedcontent element, and for the selectedcontent element, or the
     * copy in it if the select element has a multiple attribute, an object that is the same for both as long as the
     * contents of neither have changed since. Null otherwise.
     */
    internal var contentsVersion: Any?
        get() = rareData?.contentsVersion
        set(value) {
            if (value != null || rareData != null) ensureRareData().contentsVersion = value
        }

    /**
     * Whether this node may be in an element with a [contentsVersion], or be one. If it is false, the node is in none.
     */
    internal var isInTrackedContents: Boolean = false

    /** Must be called when this node's data, attributes or list of children change. */
    private fun contentsChanged() {
        // Clearing the flags on the way up spares the next change going further than this one
        var node: TreeNode? = this
        while (node != null && node.isInTrackedContents) {
            node.isInTrackedContents = false
            if (node.contentsVersion != null) {
                node.contentsVersion = null
                if (node.isHtmlElement("option")) node.cachedNearestAncestorSelect?.selectState?.optionsVersion = null
            }
            node = node.parent ?: node.host
        }
    }

    // Set once this node or a descendant is an option or selectedcontent element, so that inserting and removing nodes
    // can skip the subtrees without one. Like mayContainFormPart, they aren't cleared.
    internal var mayContainOption: Boolean = false
    internal var mayContainSelectedcontent: Boolean = false

    /**
     * Spec: https://dom.spec.whatwg.org/#concept-tree-root
     */
    internal val root: TreeNode
        get() {
            var root = this
            while (true) root = root.parent ?: return root
        }

    /**
     * Spec: https://dom.spec.whatwg.org/#concept-tree-host-including-inclusive-ancestor
     */
    internal fun isHostIncludingInclusiveAncestorOf(node: TreeNode): Boolean {
        // With nothing inside it, a node is only an ancestor of itself and its empty template contents. That spares
        // the walk up for every new element the parser inserts, which would make deep nesting quadratic.
        val contents = templateContent
        if (childList.isEmpty() && contents?.childList.isNullOrEmpty()) {
            return node === this || (contents != null && node === contents && contents.host === this)
        }
        var current: TreeNode? = node
        while (current != null) {
            if (current === this) return true
            current = current.parent ?: current.host
        }
        return false
    }

    /**
     * Whether this is a template element in the HTML namespace.
     */
    public val isTemplate: Boolean
        get() = type == NodeType.ELEMENT &&
                namespace == Namespaces.HTML &&
                localName == "template"

    public val name: String?
        get() = when {
            localName == null -> null
            prefix != null -> "$prefix:$localName"
            else -> localName
        }

    public val previousSibling: TreeNode?
        get() = parent?.let { it.childList.getOrNull(it.indexOfChild(this) - 1) }

    public val nextSibling: TreeNode?
        get() = parent?.let { it.childList.getOrNull(it.indexOfChild(this) + 1) }

    /**
     * The index of [child], which must be a child of this node, among [children].
     *
     * It looks where [indexHint] says and at the first child, and then ever further from both, so it never looks at
     * more than about three times as many children as searching from the first one would. It then corrects the hints
     * of the children around [child], as many on each side as the steps the search took, so that looking those up is
     * immediate. That makes walking all siblings take linear time, however many were inserted or removed before.
     *
     * Reading siblings can write hints, but a hint is only used if [child] is at that index, so threads that read the
     * same tree at once can't give each other a wrong answer.
     */
    internal fun indexOfChild(child: TreeNode): Int {
        val siblings = childList
        val hint = child.indexHint
        if (siblings.getOrNull(hint) === child) return hint
        // Removing the first child again and again looks up one whose hint is wrong each time
        if (siblings.firstOrNull() === child) {
            child.indexHint = 0
            return 0
        }
        for (distance in 1 until siblings.size) {
            val index = when {
                siblings.getOrNull(hint - distance) === child -> hint - distance
                siblings.getOrNull(hint + distance) === child -> hint + distance
                siblings[distance] === child -> distance
                else -> continue
            }
            for (i in maxOf(index - distance, 0)..minOf(index + distance, siblings.lastIndex)) {
                siblings[i].indexHint = i
            }
            return index
        }
        error("The node is not among its parent's children")
    }

    /** Inserts [child] last, as [insertBefore] does: a document fragment's children are moved here. */
    public fun appendChild(child: TreeNode) {
        insertBefore(child, null)
    }

    /**
     * Inserts [newChild] before [referenceChild], or last if it is null, first removing it from its parent, as the
     * DOM's insert does, and running the insertion, post-connection and removing steps that Helium models: those that
     * keep form owners, the selectedness of option elements and selectedcontent elements up to date. For a document
     * fragment, such as the one fragment parsing returns, its children are moved here instead, leaving it empty.
     *
     * @throws IllegalArgumentException if the DOM doesn't allow the insertion, such as inserting a node into itself or
     * its descendants, a document into another node, or anything into a text node
     *
     * Spec: https://dom.spec.whatwg.org/#concept-node-pre-insert
     */
    public fun insertBefore(newChild: TreeNode, referenceChild: TreeNode?) {
        ensurePreInsertValidity(newChild, referenceChild)
        // "If referenceChild is node, then set referenceChild to node's next sibling"
        val reference = if (referenceChild === newChild) newChild.nextSibling else referenceChild
        val isFragment = newChild.type == NodeType.DOCUMENT_FRAGMENT
        if (isFragment && newChild.childList.isEmpty()) return
        // Moving or inserting option or selectedcontent elements can queue selectedcontent updates, in the tree they
        // move from too, which wait for the insertion to finish. Other insertions skip the walk up to the roots.
        val hasSelectPart = newChild.mayContainSelectPart()
        val newRoot = if (hasSelectPart) ancestors().root else null
        val oldRoot = if (hasSelectPart) newChild.parent?.ancestors()?.root else null
        newRoot?.let { it.mutationDepth++ }
        oldRoot?.let { it.mutationDepth++ }
        try {
            // "Let nodes be node's children, if node is a DocumentFragment node; otherwise << node >>"
            if (isFragment) {
                val nodes = newChild.removeAllChildren()
                insertNodes(nodes, reference, newRoot)
            } else {
                newChild.parent?.removeChild(newChild)
                if (newRoot != null) {
                    insertNodes(listOf(newChild), reference, newRoot)
                } else {
                    val index = if (reference == null) childList.size else indexOfChild(reference)
                    contentsChanged()
                    insertAt(index, newChild)
                }
            }
        } finally {
            try {
                oldRoot?.endMutation()
            } finally {
                newRoot?.endMutation()
            }
        }
    }

    /**
     * Inserts [nodes], which have no parent, before [reference], or last if it is null. [root] is this node's root, or
     * null if [nodes] have no option or selectedcontent elements.
     */
    private fun insertNodes(nodes: List<TreeNode>, reference: TreeNode?, root: TreeNode?) {
        var index = if (reference == null) childList.size else indexOfChild(reference)
        // The nodes with post-connection steps, which run last since they can change the tree
        val staticNodeList = mutableListOf<TreeNode>()
        contentsChanged()
        for (node in nodes) {
            insertAt(index++, node)
            selectNodeInserted(node, root, staticNodeList)
        }
        runSelectPostConnectionSteps(staticNodeList)
    }

    private fun insertAt(index: Int, node: TreeNode) {
        // Most elements have few children, and the default capacity is for 10
        val siblings = mutableChildren ?: ArrayList<TreeNode>(2).also { mutableChildren = it }
        siblings.add(index, node)
        node.parent = this
        node.ancestorsVersion = null
        node.indexHint = index
        formOwnerNodeInserted(node)
    }

    /**
     * Throws an [IllegalArgumentException] where the DOM throws a "HierarchyRequestError" or "NotFoundError".
     *
     * Spec: https://dom.spec.whatwg.org/#concept-node-ensure-pre-insertion-validity
     */
    private fun ensurePreInsertValidity(node: TreeNode, child: TreeNode?) {
        // Step 1:
        require(type == NodeType.DOCUMENT || type == NodeType.DOCUMENT_FRAGMENT || type == NodeType.ELEMENT) {
            "HierarchyRequestError: only a document, document fragment or element can have children"
        }
        // Step 2:
        require(!node.isHostIncludingInclusiveAncestorOf(this)) { HIERARCHY_REQUEST_ERROR }
        // Step 3:
        require(child == null || child.parent === this) { "Reference child is not a child of this node" }
        // Step 4:
        require(node.type != NodeType.DOCUMENT) { "HierarchyRequestError: a document can't be inserted into a node" }
        // Step 5:
        require(node.type != NodeType.DOCUMENT_TYPE || type == NodeType.DOCUMENT) {
            "HierarchyRequestError: a doctype can only be inserted into a document"
        }
        if (type == NodeType.DOCUMENT) {
            require(canBeDocumentChild(node, child)) {
                "HierarchyRequestError: a document can only have a doctype followed by one element, and no text"
            }
        }
    }

    /** The conditions of the pre-insertion validity for inserting [node] into this Document. */
    private fun canBeDocumentChild(node: TreeNode, child: TreeNode?): Boolean {
        fun hasElement() = childList.any { it.type == NodeType.ELEMENT }
        val childIndex = if (child == null) childList.size else indexOfChild(child)
        return when (node.type) {
            NodeType.TEXT, NodeType.CDATA_SECTION -> false

            NodeType.DOCUMENT_FRAGMENT -> {
                val elements = node.childList.count { it.type == NodeType.ELEMENT }
                node.childList.none { it.type == NodeType.TEXT || it.type == NodeType.CDATA_SECTION } &&
                    (elements == 0 || (elements == 1 && !hasElement() && !hasDoctypeFrom(childIndex)))
            }

            NodeType.ELEMENT -> !hasElement() && !hasDoctypeFrom(childIndex)

            NodeType.DOCUMENT_TYPE -> childList.none { it.type == NodeType.DOCUMENT_TYPE } &&
                childList.subList(0, childIndex).none { it.type == NodeType.ELEMENT }

            else -> true
        }
    }

    private fun hasDoctypeFrom(index: Int): Boolean =
        childList.subList(index, childList.size).any { it.type == NodeType.DOCUMENT_TYPE }

    /** Removes [child], which must be a child of this node. */
    public fun removeChild(child: TreeNode) {
        val oldRoot = root
        val document = nodeDocumentOfRoot(oldRoot)
        require(child.parent === this) { "Node is not a child of this node" }
        oldRoot.mutationDepth++
        try {
            mutableChildren?.removeAt(indexOfChild(child))
            contentsChanged()
            child.parent = null
            oldRoot.ancestorsVersion = null
            child.rootNodeDocument = document
            formOwnerNodeRemoved(child, oldRoot)
            selectNodeRemoved(child, oldRoot)
        } finally {
            oldRoot.endMutation()
        }
    }

    /**
     * Removes every child of this document fragment and returns them, without looking each one up as [removeChild] does.
     */
    private fun removeAllChildren(): List<TreeNode> {
        val removed = childList.toList()
        val oldRoot = root
        val document = nodeDocumentOfRoot(oldRoot)
        mutableChildren?.clear()
        oldRoot.ancestorsVersion = null
        contentsChanged()
        for (child in removed) {
            child.parent = null
            child.rootNodeDocument = document
        }
        for (child in removed) {
            formOwnerNodeRemoved(child, oldRoot)
            // A document fragment is in no select, so this queues no selectedcontent update
            selectNodeRemoved(child, oldRoot)
        }
        return removed
    }

    /**
     * For an option element that a parser with a limit on the number of nodes created, or a copy of one, that limit. Copying
     * the element into a selectedcontent element counts towards it until the parser is done.
     */
    internal var nodeLimit: NodeLimit?
        get() = rareData?.nodeLimit
        set(value) {
            // Only an option element's is used, and keeping it for every element would take memory in each
            if (isHtmlElement("option") && (value != null || rareData != null)) ensureRareData().nodeLimit = value
        }

    /**
     * For a tree's root, how many removals in the tree, and insertions of a node with an option or selectedcontent
     * element, are under way, and the select elements whose selectedcontent elements their steps queued updates for.
     * The spec queues those updates as microtasks; Helium runs them when the outermost insertion or removal finishes,
     * so that they don't change the tree in the middle of one.
     */
    internal var mutationDepth: Int
        get() = rareData?.mutationDepth ?: 0
        set(value) {
            if (value != 0 || rareData != null) ensureRareData().mutationDepth = value
        }
    internal var queuedSelectedcontentUpdates: MutableList<TreeNode>?
        get() = rareData?.queuedSelectedcontentUpdates
        set(value) {
            if (value != null || rareData != null) ensureRareData().queuedSelectedcontentUpdates = value
        }

    private fun endMutation() {
        if (--mutationDepth == 0 && queuedSelectedcontentUpdates != null) runQueuedSelectedcontentUpdates()
    }

    /**
     * Clones this node, and if [subtree] is true its descendants and a template's contents, as the DOM's clone does,
     * appending the copy to [parent] if it isn't null. Only the state Helium models is copied. Each copy counts towards
     * [limit]. Descendants for which [excludeDescendant] returns true are left out with what is in them, but not those in
     * a template's contents, which the template element's cloning steps clone without it.
     *
     * Spec: https://dom.spec.whatwg.org/#concept-node-clone
     */
    internal fun cloneNode(
        subtree: Boolean,
        parent: TreeNode? = null,
        limit: NodeLimit? = null,
        excludeDescendant: ((TreeNode) -> Boolean)? = null
    ): TreeNode {
        // The nodes to clone, so that deep trees don't recurse
        val pending = ArrayDeque<PendingClone>()
        pending.addLast(PendingClone(this, parent, excludeDescendant))
        var result: TreeNode? = null
        while (pending.isNotEmpty()) {
            val (node, copyParent, exclude) = pending.removeLast()
            // Steps 1-2:
            limit?.countCopy(node)
            val copy = node.cloneSingleNode()
            copy.nodeLimit = limit
            if (result == null) result = copy

            // Step 4:
            copyParent?.appendChild(copy)

            // Step 5:
            if (subtree) {
                for (index in node.childList.indices.reversed()) {
                    val child = node.childList[index]
                    if (exclude == null || !exclude(child)) pending.addLast(PendingClone(child, copy, exclude))
                }
            }

            // Step 3: the template element's cloning steps, "For each child of node's template contents's children, in
            // tree order: clone a node given child with document set to copy's template contents's node document,
            // subtree set to true, and parent set to copy's template contents." They go on the same stack, so that
            // nested templates don't recurse, and are cloned before the children; the contents being a tree of their
            // own, appending the copy first doesn't change the result.
            val contents = node.templateContent
            val copyContents = copy.templateContent
            if (subtree && contents != null && copyContents != null) {
                for (index in contents.childList.indices.reversed()) {
                    pending.addLast(PendingClone(contents.childList[index], copyContents, null))
                }
            }
        }
        return result!!
    }

    /** A node to clone, the copy its copy is appended to, and which of its descendants to leave out. */
    private data class PendingClone(
        val node: TreeNode,
        val copyParent: TreeNode?,
        val excludeDescendant: ((TreeNode) -> Boolean)?
    )

    /**
     * Spec: https://dom.spec.whatwg.org/#clone-a-single-node
     */
    private fun cloneSingleNode(): TreeNode = when (type) {
        NodeType.ELEMENT -> createElementUnchecked(localName!!, namespace, prefix, attributeList)
        NodeType.TEXT -> createText(data.orEmpty())
        NodeType.COMMENT -> createComment(data.orEmpty())
        // Without the checks of the create functions: setting data doesn't check it
        NodeType.PROCESSING_INSTRUCTION -> {
            contentMarkers?.copied(this)
            TreeNode(type = NodeType.PROCESSING_INSTRUCTION, localName = localName, data = data.orEmpty())
        }
        NodeType.CDATA_SECTION -> TreeNode(type = NodeType.CDATA_SECTION, data = data)
        NodeType.DOCUMENT_TYPE -> createDocumentType(localName!!, publicId, systemId)
        NodeType.DOCUMENT -> createDocument(quirksMode ?: QuirksMode.NO_QUIRKS)
        NodeType.DOCUMENT_FRAGMENT -> createDocumentFragment()
    }

    public val firstChild: TreeNode?
        get() = childList.firstOrNull()

    public val lastChild: TreeNode?
        get() = childList.lastOrNull()

    public fun hasChildren(): Boolean = childList.isNotEmpty()

    public fun findChildElement(tagName: String): TreeNode? {
        return childList.find {
            it.type == NodeType.ELEMENT &&
            it.localName?.equalsAsciiCaseInsensitive(tagName) == true
        }
    }

    public val childElements: List<TreeNode>
        get() = childList.filter { it.type == NodeType.ELEMENT }

    /**
     * This node's descendants in tree order, without the node itself. A template element's [templateContent] is not
     * among them, as in the DOM: call this on [templateContent] to go through it.
     *
     * The nodes are looked up as the sequence is read, so changing the tree meanwhile can skip nodes or throw an
     * exception. Copy it with `toList()` first.
     *
     * Spec: https://dom.spec.whatwg.org/#concept-tree-descendant
     */
    public fun descendants(): Sequence<TreeNode> = sequence {
        // The children left to go through at each level, so that deep trees don't recurse
        val levels = ArrayDeque<Iterator<TreeNode>>()
        levels.addLast(childList.iterator())
        while (levels.isNotEmpty()) {
            val siblings = levels.last()
            if (!siblings.hasNext()) {
                levels.removeLast()
                continue
            }
            val node = siblings.next()
            yield(node)
            if (node.hasChildren()) levels.addLast(node.childList.iterator())
        }
    }

    /**
     * The first descendant element in tree order whose ID is [id], or null if there is none. IDs are case-sensitive,
     * and an empty one matches nothing. Like [descendants], this doesn't look in [templateContent].
     *
     * It goes through the tree on each call.
     *
     * Spec: https://dom.spec.whatwg.org/#dom-nonelementparentnode-getelementbyid
     */
    public fun getElementById(id: String): TreeNode? {
        // An element whose id attribute is empty has no ID
        if (id.isEmpty()) return null
        return descendants().firstOrNull { it.type == NodeType.ELEMENT && it.getAttributeNS(null, "id") == id }
    }

    /**
     * The text in this node, as the DOM's textContent getter gives it:
     * - for an element or document fragment, the data of all text nodes among its [descendants] joined together. That
     * includes the text in script and style elements, but not comments or [templateContent].
     * - for a text, CDATA section, comment or processing instruction node, its [data]
     * - for a document or doctype, null
     *
     * Spec: https://dom.spec.whatwg.org/#dom-node-textcontent
     */
    public val textContent: String?
        get() = when (type) {
            NodeType.ELEMENT, NodeType.DOCUMENT_FRAGMENT -> buildString {
                for (node in descendants()) {
                    // A CDATASection node is a Text node
                    if (node.type == NodeType.TEXT || node.type == NodeType.CDATA_SECTION) append(node.data.orEmpty())
                }
            }
            NodeType.TEXT, NodeType.CDATA_SECTION, NodeType.COMMENT, NodeType.PROCESSING_INSTRUCTION -> data.orEmpty()
            NodeType.DOCUMENT, NodeType.DOCUMENT_TYPE -> null
        }

    // Helium's documents are all HTML documents, so the DOM's "in the HTML namespace and its node document is an HTML
    // document" condition is just the namespace
    private fun normalizedQualifiedName(qualifiedName: String): String =
        if (namespace == Namespaces.HTML) qualifiedName.asciiLowercase() else qualifiedName

    /**
     * Spec: https://dom.spec.whatwg.org/#concept-element-attributes-get-by-name
     */
    private fun attributeIndexByName(qualifiedName: String): Int {
        val name = normalizedQualifiedName(qualifiedName)
        return attributeList.indexOfFirst { it.name == name }
    }

    private fun attributeByName(qualifiedName: String): Attribute? =
        attributeList.getOrNull(attributeIndexByName(qualifiedName))

    /**
     * Spec: https://dom.spec.whatwg.org/#concept-element-attributes-get-by-namespace
     */
    private fun attributeIndexByNamespace(namespace: String?, localName: String): Int {
        val attributeNamespace = namespace?.ifEmpty { null }
        return attributeList.indexOfFirst { it.namespace == attributeNamespace && it.localName == localName }
    }

    /**
     * Sets the value of the attribute whose qualified name is [qualifiedName], or adds an attribute with no namespace
     * and that local name. On an HTML element the name is ASCII lowercased first.
     *
     * @throws IllegalArgumentException if [qualifiedName] is not a valid attribute local name (the DOM's
     * "InvalidCharacterError")
     * @throws IllegalStateException if this node is not an element
     *
     * Spec: https://dom.spec.whatwg.org/#dom-element-setattribute
     */
    public fun setAttribute(qualifiedName: String, value: String) {
        checkIsElement()
        require(isValidAttributeLocalName(qualifiedName)) {
            "InvalidCharacterError: \"$qualifiedName\" is not a valid attribute local name"
        }
        val index = attributeIndexByName(qualifiedName)
        if (index != -1) {
            val old = attributeList[index]
            mutableAttributes?.set(index, old.copy(value = value))
            attributeChanged(old.namespace, old.localName, old.value, value)
            return
        }
        val localName = normalizedQualifiedName(qualifiedName)
        appendAttribute(Attribute(namespace = null, prefix = null, localName = localName, value = value))
    }

    /**
     * Sets the value of the attribute in [namespace] whose local name is the one in [qualifiedName], or adds the
     * attribute with the prefix and local name [qualifiedName] gives. An existing attribute keeps its prefix.
     *
     * @throws IllegalArgumentException if the name is not valid or doesn't fit the namespace (the DOM's
     * "InvalidCharacterError" and "NamespaceError")
     * @throws IllegalStateException if this node is not an element
     *
     * Spec: https://dom.spec.whatwg.org/#dom-element-setattributens
     */
    public fun setAttributeNS(namespace: String?, qualifiedName: String, value: String) {
        checkIsElement()
        val (attributeNamespace, prefix, localName) = validateAndExtract(namespace, qualifiedName)
        setAttributeNS(attributeNamespace, prefix, localName, value)
    }

    /**
     * Sets the value of the attribute in [namespace] with [localName], or adds the attribute with [prefix] if there
     * is none. An existing attribute keeps its prefix. Unlike the qualified name overload, this doesn't check that the
     * name fits the namespace. The parser can create attributes with names that this rejects, such as `=a`.
     *
     * @throws IllegalArgumentException if [prefix] is not a valid namespace prefix or [localName] is not a valid
     * attribute local name
     * @throws IllegalStateException if this node is not an element
     *
     * Spec: https://dom.spec.whatwg.org/#concept-element-attributes-set-value
     */
    public fun setAttributeNS(namespace: String?, prefix: String?, localName: String, value: String) {
        checkIsElement()
        requireValidAttributeName(prefix, localName)
        val index = attributeIndexByNamespace(namespace, localName)
        if (index != -1) {
            val old = attributeList[index]
            mutableAttributes?.set(index, old.copy(value = value))
            attributeChanged(old.namespace, old.localName, old.value, value)
        } else {
            val attributeNamespace = namespace?.ifEmpty { null }
            appendAttribute(
                Attribute(namespace = attributeNamespace, prefix = prefix, localName = localName, value = value)
            )
        }
    }

    /**
     * Appends [attribute], as the DOM's "append an attribute" does, with the attribute change steps Helium models.
     *
     * Spec: https://dom.spec.whatwg.org/#concept-element-attributes-append
     */
    internal fun appendAttribute(attribute: Attribute) {
        val attributes = mutableAttributes ?: ArrayList<Attribute>(2).also { mutableAttributes = it }
        attributes.add(attribute)
        attributeChanged(attribute.namespace, attribute.localName, null, attribute.value)
    }

    /**
     * Removes the first attribute whose qualified name is [qualifiedName], if there is one. On an HTML element the name
     * is ASCII lowercased first.
     *
     * @throws IllegalStateException if this node is not an element
     *
     * Spec: https://dom.spec.whatwg.org/#dom-element-removeattribute
     */
    public fun removeAttribute(qualifiedName: String) {
        checkIsElement()
        removeAttributeAt(attributeIndexByName(qualifiedName))
    }

    /**
     * Removes the attribute in [namespace] with [localName], if there is one.
     *
     * @throws IllegalStateException if this node is not an element
     *
     * Spec: https://dom.spec.whatwg.org/#dom-element-removeattributens
     */
    public fun removeAttributeNS(namespace: String?, localName: String) {
        checkIsElement()
        removeAttributeAt(attributeIndexByNamespace(namespace, localName))
    }

    private fun removeAttributeAt(index: Int) {
        if (index == -1) return
        val removed = attributeList[index]
        mutableAttributes?.removeAt(index)
        attributeChanged(removed.namespace, removed.localName, removed.value, null)
    }

    private fun checkIsElement() {
        check(type == NodeType.ELEMENT) { "Only elements have attributes, and this is $this" }
    }

    /** The attribute change steps Helium models. */
    private fun attributeChanged(namespace: String?, localName: String, oldValue: String?, newValue: String?) {
        contentsChanged()
        formOwnerAttributeChanged(namespace, localName, oldValue, newValue)
        selectednessAttributeChanged(namespace, localName, oldValue, newValue)
    }

    /**
     * The value of the first attribute whose qualified name is [qualifiedName], or null. On an HTML element the name
     * is ASCII lowercased first.
     *
     * Spec: https://dom.spec.whatwg.org/#dom-element-getattribute
     */
    public fun getAttribute(qualifiedName: String): String? = attributeByName(qualifiedName)?.value

    /**
     * Spec: https://dom.spec.whatwg.org/#dom-element-getattributens
     */
    public fun getAttributeNS(namespace: String?, localName: String): String? =
        attributeList.getOrNull(attributeIndexByNamespace(namespace, localName))?.value

    /**
     * Spec: https://dom.spec.whatwg.org/#dom-element-hasattribute
     */
    public fun hasAttribute(qualifiedName: String): Boolean = attributeByName(qualifiedName) != null

    /**
     * Spec: https://dom.spec.whatwg.org/#dom-element-hasattributens
     */
    public fun hasAttributeNS(namespace: String?, localName: String): Boolean =
        attributeIndexByNamespace(namespace, localName) != -1

    /**
     * This node's children serialized as HTML, as the DOM's innerHTML getter gives them: the HTML fragment
     * serialization algorithm's output. A template element's contents are serialized in place of its children. A void
     * element, such as img, gives the empty string, and so do nodes that have no children, such as text.
     *
     * [scriptingEnabled] says whether scripting is enabled, which decides whether text in a noscript element is
     * written as is or escaped. Pass the value the tree was parsed with, [com.theakram.helium.HTMLParser]'s
     * `scriptingEnabled`. The default `true` matches the parser's default. The tree doesn't record the flag, and
     * passing `true` for a tree parsed with `false` is unsafe: the parser then decoded the noscript's text as
     * markup, so text such as `</noscript><img onerror=...>` is written unescaped, and a browser parsing the output
     * creates the img element.
     *
     * Template contents are always serialized as if scripting were disabled. The spec enables scripting only for a
     * node whose node document has a browsing context, and template contents belong to an inert document that has
     * none. Helium has no shadow DOM, so no shadow roots are serialized.
     *
     * Spec: https://html.spec.whatwg.org/multipage/parsing.html#html-fragment-serialisation-algorithm
     */
    public fun innerHtml(scriptingEnabled: Boolean = true): String =
        HtmlSerializer(scriptingEnabled).serializeChildren(this)

    /**
     * This node serialized as HTML. For an element, that is its start tag, its contents as [innerHtml] gives them,
     * and its end tag, as the DOM's outerHTML getter gives them. A void element has no contents or end tag.
     *
     * The DOM defines outerHTML only for elements. Here a text, CDATA section, comment, processing instruction or
     * doctype node is serialized as [innerHtml] serializes it in its parent, so text in a script element is written
     * as is. A document or document fragment has no markup of its own, so it is serialized as its children.
     * [scriptingEnabled] is as for [innerHtml].
     *
     * Spec: https://html.spec.whatwg.org/multipage/dynamic-markup-insertion.html#dom-element-outerhtml
     */
    public fun outerHtml(scriptingEnabled: Boolean = true): String =
        HtmlSerializer(scriptingEnabled).serializeNode(this)

    /**
     * This node and its descendants in the html5lib tree format, for debugging and tests: a line per node, attribute
     * and template contents, starting with "| " and two spaces per level of nesting.
     */
    public fun toTreeString(): String {
        val result = StringBuilder()
        // The nodes left to write, each with its depth, so that deep trees don't recurse
        val pending = ArrayDeque<Pair<TreeNode, Int>>()
        pending.addLast(this to 0)
        while (pending.isNotEmpty()) {
            val (node, nodeDepth) = pending.removeLast()
            result.startTreeLine(nodeDepth).append(node.treeStringLabel())

            if (node.type == NodeType.ELEMENT) {
                // Sorted by the printed name, as html5lib-tests expects
                node.attributeList
                    .map { (if (it.prefix != null) "${it.prefix} ${it.localName}" else it.localName) to it.value }
                    .sortedBy { it.first }
                    .forEach { (name, value) ->
                        result.startTreeLine(nodeDepth + 1).append(name).append("=\"").append(value).append('"')
                    }
            }

            // The last one added is written first, so a template's contents come before its children
            for (index in node.childList.indices.reversed()) pending.addLast(node.childList[index] to nodeDepth + 1)
            val contents = node.templateContent
            if (node.isTemplate && contents != null) {
                result.startTreeLine(nodeDepth + 1).append("content")
                for (index in contents.childList.indices.reversed()) {
                    pending.addLast(contents.childList[index] to nodeDepth + 2)
                }
            }
        }
        return result.toString()
    }

    private fun StringBuilder.startTreeLine(depth: Int): StringBuilder {
        if (isNotEmpty()) append('\n')
        append("| ")
        repeat(depth) { append("  ") }
        return this
    }

    /**
     * This node alone on one line, for debugging, such as `<p id="a">` for an element or `"b"` for text. It leaves out
     * an element's other attributes and cuts off what is long. Use [toTreeString] or [outerHtml] for the whole tree.
     */
    override fun toString(): String {
        // One more character than fits is enough to tell that it is cut off, and spares copying long data. This doesn't
        // read [data], since that would stop the parser from appending to the builder.
        var label = treeStringLabel(dataOrBuilder?.take(MAX_STRING_LENGTH + 1)?.toString())
        val id = if (type == NodeType.ELEMENT) getAttributeNS(null, "id")?.take(MAX_STRING_LENGTH + 1) else null
        if (id != null) label = "${label.dropLast(1)} id=\"$id\">"
        label = label.replace("\n", "\\n").replace("\r", "\\r")
        if (label.length <= MAX_STRING_LENGTH) return label
        val end = if (label[MAX_STRING_LENGTH - 1].isHighSurrogate()) MAX_STRING_LENGTH - 1 else MAX_STRING_LENGTH
        return label.substring(0, end) + "…"
    }

    private fun treeStringLabel(data: String? = this.data): String = when (type) {
        NodeType.DOCUMENT -> "#document"
        NodeType.DOCUMENT_TYPE ->
            if (publicId.isNullOrEmpty() && systemId.isNullOrEmpty()) {
                "<!DOCTYPE $localName>"
            } else {
                "<!DOCTYPE $localName \"${publicId.orEmpty()}\" \"${systemId.orEmpty()}\">"
            }
        NodeType.ELEMENT -> {
            val namespacePrefix = when (namespace) {
                Namespaces.SVG -> "svg "
                Namespaces.MATHML -> "math "
                else -> ""
            }
            "<$namespacePrefix$name>"
        }
        NodeType.TEXT -> "\"$data\""
        NodeType.COMMENT -> "<!-- $data -->"
        NodeType.PROCESSING_INSTRUCTION -> "<?$name $data?>"
        NodeType.CDATA_SECTION -> "<![CDATA[$data]]>"
        NodeType.DOCUMENT_FRAGMENT -> "#document-fragment"
    }

    public companion object {
        /** The most characters of a node that [toString] gives. */
        private const val MAX_STRING_LENGTH = 80

        private const val HIERARCHY_REQUEST_ERROR =
            "HierarchyRequestError: a node can't be inserted into itself or its descendants"

        /**
         * Spec: https://html.spec.whatwg.org/multipage/scripting.html#appropriate-template-contents-owner-document
         *
         * A template created on its own has no node document, so its contents get a new inert document.
         */
        internal fun appropriateTemplateContentsOwnerDocument(document: TreeNode?): TreeNode {
            if (document != null && document.isInertTemplateDocument) return document
            document?.associatedInertTemplateDocument?.let { return it }
            val newDocument = createDocument().also { it.isInertTemplateDocument = true }
            document?.associatedInertTemplateDocument = newDocument
            return newDocument
        }

        public fun createDocument(quirksMode: QuirksMode = QuirksMode.NO_QUIRKS): TreeNode {
            return TreeNode(
                type = NodeType.DOCUMENT,
                quirksMode = quirksMode
            )
        }

        /**
         * Creates an element with a copy of [attributes]. The names are used as they are, without lowercasing them.
         *
         * The parser can create attributes with names that this rejects, such as `=a`.
         *
         * @throws IllegalArgumentException if [localName] is not a valid element local name, or [prefix] or the name of
         * an attribute is not valid (the DOM's "InvalidCharacterError")
         *
         * Spec: https://dom.spec.whatwg.org/#valid-element-local-name
         */
        public fun createElement(
            localName: String,
            namespace: String? = Namespaces.HTML,
            prefix: String? = null,
            attributes: List<Attribute> = emptyList()
        ): TreeNode {
            require(isValidElementLocalName(localName)) {
                "InvalidCharacterError: \"$localName\" is not a valid element local name"
            }
            requireValidPrefix(prefix)
            for (attribute in attributes) requireValidAttributeName(attribute.prefix, attribute.localName)
            return createElementUnchecked(localName, namespace, prefix, attributes)
        }

        /** [createElement] without checking the names, for the parser and for cloning what it created. */
        internal fun createElementUnchecked(
            localName: String,
            namespace: String?,
            prefix: String? = null,
            attributes: List<Attribute>
        ): TreeNode {
            val element = TreeNode(
                type = NodeType.ELEMENT,
                namespace = namespace,
                localName = localName,
                prefix = prefix,
                attributes = attributes
            )
            // Per spec, template elements have a content property that is a DocumentFragment
            if (namespace == Namespaces.HTML && localName == "template") {
                element.templateContent = createDocumentFragment()
            }
            // "Except where otherwise specified, when the element is created, its selectedness must be set to true if
            // the element has a selected attribute."
            if (element.isHtmlElement("option") &&
                element.attributeList.any { it.namespace == null && it.localName == "selected" }
            ) {
                element.selectedness = true
            }
            return element
        }

        public fun createText(data: String): TreeNode {
            return TreeNode(type = NodeType.TEXT, data = data)
        }

        public fun createComment(data: String): TreeNode {
            return TreeNode(type = NodeType.COMMENT, data = data)
        }

        /**
         * Creates a processing instruction; [target] is stored as its [localName], as [name] reports it.
         *
         * @throws IllegalArgumentException if [target] is not an XML name or [data] contains `?>` (the DOM's
         * "InvalidCharacterError")
         *
         * Spec: https://dom.spec.whatwg.org/#dom-document-createprocessinginstruction
         */
        public fun createProcessingInstruction(target: String, data: String): TreeNode {
            require(ProcessingInstructionAttributes.endOfName(target, 0) == target.length) {
                "InvalidCharacterError: \"$target\" is not a valid processing instruction target"
            }
            require("?>" !in data) { "InvalidCharacterError: the data of a processing instruction can't contain \"?>\"" }
            return TreeNode(type = NodeType.PROCESSING_INSTRUCTION, localName = target, data = data)
        }

        /**
         * Creates a doctype.
         *
         * @throws IllegalArgumentException if [name] contains ASCII whitespace, a NULL or `>` (the DOM's
         * "InvalidCharacterError")
         *
         * Spec: https://dom.spec.whatwg.org/#dom-domimplementation-createdocumenttype
         */
        public fun createDocumentType(
            name: String,
            publicId: String? = null,
            systemId: String? = null
        ): TreeNode {
            require(isValidDoctypeName(name)) { "InvalidCharacterError: \"$name\" is not a valid doctype name" }
            return TreeNode(
                type = NodeType.DOCUMENT_TYPE,
                localName = name,
                publicId = publicId,
                systemId = systemId
            )
        }

        public fun createDocumentFragment(): TreeNode {
            return TreeNode(type = NodeType.DOCUMENT_FRAGMENT)
        }
    }
}