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

internal enum class Combinator { DESCENDANT, CHILD, NEXT_SIBLING, SUBSEQUENT_SIBLING }

/** A compound selector and the combinator before it, which only the first one in a selector can lack. */
internal class Part(val combinator: Combinator?, val compound: List<SimpleSelector>)

/** A complex selector. One that [selectsPseudoElement] is valid but never matches an element. */
internal class ComplexSelector(val parts: List<Part>, val selectsPseudoElement: Boolean)

internal enum class AttributeMatcher { EXISTS, EQUALS, INCLUDES, DASH, PREFIX, SUFFIX, SUBSTRING }

internal enum class CaseFlag { NONE, INSENSITIVE, SENSITIVE }

/**
 * Names are kept as written and in lowercase, since which one counts depends on the element:
 * https://html.spec.whatwg.org/multipage/semantics-other.html#case-sensitivity-of-selectors
 */
internal class Name(val original: String) {
    val lowercase: String = original.asciiLowercase()
}

internal sealed class SimpleSelector {
    /** A null [name] is `*`. [noNamespace] is for `|name`; other types match in every namespace. */
    class Type(val name: Name?, val noNamespace: Boolean) : SimpleSelector()
    class Id(val id: String) : SimpleSelector()
    class Class(val name: String) : SimpleSelector()
    class Attribute(
        val name: Name,
        val anyNamespace: Boolean,
        val matcher: AttributeMatcher,
        val value: String,
        val caseFlag: CaseFlag
    ) : SimpleSelector()

    object Scope : SimpleSelector()
    class Is(val selectors: List<ComplexSelector>) : SimpleSelector()
    class Not(val selectors: List<ComplexSelector>) : SimpleSelector()
    class Has(val selectors: List<ComplexSelector>) : SimpleSelector()
    class Nth(
        val step: Int,
        val offset: Int,
        val fromEnd: Boolean = false,
        val ofType: Boolean = false,
        val of: List<ComplexSelector>? = null
    ) : SimpleSelector()
    class Lang(val ranges: List<String>) : SimpleSelector()
    class Dir(val direction: String) : SimpleSelector()
    class Heading(val levels: List<Int>) : SimpleSelector()
    class PseudoClass(val name: String) : SimpleSelector()
}
