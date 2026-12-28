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

package com.theakram.helium.treebuilder.modes

import com.theakram.helium.tokenization.Token
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.treebuilder.InsertionLocation
import com.theakram.helium.treebuilder.InsertionMode
import com.theakram.helium.treebuilder.InsertionModeTransition
import com.theakram.helium.treebuilder.TreeBuilder
import com.theakram.helium.treebuilder.continueInCurrentMode
import com.theakram.helium.treebuilder.modes.helpers.InHeadHelpers
import com.theakram.helium.treebuilder.reprocessIn
import com.theakram.helium.treebuilder.switchTo
import com.theakram.helium.util.isAsciiWhitespace

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#the-before-html-insertion-mode
 */
internal object BeforeHTML : InsertionMode {
    override fun process(token: Token, treeBuilder: TreeBuilder): InsertionModeTransition {
        return when (token) {
            is Token.DocType -> {
                treeBuilder.parseError()
                continueInCurrentMode()
            }

            is Token.Comment -> {
                treeBuilder.insertComment(token.data, InsertionLocation(treeBuilder.document, null))
                continueInCurrentMode()
            }

            is Token.ProcessingInstruction -> {
                treeBuilder.insertProcessingInstruction(token.target, token.data, InsertionLocation(treeBuilder.document, null))
                continueInCurrentMode()
            }

            is Token.Character if token.codePoint.isAsciiWhitespace() -> continueInCurrentMode()

            is Token.StartTag if token.name == "html" -> {
                // "Create an element for the token in the HTML namespace, with the Document as the intended parent"
                val element = treeBuilder.createElementForToken(
                    "html",
                    Namespaces.HTML,
                    InHeadHelpers.toAttributeList(token.attributes),
                    intendedParent = treeBuilder.document
                )
                treeBuilder.insertElementAtAdjustedInsertionLocation(element, InsertionLocation(treeBuilder.document, null))
                treeBuilder.pushElement(element)

                switchTo(BeforeHead)
            }

            is Token.EndTag if token.name in ANYTHING_ELSE_END_TAGS -> handleAnythingElse(treeBuilder)

            is Token.EndTag -> {
                treeBuilder.parseError()
                continueInCurrentMode()
            }

            else -> handleAnythingElse(treeBuilder)
        }
    }

    private fun handleAnythingElse(treeBuilder: TreeBuilder): InsertionModeTransition {
        treeBuilder.countNode()
        val element = TreeNode.createElement(localName = "html")
        treeBuilder.insertElementAtAdjustedInsertionLocation(element, InsertionLocation(treeBuilder.document, null))
        treeBuilder.pushElement(element)
        return reprocessIn(BeforeHead)
    }

    private val ANYTHING_ELSE_END_TAGS = setOf("head", "body", "html", "br")
}
