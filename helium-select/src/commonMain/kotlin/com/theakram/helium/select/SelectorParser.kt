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

import com.theakram.helium.select.TokenType.*

/**
 * Spec: https://drafts.csswg.org/selectors-4/#grammar
 */
internal class SelectorParser(selectors: String) {
    private val tokens = Tokenizer(selectors).tokenize()
    private var position = 0

    /** Where the tokens being parsed end: a closing parenthesis, or a comma in a forgiving list. */
    private var limit = tokens.lastIndex

    private var insideHas = false

    private var insideForgivingList = false

    /** Thrown for every invalid item of a forgiving list, since creating one for each is slow in deep nesting. */
    private val ignoredError by lazy { SelectorSyntaxException("Invalid selector") }

    /** What can be written at this position. `:is()`, `:where()` and `:not()` pass it on to their arguments. */
    private enum class Allowed { COMPLEX_SELECTORS, COMPOUND_SELECTORS, PSEUDO_ELEMENT_STATES }

    private var allowed = Allowed.COMPLEX_SELECTORS

    private inline fun <T> allowing(selectors: Allowed, parse: () -> T): T {
        val outer = allowed
        allowed = selectors
        try {
            return parse()
        } finally {
            allowed = outer
        }
    }

    fun parse(): List<ComplexSelector> = selectorList(allowPseudoElements = true)

    private fun peek(offset: Int = 0): Token = if (position + offset < limit) tokens[position + offset] else tokens.last()

    private fun fail(message: String = "Invalid selector"): Nothing =
        throw if (insideForgivingList) ignoredError else SelectorSyntaxException(message)

    private fun skipWhitespace(): Boolean {
        val start = position
        while (peek().type == WHITESPACE) position++
        return position > start
    }

    private fun selectorList(
        allowPseudoElements: Boolean = false,
        relative: Boolean = false
    ): List<ComplexSelector> {
        val result = ArrayList<ComplexSelector>()
        while (true) {
            result.add(complexSelector(allowPseudoElements, relative))
            if (peek().type == EOF) return result
            if (peek().type != COMMA) fail()
            position++
        }
    }

    // https://drafts.csswg.org/selectors-4/#parse-as-a-forgiving-selector-list
    private fun forgivingSelectorList(): List<ComplexSelector> {
        val result = ArrayList<ComplexSelector>()
        val outerInsideForgivingList = insideForgivingList
        insideForgivingList = true
        val end = limit
        while (position < end) {
            var next = position
            while (next < end && tokens[next].type != COMMA) {
                next = if (tokens[next].end >= 0) tokens[next].end + 1 else next + 1
            }
            next = minOf(next, end)
            val outerInsideHas = insideHas
            limit = next
            try {
                val selector = complexSelector(allowPseudoElements = false, relative = false)
                if (peek().type == EOF) result.add(selector)
            } catch (_: SelectorSyntaxException) {
                insideHas = outerInsideHas
            }
            limit = end
            position = minOf(next + 1, end)
        }
        insideForgivingList = outerInsideForgivingList
        return result
    }

    private fun complexSelector(allowPseudoElements: Boolean, relative: Boolean): ComplexSelector {
        skipWhitespace()
        val parts = ArrayList<Part>()
        var combinator = if (relative) combinator() ?: Combinator.DESCENDANT else null
        skipWhitespace()
        while (true) {
            val compound = ArrayList<SimpleSelector>()
            compoundSelector(compound, onlyPseudoClasses = allowed == Allowed.PSEUDO_ELEMENT_STATES)
            if (isPseudoElement()) {
                if (!allowPseudoElements) fail("A pseudo-element isn't allowed here")
                pseudoElements()
                skipWhitespace()
                if (peek().type != EOF && peek().type != COMMA) fail("Nothing can follow a pseudo-element")
                parts.add(Part(combinator, compound))
                return ComplexSelector(parts, selectsPseudoElement = true)
            }
            if (compound.isEmpty()) fail()
            parts.add(Part(combinator, compound))
            val space = skipWhitespace()
            if (peek().type == EOF || peek().type == COMMA) return ComplexSelector(parts, selectsPseudoElement = false)
            if (allowed != Allowed.COMPLEX_SELECTORS) fail("Only a compound selector is allowed here")
            combinator = combinator() ?: if (space) Combinator.DESCENDANT else fail()
            skipWhitespace()
        }
    }

    private fun combinator(): Combinator? {
        val token = peek()
        val combinator = when {
            token.isDelim('>') -> Combinator.CHILD
            token.isDelim('+') -> Combinator.NEXT_SIBLING
            token.isDelim('~') -> Combinator.SUBSEQUENT_SIBLING
            else -> return null
        }
        position++
        return combinator
    }

    private fun compoundSelector(compound: MutableList<SimpleSelector>, onlyPseudoClasses: Boolean) {
        if (!onlyPseudoClasses) typeSelector()?.let { compound.add(it) }
        while (true) {
            val token = peek()
            when {
                token.type == COLON && !isPseudoElement() -> {
                    position++
                    compound.add(pseudoClass())
                    continue
                }
                onlyPseudoClasses -> return
                token.type == HASH -> {
                    if (!token.isId) fail("#${token.text} is not an ID")
                    compound.add(SimpleSelector.Id(token.text))
                }
                token.isDelim('.') -> {
                    position++
                    if (peek().type != IDENT) fail("A class name must follow '.'")
                    compound.add(SimpleSelector.Class(peek().text))
                }
                token.type == OPEN_SQUARE -> compound.add(arguments(token) { attribute() })
                else -> return
            }
            position++
        }
    }

    private fun isNameOrStar(token: Token) = token.type == IDENT || token.isDelim('*')

    private fun typeSelector(): SimpleSelector? {
        var token = peek()
        var noNamespace = false
        // No namespace prefix is ever declared for the DOM's methods, so only `*|` and `|` can come before a name
        if (token.isDelim('|') && isNameOrStar(peek(1))) {
            noNamespace = true
            position++
        } else if (isNameOrStar(token) && peek(1).isDelim('|') && isNameOrStar(peek(2))) {
            if (token.type == IDENT) fail("The namespace prefix ${token.text} is not declared")
            position += 2
        }
        token = peek()
        if (!isNameOrStar(token)) return null
        position++
        return SimpleSelector.Type(if (token.type == IDENT) Name(token.text) else null, noNamespace)
    }

    /** Parses the contents of the function or block that [opening], the current token, starts, and moves to its end. */
    private inline fun <T> arguments(opening: Token, parse: () -> T): T {
        val outerLimit = limit
        val end = minOf(opening.end, outerLimit)
        position++
        limit = end
        val result = parse()
        skipWhitespace()
        if (peek().type != EOF) fail()
        limit = outerLimit
        position = end
        return result
    }

    // https://drafts.csswg.org/selectors-4/#attribute-selectors
    private fun attribute(): SimpleSelector {
        skipWhitespace()
        var anyNamespace = false
        if (peek().isDelim('|')) {
            position++
        } else if (peek(1).isDelim('|') && !peek(2).isDelim('=')) {
            if (!peek().isDelim('*')) fail("The namespace prefix ${peek().text} is not declared")
            anyNamespace = true
            position += 2
        }
        if (peek().type != IDENT) fail("An attribute name is missing")
        val name = Name(peek().text)
        position++
        skipWhitespace()
        if (peek().type == EOF) {
            return SimpleSelector.Attribute(name, anyNamespace, AttributeMatcher.EXISTS, "", CaseFlag.NONE)
        }

        val first = peek()
        val matcher = when {
            first.isDelim('=') -> AttributeMatcher.EQUALS
            !peek(1).isDelim('=') -> fail()
            first.isDelim('~') -> AttributeMatcher.INCLUDES
            first.isDelim('|') -> AttributeMatcher.DASH
            first.isDelim('^') -> AttributeMatcher.PREFIX
            first.isDelim('$') -> AttributeMatcher.SUFFIX
            first.isDelim('*') -> AttributeMatcher.SUBSTRING
            else -> fail()
        }
        position += if (matcher == AttributeMatcher.EQUALS) 1 else 2
        skipWhitespace()
        if (peek().type != IDENT && peek().type != STRING) fail("An attribute value must be a name or a string")
        val value = peek().text
        position++
        skipWhitespace()
        if (peek().type == EOF) return SimpleSelector.Attribute(name, anyNamespace, matcher, value, CaseFlag.NONE)
        val flag = when (if (peek().type == IDENT) peek().text.asciiLowercase() else "") {
            "i" -> CaseFlag.INSENSITIVE
            "s" -> CaseFlag.SENSITIVE
            else -> fail()
        }
        position++
        return SimpleSelector.Attribute(name, anyNamespace, matcher, value, flag)
    }

    private fun pseudoClass(): SimpleSelector {
        val token = peek()
        val name = token.text.asciiLowercase()
        val result = when (token.type) {
            IDENT -> plainPseudoClass(name)
            FUNCTION -> arguments(token) { functionalPseudoClass(name) }
            else -> fail("A pseudo-class name must follow ':'")
        }
        position++
        return result
    }

    private fun plainPseudoClass(name: String): SimpleSelector {
        if (allowed == Allowed.PSEUDO_ELEMENT_STATES && name !in userActionPseudoClasses) {
            fail(":$name isn't allowed after a pseudo-element")
        }
        return when (name) {
            "scope" -> SimpleSelector.Scope
            "first-child" -> SimpleSelector.Nth(0, 1)
            "last-child" -> SimpleSelector.Nth(0, 1, fromEnd = true)
            "first-of-type" -> SimpleSelector.Nth(0, 1, ofType = true)
            "last-of-type" -> SimpleSelector.Nth(0, 1, fromEnd = true, ofType = true)
            in plainPseudoClasses -> SimpleSelector.PseudoClass(name)
            else -> fail("Unknown pseudo-class :$name")
        }
    }

    private fun functionalPseudoClass(name: String): SimpleSelector {
        if (allowed == Allowed.PSEUDO_ELEMENT_STATES && name !in logicalPseudoClasses) {
            fail(":$name() isn't allowed after a pseudo-element")
        }
        return when (name) {
            "is", "where", "matches" -> SimpleSelector.Is(forgivingSelectorList())
            "not" -> SimpleSelector.Not(selectorList())
            "has" -> {
                if (insideHas) fail(":has() can't be nested")
                insideHas = true
                val selectors = allowing(Allowed.COMPLEX_SELECTORS) { selectorList(relative = true) }
                insideHas = false
                SimpleSelector.Has(selectors)
            }
            "nth-child" -> nth(fromEnd = false, ofType = false)
            "nth-last-child" -> nth(fromEnd = true, ofType = false)
            "nth-of-type" -> nth(fromEnd = false, ofType = true)
            "nth-last-of-type" -> nth(fromEnd = true, ofType = true)
            "lang" -> SimpleSelector.Lang(commaSeparated {
                if (it.type != IDENT && it.type != STRING) fail("A language must be a name or a string")
                it.text
            })
            "heading" -> SimpleSelector.Heading(commaSeparated {
                if (it.type != NUMBER || it.number == null) fail("A heading level must be an integer")
                it.number.toIntSaturated()
            })
            "dir" -> SimpleSelector.Dir(singleName().asciiLowercase())
            "state" -> {
                singleName()
                SimpleSelector.PseudoClass("state")
            }
            // Only a shadow host matches these, and Helium has no shadow trees
            "host", "host-context" -> {
                compoundArgument()
                SimpleSelector.PseudoClass("host")
            }
            else -> fail("Unknown pseudo-class :$name()")
        }
    }

    private fun <T> commaSeparated(value: (Token) -> T): List<T> {
        val result = ArrayList<T>()
        while (true) {
            skipWhitespace()
            result.add(value(peek()))
            position++
            skipWhitespace()
            if (peek().type != COMMA) return result
            position++
        }
    }

    private fun singleName(): String {
        skipWhitespace()
        if (peek().type != IDENT) fail("A name is missing")
        return tokens[position++].text
    }

    private fun compoundArgument() {
        skipWhitespace()
        val compound = ArrayList<SimpleSelector>()
        allowing(Allowed.COMPOUND_SELECTORS) { compoundSelector(compound, onlyPseudoClasses = false) }
        if (compound.isEmpty()) fail()
    }

    private fun nth(fromEnd: Boolean, ofType: Boolean): SimpleSelector {
        skipWhitespace()
        val (step, offset) = anPlusB()
        skipWhitespace()
        if (peek().type == EOF || ofType) return SimpleSelector.Nth(step, offset, fromEnd, ofType)
        if (peek().type != IDENT || peek().text.asciiLowercase() != "of") fail()
        position++
        return SimpleSelector.Nth(step, offset, fromEnd, of = allowing(Allowed.COMPLEX_SELECTORS) { selectorList() })
    }

    // https://drafts.csswg.org/css-syntax-3/#anb-production
    private fun anPlusB(): Pair<Int, Int> {
        val hasPlus = peek().isDelim('+')
        if (hasPlus) position++
        val token = peek()
        position++
        val text = token.text.asciiLowercase()
        var step: Int
        val unit: String
        when {
            token.type == IDENT && !hasPlus && text == "odd" -> return 2 to 1
            token.type == IDENT && !hasPlus && text == "even" -> return 2 to 0
            token.type == NUMBER && !hasPlus && token.number != null -> return 0 to token.number.toIntSaturated()
            token.type == DIMENSION && !hasPlus && token.number != null -> {
                step = token.number.toIntSaturated()
                unit = text
            }
            token.type == IDENT && text.startsWith("-") && !hasPlus -> {
                step = -1
                unit = text.substring(1)
            }
            token.type == IDENT -> {
                step = 1
                unit = text
            }
            else -> fail("Invalid An+B")
        }

        if (unit != "n" && unit != "n-") {
            val digits = unit.removePrefix("n-")
            if (digits.length == unit.length || digits.any { it !in '0'..'9' }) fail("Invalid An+B")
            return step to "-$digits".toIntSaturated()
        }
        val afterName = position
        skipWhitespace()
        var sign = if (unit == "n-") "-" else ""
        if (sign.isEmpty()) {
            if (peek().type == NUMBER && peek().hasSign) return step to tokens[position++].number!!.toIntSaturated()
            if (!peek().isDelim('+') && !peek().isDelim('-')) {
                position = afterName
                return step to 0
            }
            sign = peek().text
            position++
            skipWhitespace()
        }
        val offset = peek().number
        if (peek().type != NUMBER || offset == null || peek().hasSign) fail("Invalid An+B")
        position++
        return step to (sign + offset).toIntSaturated()
    }

    private fun String.toIntSaturated(): Int =
        toIntOrNull() ?: if (startsWith("-")) -MAX_INTEGER else MAX_INTEGER

    private fun isPseudoElement(): Boolean = peek().type == COLON &&
        (peek(1).type == COLON || peek(1).type == IDENT && peek(1).text.asciiLowercase() in legacyPseudoElements)

    // https://drafts.csswg.org/selectors-4/#pseudo-element-syntax
    private fun pseudoElements() {
        var previous: String? = null
        while (isPseudoElement()) {
            position += if (peek(1).type == COLON) 2 else 1
            val token = peek()
            val name = token.text.asciiLowercase()
            when (token.type) {
                IDENT -> if (name !in pseudoElements && !name.startsWith("-webkit-")) fail("Unknown pseudo-element ::$name")
                FUNCTION -> arguments(token) { pseudoElementArguments(name) }
                else -> fail("A pseudo-element name must follow '::'")
            }
            position++
            if (!canFollow(name, previous)) fail("::$name isn't allowed after ::$previous")
            // An element-backed one is followed by pseudo-classes "just as if the pseudo-element were a type selector"
            val states =
                if (name in elementBackedPseudoElements) Allowed.COMPLEX_SELECTORS else Allowed.PSEUDO_ELEMENT_STATES
            allowing(states) { compoundSelector(ArrayList(), onlyPseudoClasses = true) }
            previous = name
        }
    }

    private fun canFollow(name: String, previous: String?): Boolean = when (previous) {
        null, in elementBackedPseudoElements -> name != "prefix" && name != "suffix"
        "before", "after" -> name == "marker"
        "first-letter" -> name == "prefix" || name == "suffix"
        "slotted" -> name in treeAbidingPseudoElements
        else -> false
    }

    private fun pseudoElementArguments(name: String) {
        when (name) {
            "slotted" -> compoundArgument()
            "highlight" -> {
                skipWhitespace()
                if (!isNameOrStar(peek())) fail("A highlight name is missing")
                if (peek().text.asciiLowercase() in reservedKeywords) fail("${peek().text} can't be a highlight name")
                position++
            }
            "part" -> do {
                singleName()
                skipWhitespace()
            } while (peek().type != EOF)
            else -> fail("Unknown pseudo-element ::$name()")
        }
    }

    private companion object {
        /** Larger steps and offsets can't be told apart, since no element has this many siblings. */
        const val MAX_INTEGER = Int.MAX_VALUE

        val userActionPseudoClasses = setOf("hover", "active", "focus", "focus-visible", "focus-within")

        val logicalPseudoClasses = setOf("is", "where", "matches", "not")

        // https://drafts.csswg.org/selectors-4/, https://html.spec.whatwg.org/multipage/semantics-other.html#pseudo-classes
        // and https://drafts.csswg.org/css-shadow-1/#selectors
        val plainPseudoClasses = userActionPseudoClasses + setOf(
            "defined", "any-link", "link", "visited", "target", "playing", "paused", "seeking", "buffering", "stalled",
            "muted", "volume-locked", "open", "popover-open", "modal", "fullscreen", "picture-in-picture", "enabled",
            "disabled", "read-only", "read-write", "placeholder-shown", "autofill", "-webkit-autofill", "default",
            "checked", "unchecked", "indeterminate", "valid", "invalid", "in-range", "out-of-range", "required",
            "optional", "user-valid", "user-invalid", "root", "empty", "only-child", "only-of-type", "heading", "host",
            "has-slotted"
        )

        val legacyPseudoElements = setOf("before", "after", "first-line", "first-letter")

        // https://drafts.csswg.org/css-pseudo-4/, and ::backdrop from https://drafts.csswg.org/css-position-4/#backdrop
        val pseudoElements = legacyPseudoElements + setOf(
            "prefix", "suffix", "marker", "placeholder", "selection", "search-text", "target-text", "spelling-error",
            "grammar-error", "file-selector-button", "details-content", "interest-button", "backdrop"
        )

        // https://drafts.csswg.org/css-values-4/#custom-idents and https://drafts.csswg.org/css-cascade-5/#defaulting-keywords
        val reservedKeywords =
            setOf("default", "initial", "inherit", "unset", "revert", "revert-layer", "revert-rule")

        // https://drafts.csswg.org/css-pseudo-4/#element-backed
        val elementBackedPseudoElements = setOf("part", "file-selector-button", "details-content")

        // https://drafts.csswg.org/css-pseudo-4/#treelike
        val treeAbidingPseudoElements = elementBackedPseudoElements +
            setOf("before", "after", "marker", "placeholder", "interest-button", "backdrop")
    }
}
