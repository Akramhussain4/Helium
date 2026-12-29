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

package com.theakram.helium

import com.theakram.helium.tokenization.Token
import com.theakram.helium.tokenization.Tokenizer
import com.theakram.helium.tree.TreeNode
import com.theakram.helium.treebuilder.FragmentParser
import com.theakram.helium.treebuilder.ScriptingMode
import com.theakram.helium.treebuilder.TokenizerStateType
import com.theakram.helium.treebuilder.TreeBuilder
import kotlin.jvm.JvmOverloads

private const val BYTE_ORDER_MARK = "\uFEFF"

/**
 * Parses HTML documents following the WHATWG HTML parsing algorithm.
 *
 * A parser can be reused: each call to [parse] or [parseFragment] produces a new, independent tree.
 * Instances are not thread-safe.
 *
 * @param limits the most to parse before throwing a [ParserLimitExceededException], for HTML from sources you don't
 * trust. There are no limits by default.
 * @param scriptingEnabled whether to parse as a browser with scripting enabled does, which is the default.
 * The only difference is `<noscript>`: with scripting enabled its content is raw text, and with scripting
 * disabled it is parsed as markup.
 */
public class HTMLParser @JvmOverloads constructor(
    private val limits: ParserLimits,
    private val scriptingEnabled: Boolean = true
) {

    /** Creates a parser without limits. */
    @JvmOverloads
    public constructor(scriptingEnabled: Boolean = true) : this(ParserLimits(), scriptingEnabled)

    private val _errors = mutableListOf<ParseError>()

    /** Finds where errors are in the input during a parse. It is null otherwise, since it refers to the input. */
    private var locator: InputLocator? = null

    private val tokenizer = Tokenizer(
        onTokenEmitted = ::processToken,
        onParseError = ::handleParseError,
        hasForeignAdjustedCurrentNode = ::hasForeignAdjustedCurrentNode,
        onCharacterRun = ::processCharacterRun
    )
    private val treeBuilder = TreeBuilder(
        onSwitchTokenizerState = ::switchTokenizerState,
        scriptingMode = if (scriptingEnabled) ScriptingMode.NORMAL else ScriptingMode.DISABLED,
        onParseError = { code -> handleParseError(code, tokenizer.currentPosition) },
        limits = limits
    )

    /** The document produced by the most recent call to [parse], or an empty one if that exceeded one of the limits. */
    public val document: TreeNode
        get() = treeBuilder.document

    /**
     * The parse errors of the most recent call to [parse] or [parseFragment], in the order they occurred: both the
     * tokenizer's and those of tree construction. If that call exceeded one of the limits, these are the ones before it
     * stopped.
     */
    public val errors: List<ParseError>
        get() = _errors.toList()

    /**
     * Parses [html] into a document tree.
     *
     * Like a browser, the parser recovers from malformed markup instead of rejecting it, recording a
     * [ParseError] in [errors] for each parse error.
     *
     * A byte order mark (`\uFEFF`) at the start of [html] is ignored.
     *
     * @throws ParserLimitExceededException if [html] exceeds one of the parser's limits, which it doesn't have by
     * default. The parser can still be used afterwards.
     */
    public fun parse(html: String): TreeNode {
        _errors.clear()
        tokenizer.reset()
        treeBuilder.reset()
        checkLength(html)
        // Browsers remove it when they decode a page, before the tokenizer sees it
        val input = html.removePrefix(BYTE_ORDER_MARK)
        locator = InputLocator(html, start = html.length - input.length)
        try {
            tokenizer.tokenize(input)
            treeBuilder.finishParsing(document)
        } catch (e: ParserLimitExceededException) {
            // Frees the tree so far, which can be large
            treeBuilder.reset()
            throw e
        } finally {
            locator = null
        }
        return document
    }

    /**
     * Parses [html] as the contents of [target], the way setting `innerHTML` on it does, and returns a document
     * fragment holding the resulting nodes. The target decides how the markup is read: `<td>` is only allowed in a
     * table row, for example, and content of an `<svg>` target is SVG.
     *
     * [target] is an element, or a template's contents, and is not modified. Unlike in [parse], a byte order mark at
     * the start of [html] is text.
     *
     * @throws IllegalArgumentException if [target] is any other node
     * @throws ParserLimitExceededException if [html] exceeds one of the parser's limits, which it doesn't have by
     * default. The parser can still be used afterwards.
     */
    public fun parseFragment(html: String, target: TreeNode): TreeNode {
        _errors.clear()
        checkLength(html)
        locator = InputLocator(html, start = 0)
        try {
            return FragmentParser.parseFragment(
                target = target,
                input = html,
                scriptingMode = ScriptingMode.INERT,
                isContextDocumentScriptingDisabled = !scriptingEnabled,
                onParseError = ::handleParseError,
                limits = limits
            )
        } finally {
            locator = null
        }
    }

    private fun checkLength(html: String) {
        if (html.length > limits.maxInputLength) {
            throw ParserLimitExceededException(
                ParserLimitExceededException.Limit.INPUT_LENGTH,
                "The input has ${html.length} UTF-16 code units, more than ParserLimits.maxInputLength, " +
                        "${limits.maxInputLength}"
            )
        }
    }

    private fun handleParseError(code: String?, position: Int) {
        val locator = checkNotNull(locator) { "Errors are only reported during a parse" }
        _errors.add(ParseError(code, position, locator.locate(position)))
    }

    private fun processToken(token: Token) {
        treeBuilder.process(token)
    }

    private fun processCharacterRun(input: String, start: Int, end: Int): Boolean =
        treeBuilder.processCharacterRun(input, start, end)

    private fun hasForeignAdjustedCurrentNode(): Boolean = treeBuilder.hasForeignAdjustedCurrentNode()

    private fun switchTokenizerState(stateType: TokenizerStateType) {
        tokenizer.switchState(stateType)
    }
}