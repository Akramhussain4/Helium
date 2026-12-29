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

package com.theakram.helium.treebuilder

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode

/** Distinct ints in increasing order. Adding and removing the last one takes constant time. */
internal class SortedInts {
    private var values = IntArray(INITIAL_CAPACITY)
    var size: Int = 0
        private set

    operator fun get(index: Int): Int = values[index]

    /** The last int, which is the largest, or -1 if there is none. */
    fun lastOrMinusOne(): Int = if (size == 0) -1 else values[size - 1]

    fun add(value: Int) {
        if (size == values.size) values = values.copyOf(size * 2)
        if (value > lastOrMinusOne()) {
            values[size] = value
        } else {
            val index = -indexOf(value) - 1
            values.copyInto(values, index + 1, index, size)
            values[index] = value
        }
        size++
    }

    fun remove(value: Int) = removeAt(if (value == lastOrMinusOne()) size - 1 else indexOf(value))

    fun removeAt(index: Int) {
        if (index != size - 1) values.copyInto(values, index, index + 1, size)
        size--
    }

    /** Replaces [value] with [newValue], which no other int is between. */
    fun replace(value: Int, newValue: Int) {
        values[if (value == lastOrMinusOne()) size - 1 else indexOf(value)] = newValue
    }

    /** The index of [value], or, if it isn't there, -(the index it would be added at) - 1. */
    fun indexOf(value: Int): Int {
        var low = 0
        var high = size - 1
        while (low <= high) {
            val middle = (low + high) ushr 1
            when {
                values[middle] < value -> low = middle + 1
                values[middle] > value -> high = middle - 1
                else -> return middle
            }
        }
        return -low - 1
    }

    fun clear() {
        size = 0
    }

    private companion object {
        const val INITIAL_CAPACITY = 4
    }
}

/**
 * Where on the stack of open elements the last element of each kind is, so that the steps that go through the stack
 * for one needn't: an input can have any number of open elements and tokens with such steps.
 *
 * An open element has a rank, a non-negative int greater than those of the elements above it on the stack, which is
 * all these steps compare. Unlike its index, its rank stays the same when an element above it is removed.
 */
internal class OpenElementRanks {

    /** The open HTML elements with the same tag name, or the open elements in any other or no namespace with it. */
    class Kind(
        val isForeign: Boolean,
        /** Whether they are HTML elements in the special category other than address, div and p. */
        val stopsListItemSearch: Boolean,
        /** Whether steps look for one of them itself, not by its name: formatting elements and forms. */
        val isLookedUp: Boolean
    ) {
        val ranks = SortedInts()
    }

    private val htmlKinds = HashMap<String, Kind>()
    private val foreignKinds = HashMap<String, Kind>()

    private val foreign = SortedInts()
    private val foreignSpecial = SortedInts()
    private val integrationPoints = SortedInts()
    private val specialExceptAddressDivOrP = SortedInts()

    /** The ranks of the elements that steps look for themselves, but only from [FIRST_RANK_LOOKED_UP] on. */
    private val lookedUpElements = HashMap<TreeNode, Int>()

    private fun kindOf(element: TreeNode): Kind {
        val name = checkNotNull(element.localName) { "The stack of open elements only holds elements" }
        return if (element.namespace == Namespaces.HTML) {
            htmlKinds.getOrPut(name) {
                Kind(
                    isForeign = false,
                    stopsListItemSearch = name !in ADDRESS_DIV_P &&
                            name in TreeConstructionConstants.HTML_SPECIAL_ELEMENTS,
                    isLookedUp = name in TreeConstructionConstants.FORMATTING_ELEMENTS || name == "form"
                )
            }
        } else {
            foreignKinds.getOrPut(name) {
                Kind(isForeign = true, stopsListItemSearch = false, isLookedUp = false)
            }
        }
    }

    /** Calls [action] with each list that the rank of [element], whose kind is [kind], is in. */
    private inline fun forEachListOf(element: TreeNode, kind: Kind, action: (SortedInts) -> Unit) {
        action(kind.ranks)
        if (kind.stopsListItemSearch) action(specialExceptAddressDivOrP)
        if (kind.isForeign) {
            action(foreign)
            if (IntegrationPoints.isMathMLTextIntegrationPoint(element) ||
                IntegrationPoints.isHTMLIntegrationPoint(element)
            ) {
                action(integrationPoints)
            }
            if (TreeConstructionConstants.isSpecialElement(element)) {
                action(foreignSpecial)
                action(specialExceptAddressDivOrP)
            }
        }
    }

    /** Adds [element] and returns its kind, which the other functions take so as not to look it up again. */
    fun add(element: TreeNode, rank: Int): Kind {
        val kind = kindOf(element)
        forEachListOf(element, kind) { it.add(rank) }
        if (kind.isLookedUp && rank >= FIRST_RANK_LOOKED_UP) lookedUpElements[element] = rank
        return kind
    }

    fun remove(element: TreeNode, kind: Kind, rank: Int) {
        forEachListOf(element, kind) { it.remove(rank) }
        if (kind.isLookedUp && rank >= FIRST_RANK_LOOKED_UP) lookedUpElements.remove(element)
    }

    /** Changes the rank of [element] from [rank] to [newRank], a lesser one that no other element's rank is between. */
    fun move(element: TreeNode, kind: Kind, rank: Int, newRank: Int) {
        forEachListOf(element, kind) { it.replace(rank, newRank) }
        if (kind.isLookedUp && rank >= FIRST_RANK_LOOKED_UP) {
            if (newRank >= FIRST_RANK_LOOKED_UP) {
                lookedUpElements[element] = newRank
            } else {
                lookedUpElements.remove(element)
            }
        }
    }

    fun clear() {
        htmlKinds.clear()
        foreignKinds.clear()
        foreign.clear()
        foreignSpecial.clear()
        integrationPoints.clear()
        specialExceptAddressDivOrP.clear()
        lookedUpElements.clear()
    }

    /**
     * The rank of [element], or -1 if it isn't on the stack, isn't an element that steps look for itself, or has a
     * rank less than [FIRST_RANK_LOOKED_UP].
     */
    fun rankOf(element: TreeNode): Int =
        if (lookedUpElements.isEmpty()) -1 else lookedUpElements[element] ?: -1

    /**
     * Whether steps look for elements like [element] themselves, so that, if it is on the stack and [rankOf] doesn't
     * know it, its rank is less than [FIRST_RANK_LOOKED_UP]. No element of a kind that isn't known is on the stack.
     */
    fun isLookedUp(element: TreeNode): Boolean =
        element.namespace == Namespaces.HTML && htmlKinds[element.localName]?.isLookedUp ?: true

    /** How many elements that aren't HTML elements are on the stack from the element whose rank is [rank] on. */
    fun countOfForeignFrom(rank: Int): Int {
        val index = foreign.indexOf(rank)
        // Negative if the element whose rank it is, is an HTML element
        return foreign.size - if (index >= 0) index else -index - 1
    }

    /** How many HTML elements named [tagName] are on the stack. */
    fun countOfHtml(tagName: String): Int = htmlKinds[tagName]?.ranks?.size ?: 0

    // Each of these is the rank of the last such element on the stack, or -1 if there is none

    fun lastHtml(tagName: String): Int = htmlKinds[tagName]?.ranks?.lastOrMinusOne() ?: -1

    fun lastHtml(tagNames: Set<String>): Int = tagNames.maxOf { lastHtml(it) }

    /** An element that isn't an HTML element and whose local name is [localName]. */
    fun lastForeign(localName: String): Int = foreignKinds[localName]?.ranks?.lastOrMinusOne() ?: -1

    /** A MathML or SVG element in the special category. Those are also the ones every scope but table scope ends at. */
    fun lastForeignSpecial(): Int = foreignSpecial.lastOrMinusOne()

    /** A MathML text integration point or an HTML integration point. */
    fun lastIntegrationPoint(): Int = integrationPoints.lastOrMinusOne()

    fun lastSpecial(): Int = maxOf(lastSpecialExceptAddressDivOrP(), lastHtml(ADDRESS_DIV_P))

    fun lastSpecialExceptAddressDivOrP(): Int = specialExceptAddressDivOrP.lastOrMinusOne()

    companion object {
        /**
         * An element with a lesser rank has a lesser index too, so going through that many is enough to find it, which
         * is faster than a map in the ordinary documents where no element has a greater one.
         */
        const val FIRST_RANK_LOOKED_UP = 256

        private val ADDRESS_DIV_P = setOf("address", "div", "p")
    }
}
