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

import com.theakram.helium.tree.Attribute
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode

/**
 * Matches elements against selectors. It remembers results, so it must not be used again after the tree changes.
 *
 * Spec: https://drafts.csswg.org/selectors-4/#match-a-selector-against-an-element
 */
internal class Matcher(private val scope: TreeNode) {
    private val isQuirks = rootOf(scope).quirksMode == QuirksMode.QUIRKS
    private val state = HtmlState()

    /** For each combinator, whether searching from a node finds an element that the selector before it matches. */
    private val searches = HashMap<Part, HashMap<TreeNode, Boolean>>()

    /** Siblings share a parent, so whether it or an element beside it matches is asked many times. */
    private val compoundMatches = HashMap<Part, HashMap<TreeNode, Boolean>>()
    private val previousElements = HashMap<TreeNode, TreeNode?>()
    private val indices = HashMap<SimpleSelector.Nth, HashMap<TreeNode, Int>>()

    fun matchesAny(selectors: List<ComplexSelector>, element: TreeNode): Boolean = selectors.any { matches(it, element) }

    /**
     * Goes from right to left and takes the nearest candidate for each combinator. When that leads nowhere, only two
     * choices are worth changing: the last preceding sibling taken, as long as the search hasn't left its parent, and
     * the last ancestor taken. Any earlier choice would only leave fewer candidates.
     */
    private fun matches(selector: ComplexSelector, element: TreeNode): Boolean {
        if (selector.selectsPseudoElement) return false
        val parts = selector.parts
        if (!matchesCompound(parts.last().compound, element)) return false

        var index = parts.lastIndex
        var current = element
        var siblingChoice: Choice? = null
        var ancestorChoice: Choice? = null
        val visited = ArrayList<Choice>()
        val visitedSiblings = ArrayList<Choice>()

        fun finish(result: Boolean): Boolean {
            visited.forEach { remember(parts[it.index], it.node, result) }
            visitedSiblings.forEach { remember(parts[it.index], it.node, result) }
            return result
        }

        while (index > 0) {
            val part = parts[index]
            val combinator = part.combinator!!
            val known = when (combinator) {
                Combinator.DESCENDANT, Combinator.SUBSEQUENT_SIBLING -> searches[part]?.get(current)
                else -> null
            }
            if (known == true) return finish(true)
            val candidate = if (known == false) null else when (combinator) {
                Combinator.DESCENDANT, Combinator.CHILD -> parentOf(current)
                else -> nearestPreviousElement(current)
            }
            if (known == null && combinator == Combinator.DESCENDANT) visited.add(Choice(index, current))
            if (known == null && combinator == Combinator.SUBSEQUENT_SIBLING) visitedSiblings.add(Choice(index, current))

            if (candidate != null && matchesCandidate(parts[index - 1], candidate)) {
                when (combinator) {
                    Combinator.DESCENDANT -> {
                        ancestorChoice = Choice(index, candidate)
                        siblingChoice = null
                        visited.addAll(visitedSiblings)
                        visitedSiblings.clear()
                    }
                    Combinator.CHILD -> siblingChoice = null
                    Combinator.SUBSEQUENT_SIBLING -> siblingChoice = Choice(index, candidate)
                    Combinator.NEXT_SIBLING -> {}
                }
                current = candidate
                index--
                continue
            }

            val retry: Choice
            if (combinator == Combinator.DESCENDANT || combinator == Combinator.SUBSEQUENT_SIBLING) {
                if (candidate != null) {
                    current = candidate
                    continue
                }
                if (combinator == Combinator.DESCENDANT) return finish(false)
                retry = ancestorChoice ?: return finish(false)
            } else if (combinator == Combinator.NEXT_SIBLING && siblingChoice != null) {
                retry = siblingChoice
            } else {
                retry = ancestorChoice ?: return finish(false)
            }
            if (retry === ancestorChoice) {
                visitedSiblings.forEach { remember(parts[it.index], it.node, false) }
                visitedSiblings.clear()
            }
            siblingChoice = null
            index = retry.index
            current = retry.node
        }
        return finish(true)
    }

    private class Choice(val index: Int, val node: TreeNode)

    private fun remember(part: Part, node: TreeNode, result: Boolean) {
        searches.getOrPut(part) { HashMap() }[node] = result
    }

    private fun matchesCandidate(part: Part, node: TreeNode): Boolean =
        compoundMatches.getOrPut(part) { HashMap() }.getOrPut(node) { matchesCompound(part.compound, node) }

    private fun matchesCompound(compound: List<SimpleSelector>, node: TreeNode): Boolean {
        if (node.type != NodeType.ELEMENT && !canMatchVirtualRoot(compound)) return false
        return compound.all { matchesSimple(it, node) }
    }

    /**
     * A document fragment that is the scoping root is featureless, so only some selectors can match it.
     *
     * Spec: https://drafts.csswg.org/selectors-4/#featureless
     */
    private fun canMatchVirtualRoot(compound: List<SimpleSelector>): Boolean {
        fun canMatch(selector: SimpleSelector): Boolean = when (selector) {
            is SimpleSelector.Scope -> true
            is SimpleSelector.Is -> selector.selectors.any { canMatchVirtualRoot(it.parts.last().compound) }
            is SimpleSelector.Not -> selector.selectors.any { canMatchVirtualRoot(it.parts.last().compound) }
            else -> false
        }
        return compound.all { it is SimpleSelector.Has || canMatch(it) } && compound.any { it !is SimpleSelector.Has }
    }

    private fun matchesSimple(selector: SimpleSelector, element: TreeNode): Boolean = when (selector) {
        is SimpleSelector.Type -> matchesType(selector, element)
        is SimpleSelector.Id -> element.getAttributeNS(null, "id")?.let { sameName(it, selector.id) } == true
        is SimpleSelector.Class -> element.getAttributeNS(null, "class")
            ?.let { includes(it, selector.name, ignoreCase = isQuirks) } == true
        is SimpleSelector.Attribute -> matchesAttribute(selector, element)
        is SimpleSelector.Scope -> if (scope.type == NodeType.DOCUMENT) isRoot(element) else element === scope
        is SimpleSelector.Is -> matchesAny(selector.selectors, element)
        is SimpleSelector.Not -> !matchesAny(selector.selectors, element)
        is SimpleSelector.Has -> selector.selectors.any { matchesRelative(it.parts, element) }
        is SimpleSelector.Nth -> matchesNth(selector, element)
        is SimpleSelector.Lang -> selector.ranges.any { state.matchesLanguage(element, it) }
        is SimpleSelector.Dir -> when (selector.direction) {
            "ltr" -> state.isLeftToRight(element)
            "rtl" -> !state.isLeftToRight(element)
            else -> false
        }
        is SimpleSelector.Heading -> state.headingLevel(element) in selector.levels
        is SimpleSelector.PseudoClass -> matchesPseudoClass(selector.name, element)
    }

    private fun matchesPseudoClass(name: String, element: TreeNode): Boolean = when (name) {
        "root" -> isRoot(element)
        "empty" -> isEmpty(element)
        "only-child" -> previousElement(element) == null && nextElement(element) == null
        "only-of-type" -> matchesNth(onlyFirst, element) && matchesNth(onlyLast, element)
        "link", "any-link" -> state.isLink(element)
        "defined" -> state.isDefined(element)
        "open" -> state.isOpen(element)
        "paused" -> state.isPaused(element)
        "muted" -> state.isMuted(element)
        "enabled" -> state.isEnabled(element)
        "disabled" -> state.isDisabled(element)
        "read-only" -> state.isReadOnly(element)
        "read-write" -> state.isReadWrite(element)
        "placeholder-shown" -> state.isPlaceholderShown(element)
        "default" -> state.isDefault(element)
        "checked" -> state.isChecked(element)
        "unchecked" -> state.isUnchecked(element)
        "indeterminate" -> state.isIndeterminate(element)
        "valid" -> state.validity(element) == true
        "invalid" -> state.validity(element) == false
        "in-range" -> state.isInRange(element)
        "out-of-range" -> state.isOutOfRange(element)
        "required" -> state.isRequired(element)
        "optional" -> state.isOptional(element)
        "heading" -> state.headingLevel(element) != null
        // The others depend on a user, a page being shown or scripts. The module's README lists them.
        else -> false
    }

    private fun matchesType(selector: SimpleSelector.Type, element: TreeNode): Boolean {
        if (selector.noNamespace && element.namespace != null) return false
        val name = selector.name ?: return true
        return element.localName == if (isHtml(element)) name.lowercase else name.original
    }

    private fun matchesAttribute(selector: SimpleSelector.Attribute, element: TreeNode): Boolean {
        val name = if (isHtml(element)) selector.name.lowercase else selector.name.original
        if (!selector.anyNamespace) {
            return element.getAttributeNS(null, name)?.let { matchesValue(selector, element, it, name) } == true
        }
        return element.attributes.any {
            it.localName == name && matchesValue(selector, element, it.value, caseName(it))
        }
    }

    private fun caseName(attribute: Attribute) = if (attribute.namespace == null) attribute.localName else ""

    private fun matchesValue(
        selector: SimpleSelector.Attribute,
        element: TreeNode,
        actual: String,
        name: String
    ): Boolean {
        if (selector.matcher == AttributeMatcher.EXISTS) return true
        val ignoreCase = when (selector.caseFlag) {
            CaseFlag.INSENSITIVE -> true
            CaseFlag.SENSITIVE -> false
            CaseFlag.NONE -> isHtml(element) && name in caseInsensitiveAttributes
        }
        val value = if (ignoreCase) actual.asciiLowercase() else actual
        val expected = if (ignoreCase) selector.value.asciiLowercase() else selector.value
        return when (selector.matcher) {
            AttributeMatcher.EXISTS -> true
            AttributeMatcher.EQUALS -> value == expected
            AttributeMatcher.INCLUDES -> includes(value, expected, ignoreCase = false)
            AttributeMatcher.DASH -> value.startsWith(expected) &&
                (value.length == expected.length || value[expected.length] == '-')
            AttributeMatcher.PREFIX -> expected.isNotEmpty() && value.startsWith(expected)
            AttributeMatcher.SUFFIX -> expected.isNotEmpty() && value.endsWith(expected)
            AttributeMatcher.SUBSTRING -> expected.isNotEmpty() && value.contains(expected)
        }
    }

    private fun sameName(a: String, b: String) = a == b || isQuirks && a.asciiLowercase() == b.asciiLowercase()

    /** Whether the whitespace-separated list [value] contains [word]. */
    private fun includes(value: String, word: String, ignoreCase: Boolean): Boolean {
        if (word.isEmpty()) return false
        val list = if (ignoreCase) value.asciiLowercase() else value
        val expected = if (ignoreCase) word.asciiLowercase() else word
        var start = 0
        while (start < list.length) {
            var end = start
            while (end < list.length && !isSpace(list[end])) end++
            if (end - start == expected.length && list.startsWith(expected, start)) return true
            start = end + 1
        }
        return false
    }

    private fun isSpace(c: Char) = c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u000C'

    private fun isRoot(element: TreeNode) = element.parent?.type == NodeType.DOCUMENT

    // https://drafts.csswg.org/selectors-4/#the-empty-pseudo
    private fun isEmpty(element: TreeNode): Boolean = element.children.all { child ->
        when (child.type) {
            NodeType.ELEMENT -> false
            NodeType.TEXT, NodeType.CDATA_SECTION ->
                child.data.orEmpty().all { it == ' ' || it == '\t' || it == '\n' || it == '\r' }
            else -> true
        }
    }

    private fun matchesNth(selector: SimpleSelector.Nth, element: TreeNode): Boolean {
        val known = indices.getOrPut(selector) { HashMap() }
        val index = known[element] ?: run {
            countSiblings(selector, element, known)
            known.getValue(element)
        }
        if (index == 0) return false
        // Long, since the difference between two integers may not fit in an Int
        val distance = index.toLong() - selector.offset
        return if (selector.step == 0) distance == 0L else distance % selector.step == 0L && distance / selector.step >= 0
    }

    /** Stores the index of every sibling at once, with 0 for those that don't match the `of` part. */
    private fun countSiblings(selector: SimpleSelector.Nth, element: TreeNode, known: HashMap<TreeNode, Int>) {
        val siblings = element.parent?.children ?: listOf(element)
        var count = 0
        val typeCounts = HashMap<Pair<String?, String?>, Int>()
        for (i in siblings.indices) {
            val sibling = siblings[if (selector.fromEnd) siblings.lastIndex - i else i]
            if (sibling.type != NodeType.ELEMENT) continue
            known[sibling] = when {
                selector.ofType -> {
                    val type = sibling.namespace to sibling.localName
                    (typeCounts[type] ?: 0).plus(1).also { typeCounts[type] = it }
                }
                selector.of == null || matchesAny(selector.of, sibling) -> ++count
                else -> 0
            }
        }
    }

    /**
     * Whether some element matches [parts], starting from [anchor]. Each step searches from the element found by the
     * one before it. What a search finds doesn't depend on the anchor, so elements aren't searched twice.
     *
     * Spec: https://drafts.csswg.org/selectors-4/#relational
     */
    private fun matchesRelative(parts: List<Part>, anchor: TreeNode): Boolean {
        fun known(index: Int, node: TreeNode) = searches[parts[index]]?.get(node)
        known(0, anchor)?.let { return it }

        val stack = arrayListOf(Search(parts[0], anchor))
        while (stack.isNotEmpty()) {
            val search = stack.last()
            val candidate = search.next()
            var found = search.reachedKnownMatch
            if (candidate == null && !found) {
                stack.removeAt(stack.lastIndex)
                continue
            }
            if (candidate != null && matchesCompound(search.part.compound, candidate)) {
                val next = if (stack.size < parts.size) known(stack.size, candidate) else true
                if (next == null) stack.add(Search(parts[stack.size], candidate))
                found = next == true
            }
            if (found) {
                stack.forEach { it.succeed() }
                return true
            }
        }
        return false
    }

    /** Finds the elements that [part]'s combinator reaches from a node, and remembers which searches fail. */
    private inner class Search(val part: Part, from: TreeNode) {
        /** The nodes a search from which would find what this one finds next: ancestors, or preceding siblings. */
        private val path = arrayListOf(from)
        private val childIndex = arrayListOf(0)
        private var isFirst = true
        private var last: TreeNode? = null

        var reachedKnownMatch = false
            private set

        fun next(): TreeNode? {
            last = when (part.combinator!!) {
                Combinator.DESCENDANT -> nextDescendant()
                Combinator.CHILD -> nextChild()
                Combinator.NEXT_SIBLING -> if (isFirst) nextElement(path[0]) else null
                Combinator.SUBSEQUENT_SIBLING -> nextSibling()
            }
            isFirst = false
            if (last == null && !reachedKnownMatch) path.forEach { remember(part, it, false) }
            return last
        }

        fun succeed() = path.forEach { if (it !== last) remember(part, it, true) }

        private fun nextChild(): TreeNode? {
            val children = path.last().children
            while (childIndex.last() < children.size) {
                val child = children[childIndex[childIndex.lastIndex]++]
                if (child.type == NodeType.ELEMENT) return child
            }
            return null
        }

        private fun nextDescendant(): TreeNode? {
            while (path.isNotEmpty()) {
                val known = if (childIndex.last() == 0) searches[part]?.get(path.last()) else null
                if (known == true) {
                    reachedKnownMatch = true
                    return null
                }
                val child = if (known == false) null else nextChild()
                if (child != null) {
                    path.add(child)
                    childIndex.add(0)
                    return child
                }
                remember(part, path.removeAt(path.lastIndex), false)
                childIndex.removeAt(childIndex.lastIndex)
            }
            return null
        }

        private fun nextSibling(): TreeNode? {
            val current = path.last()
            when (if (isFirst) null else searches[part]?.get(current)) {
                true -> reachedKnownMatch = true
                false -> {}
                null -> return nextElement(current)?.also { path.add(it) }
            }
            return null
        }
    }

    private fun parentOf(node: TreeNode): TreeNode? = node.parent?.takeIf {
        it.type == NodeType.ELEMENT || it === scope && it.type == NodeType.DOCUMENT_FRAGMENT
    }

    private fun nearestPreviousElement(element: TreeNode): TreeNode? {
        if (element !in previousElements) previousElements[element] = previousElement(element)
        return previousElements[element]
    }

    private fun previousElement(element: TreeNode): TreeNode? {
        var sibling = element.previousSibling
        while (sibling != null && sibling.type != NodeType.ELEMENT) sibling = sibling.previousSibling
        return sibling
    }

    private fun nextElement(element: TreeNode): TreeNode? {
        var sibling = element.nextSibling
        while (sibling != null && sibling.type != NodeType.ELEMENT) sibling = sibling.nextSibling
        return sibling
    }

    private fun isHtml(element: TreeNode) = element.namespace == Namespaces.HTML

    private fun rootOf(node: TreeNode): TreeNode {
        var root = node
        while (true) root = root.parent ?: return root
    }

    private companion object {
        val onlyFirst = SimpleSelector.Nth(0, 1, ofType = true)
        val onlyLast = SimpleSelector.Nth(0, 1, fromEnd = true, ofType = true)

        // https://html.spec.whatwg.org/multipage/semantics-other.html#case-sensitivity-of-selectors
        val caseInsensitiveAttributes = setOf(
            "accept", "accept-charset", "align", "alink", "axis", "bgcolor", "charset", "checked", "clear", "codetype",
            "color", "compact", "declare", "defer", "dir", "direction", "disabled", "enctype", "face", "frame",
            "hreflang", "http-equiv", "lang", "language", "link", "media", "method", "multiple", "nohref", "noresize",
            "noshade", "nowrap", "readonly", "rel", "rev", "rules", "scope", "scrolling", "selected", "shape", "target",
            "text", "type", "valign", "valuetype", "vlink"
        )
    }
}
