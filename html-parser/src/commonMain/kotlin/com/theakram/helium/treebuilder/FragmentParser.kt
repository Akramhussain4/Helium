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

import com.theakram.helium.ParserLimits
import com.theakram.helium.tokenization.Token
import com.theakram.helium.tokenization.Tokenizer
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.treebuilder.modes.InTemplate

/**
 * Parses [input] as the contents of a target element, as setting innerHTML does. The parser has no sanitizer
 * configuration and doesn't allow declarative shadow roots, as for innerHTML.
 *
 * The numbered steps are those of "initialize an HTML fragment parser", except where they say otherwise.
 *
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#html-fragment-parsing-algorithm and
 * https://html.spec.whatwg.org/multipage/parsing.html#initialize-an-html-fragment-parser
 */
internal object FragmentParser {

    /**
     * @param target the element, or a document fragment whose host is the element, to parse the contents of
     * @param isContextDocumentScriptingDisabled whether scripting is disabled for the context's node document, when
     * that document has a browsing context. Template contents belong to an inert document, which has none, so
     * scripting is always disabled for them
     * @return a document fragment holding the parsed nodes
     */
    fun parseFragment(
        target: TreeNode,
        input: String,
        scriptingMode: ScriptingMode = ScriptingMode.INERT,
        isContextDocumentScriptingDisabled: Boolean = false,
        onParseError: (code: String?, position: Int) -> Unit = { _, _ -> },
        limits: ParserLimits = ParserLimits()
    ): TreeNode {
        check(scriptingMode == ScriptingMode.INERT || scriptingMode == ScriptingMode.FRAGMENT) {
            "The scripting mode of a fragment parser must be INERT or FRAGMENT"
        }

        // Step 1:
        val context = requireNotNull(if (target.type == NodeType.ELEMENT) target else target.host) {
            "The target must be an element or a document fragment with a host"
        }

        // Step 2:
        val contextDocument = context.nodeDocument

        // Step 11: Scripting is disabled for a node whose node document's browsing context is null
        val parserScriptingMode = when {
            isContextDocumentScriptingDisabled || contextDocument?.isInertTemplateDocument == true -> ScriptingMode.DISABLED
            else -> scriptingMode
        }

        // Step 5:
        lateinit var tokenizer: Tokenizer
        val treeBuilder = TreeBuilder(
            onSwitchTokenizerState = { stateType ->
                tokenizer.switchState(stateType)
            },
            scriptingMode = parserScriptingMode,
            onParseError = { code -> onParseError(code, tokenizer.currentPosition) },
            limits = limits
        )
        // Step 6:
        treeBuilder.contextElement = context
        tokenizer = Tokenizer(
            onTokenEmitted = { token ->
                treeBuilder.process(token)
            },
            onParseError = onParseError,
            hasForeignAdjustedCurrentNode = treeBuilder::hasForeignAdjustedCurrentNode,
            onCharacterRun = treeBuilder::processCharacterRun
        )

        // Steps 7-9: N/A. Helium has no streaming parsers, declarative shadow roots or sanitizer.
        // Step 10: The parser's scripting mode says this. Without scripts, it changes nothing.

        // HTML fragment parsing algorithm, step 1:
        val document = treeBuilder.document

        // Steps 3-4: A context that was never in a document is taken to be in a no-quirks one
        val contextDocumentMode = contextDocument?.quirksMode
        if (contextDocumentMode == QuirksMode.QUIRKS || contextDocumentMode == QuirksMode.LIMITED_QUIRKS) {
            document.quirksMode = contextDocumentMode
        }

        // Step 12:
        tokenizer.switchState(getInitialTokenizerState(context, parserScriptingMode))

        // Step 13:
        val root = TreeNode.createElement(
            localName = "html",
            namespace = Namespaces.HTML,
            attributes = emptyList()
        )

        // Step 14:
        document.appendChild(root)

        // Step 15:
        treeBuilder.pushElement(root)

        // HTML fragment parsing algorithm, step 2:
        val fragment = TreeNode.createDocumentFragment().also { it.rootNodeDocument = target.nodeDocument }

        // Step 16:
        treeBuilder.insertionTargetRedirectionMap[root] = InsertionLocation(fragment, null)

        // Step 17:
        if (context.namespace == Namespaces.HTML && context.localName == "template") {
            treeBuilder.pushTemplateInsertionMode(InTemplate)
        }

        // Step 18:
        treeBuilder.contextElementStartTag = startTagTokenOf(context)

        // Step 19:
        treeBuilder.resetInsertionModeAppropriately()

        // Step 20:
        setFormElementPointer(treeBuilder, context)

        // HTML fragment parsing algorithm, steps 4-5:
        tokenizer.tokenize(input)
        treeBuilder.finishParsing(fragment)

        // HTML fragment parsing algorithm, step 6: The fragment was created with the target's node document, so
        // adopting it into that changes nothing
        // HTML fragment parsing algorithm, step 7:
        return fragment
    }

    /**
     * "A start tag token whose name is the local name of contextElement and whose attributes are the attributes of
     * contextElement".
     * A token's attributes have names but no namespaces, so they are keyed by qualified name, keeping the first of
     * any that share one, as the tokenizer keeps the first of duplicate attributes.
     */
    internal fun startTagTokenOf(context: TreeNode): Token.StartTag = Token.StartTag(
        name = checkNotNull(context.localName) { "The context is an element" },
        attributes = buildMap { context.attributes.forEach { if (it.name !in this) put(it.name, it.value) } }
    )

    private fun getInitialTokenizerState(context: TreeNode, scriptingMode: ScriptingMode): TokenizerStateType {
        if (context.namespace != Namespaces.HTML) {
            return TokenizerStateType.DATA
        }

        return when (context.localName) {
            "title", "textarea" -> TokenizerStateType.RCDATA
            "style", "xmp", "iframe", "noembed", "noframes" -> TokenizerStateType.RAWTEXT
            "script" -> TokenizerStateType.SCRIPT_DATA
            "noscript" -> if (scriptingMode != ScriptingMode.DISABLED) TokenizerStateType.RAWTEXT else TokenizerStateType.DATA
            "plaintext" -> TokenizerStateType.PLAINTEXT
            else -> TokenizerStateType.DATA
        }
    }

    private fun setFormElementPointer(treeBuilder: TreeBuilder, context: TreeNode) {
        var current: TreeNode? = context
        while (current != null) {
            if (current.namespace == Namespaces.HTML && current.localName == "form") {
                treeBuilder.formElement = current
                return
            }
            current = current.parent
        }
    }
}