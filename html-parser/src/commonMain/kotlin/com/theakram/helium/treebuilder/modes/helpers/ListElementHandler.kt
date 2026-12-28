/*
 * MIT License
 *
 * Copyright (c) 2023-2026 Mohammed Akram Hussain
 * Website: https://theakram.com
 */

package com.theakram.helium.treebuilder.modes.helpers

import com.theakram.helium.tree.Attribute
import com.theakram.helium.treebuilder.InsertionModeTransition
import com.theakram.helium.treebuilder.TreeBuilder
import com.theakram.helium.treebuilder.continueInCurrentMode

internal object ListElementHandler {

    /** A start tag whose tag name is "li". */
    fun handleLiStartTag(treeBuilder: TreeBuilder, attributes: List<Attribute>): InsertionModeTransition {
        // Step 1:
        treeBuilder.setFramesetNotOk()

        // Steps 2-5:
        if (isReachedGoingUp(treeBuilder, "li")) closeListItem(treeBuilder, "li")

        // Step 6: Done
        if (treeBuilder.hasElementInButtonScope("p")) {
            InBodyHelpers.closePElement(treeBuilder)
        }

        // Step 7:
        treeBuilder.insertElement("li", attributes = attributes)
        return continueInCurrentMode()
    }

    /** A start tag whose tag name, [tagName], is one of: "dd", "dt". */
    fun handleDdDtStartTag(
        treeBuilder: TreeBuilder,
        tagName: String,
        attributes: List<Attribute>
    ): InsertionModeTransition {
        // Step 1:
        treeBuilder.setFramesetNotOk()

        // Steps 2-6:
        if (isReachedGoingUp(treeBuilder, "dd")) {
            closeListItem(treeBuilder, "dd")
        } else if (isReachedGoingUp(treeBuilder, "dt")) {
            closeListItem(treeBuilder, "dt")
        }

        // Step 7: Done
        if (treeBuilder.hasElementInButtonScope("p")) {
            InBodyHelpers.closePElement(treeBuilder)
        }

        // Step 8:
        treeBuilder.insertElement(tagName, attributes = attributes)
        return continueInCurrentMode()
    }

    /** An end tag whose tag name is "li". */
    fun handleLiEndTag(treeBuilder: TreeBuilder): InsertionModeTransition {
        if (!treeBuilder.hasElementInListItemScope("li")) {
            treeBuilder.parseError()
            return continueInCurrentMode()
        }

        closeListItem(treeBuilder, "li")
        return continueInCurrentMode()
    }

    /** An end tag whose tag name, [tagName], is one of: "dd", "dt". */
    fun handleDdDtEndTag(treeBuilder: TreeBuilder, tagName: String): InsertionModeTransition {
        if (!treeBuilder.hasElementInScope(tagName)) {
            treeBuilder.parseError()
            return continueInCurrentMode()
        }

        closeListItem(treeBuilder, tagName)
        return continueInCurrentMode()
    }

    // The substeps shared by the li, dd and dt start and end tags: generate implied end tags, except for HTML
    // elements with the tag name; if the current node is not such an element, this is a parse error; pop elements
    // until one has been popped
    private fun closeListItem(treeBuilder: TreeBuilder, tagName: String) {
        InBodyHelpers.generateImpliedEndTags(treeBuilder, except = tagName)
        if (!InBodyHelpers.isHtmlElement(treeBuilder.currentNode, tagName)) {
            treeBuilder.parseError()
        }
        treeBuilder.popUntil(tagName)
    }

    // Whether the loops of the li, dd and dt start tags, which go up the stack from the current node, reach an HTML
    // element with the tag name before one that ends them: an element in the special category that isn't an address,
    // div, or p element. The li, dd and dt elements are such elements themselves, so the loops never get past the last
    // one, which there always is, since the html element is one too.
    private fun isReachedGoingUp(treeBuilder: TreeBuilder, tagName: String): Boolean =
        treeBuilder.openElementRanks.lastHtml(tagName) ==
                treeBuilder.openElementRanks.lastSpecialExceptAddressDivOrP()
}
