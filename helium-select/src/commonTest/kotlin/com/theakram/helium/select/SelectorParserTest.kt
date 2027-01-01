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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SelectorParserTest {

    private fun parse(selector: String): List<ComplexSelector> = SelectorParser(selector).parse()

    private fun compound(selector: String): List<SimpleSelector> = parse(selector).single().parts.single().compound

    private inline fun <reified T : SimpleSelector> simple(selector: String): T = compound(selector).single() as T

    private fun assertValid(vararg selectors: String) = selectors.forEach { parse(it) }

    private fun assertInvalid(vararg selectors: String) = selectors.forEach {
        assertFailsWith<SelectorSyntaxException>(it) { parse(it) }
    }

    @Test
    fun `compound selectors keep the order of their parts`() {
        val (type, id, className, attribute, pseudoClass) = compound("Nav#Top.Wide[href]:HOVER")
        assertEquals("Nav", (type as SimpleSelector.Type).name!!.original)
        assertEquals("nav", type.name!!.lowercase)
        assertEquals("Top", (id as SimpleSelector.Id).id)
        assertEquals("Wide", (className as SimpleSelector.Class).name)
        assertEquals("href", (attribute as SimpleSelector.Attribute).name.original)
        assertEquals("hover", (pseudoClass as SimpleSelector.PseudoClass).name)
        assertInvalid("a#", ".a*", "[a]b", ":hover*", "#a|b", ". a", "a. b", ": hover", "a:", ".", "#")
    }

    // https://drafts.csswg.org/selectors-4/#combinators
    @Test
    fun combinators() {
        val parts = parse("a b>c + d\n~\te").single().parts
        assertEquals(
            listOf(
                null, Combinator.DESCENDANT, Combinator.CHILD, Combinator.NEXT_SIBLING, Combinator.SUBSEQUENT_SIBLING
            ),
            parts.map { it.combinator }
        )
        assertEquals(
            listOf("a", "b", "c", "d", "e"),
            parts.map { (it.compound.single() as SimpleSelector.Type).name!!.original }
        )
        assertInvalid("> a", "a >", "a > > b", "a + ~ b", "a || b", "a >> b")
    }

    @Test
    fun `selector lists`() {
        assertEquals(3, parse(" a , b,c ").size)
        assertInvalid("", " ", "/**/", ",", "a,", ",a", "a,,b", "a, :unknown", "a;", "a{}", "a!", "@a", "1a", "<!-- a")
    }

    @Test
    fun `comments are not whitespace`() {
        assertEquals(2, compound("a/* . */.b").size)
        assertEquals(2, parse("a/**/ /**/b").single().parts.size)
        assertEquals(1, parse("a/* b").size)
        assertInvalid("a/**/b")
    }

    // https://drafts.csswg.org/css-syntax-3/#parse-errors: what is still open at the end of the input is closed
    @Test
    fun `open brackets and strings end with the input`() {
        assertEquals("b", simple<SimpleSelector.Attribute>("[a='b").value)
        assertEquals("b", simple<SimpleSelector.Attribute>("[a='b\\").value)
        assertEquals(2, simple<SimpleSelector.Not>(":not(a, [b").selectors.size)
        assertInvalid(":not(", "[", "[a=", ":is(a]", "a)", ":is([)]", ":is(a}")
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-escaped-code-point
    @Test
    fun escapes() {
        fun assertId(id: String, selector: String) = assertEquals(id, simple<SimpleSelector.Id>(selector).id, selector)
        assertId("1a", "#\\31 a")
        assertId("1a", "#\\31\r\na")
        assertId("1 a", "#\\31 \\ a")
        assertId("1a", "#\\000031a")
        assertId("a.b:c", "#a\\.b\\:c")
        assertId("\uD83D\uDE00", "#\\1F600")
        assertId("\uFFFD\uFFFD\uFFFD", "#\\0 \\D800 \\110000")
        assertId("a\uFFFD", "#a\\")
        assertId("a\uFFFD", "#a\u0000")
        assertEquals("hover", simple<SimpleSelector.PseudoClass>(":\\68over").name)
        assertEquals("bc", simple<SimpleSelector.Attribute>("[a='b\\\nc']").value)
        assertInvalid("#\\\na", "[a='b\nc']", ":is('\n')")
    }

    // https://drafts.csswg.org/css-syntax-3/#ident-token-diagram
    @Test
    fun names() {
        for (name in listOf("a", "_a", "-a", "--", "--1", "a1", "\u00B7", "\u00E9", "\u200D", "\uD83D\uDE00")) {
            assertEquals(name, simple<SimpleSelector.Type>(name).name!!.original)
            assertEquals(name, simple<SimpleSelector.Id>("#$name").id)
            assertEquals(name, simple<SimpleSelector.Class>(".$name").name)
        }
        for (name in listOf("1", "-", "-1", "1a", "\u00D7", "\u00F7", "\u037E", "\u00A0", "\u2003")) {
            assertInvalid(name, "#$name", ".$name")
        }
    }

    @Test
    fun namespaces() {
        fun assertType(selector: String, name: String?, noNamespace: Boolean) {
            val type = simple<SimpleSelector.Type>(selector)
            assertEquals(name, type.name?.original, selector)
            assertEquals(noNamespace, type.noNamespace, selector)
        }
        assertType("*", null, false)
        assertType("*|*", null, false)
        assertType("*|a", "a", false)
        assertType("|a", "a", true)
        assertType("|*", null, true)
        assertTrue(simple<SimpleSelector.Attribute>("[*|a]").anyNamespace)
        assertFalse(simple<SimpleSelector.Attribute>("[|a]").anyNamespace)
        assertFalse(simple<SimpleSelector.Attribute>("[a]").anyNamespace)
        assertInvalid("b|a", "b|*", "[b|a]", "* |a|b", "*| a", "| a", "|", "*|", "[*]", "[*|*]", "[* |a]", "[*| a]")
    }

    // https://drafts.csswg.org/selectors-4/#attribute-selectors
    @Test
    fun attributes() {
        val matchers = mapOf(
            "=" to AttributeMatcher.EQUALS, "~=" to AttributeMatcher.INCLUDES, "|=" to AttributeMatcher.DASH,
            "^=" to AttributeMatcher.PREFIX, "$=" to AttributeMatcher.SUFFIX, "*=" to AttributeMatcher.SUBSTRING
        )
        for ((text, matcher) in matchers) {
            for (selector in listOf("[a${text}b]", "[ a $text \"b\" ]", "[*|a$text'b']")) {
                val attribute = simple<SimpleSelector.Attribute>(selector)
                assertEquals(matcher, attribute.matcher, selector)
                assertEquals("a", attribute.name.original, selector)
                assertEquals("b", attribute.value, selector)
                assertEquals(CaseFlag.NONE, attribute.caseFlag, selector)
            }
        }
        assertEquals(AttributeMatcher.EXISTS, simple<SimpleSelector.Attribute>("[ a ]").matcher)
        assertEquals(CaseFlag.INSENSITIVE, simple<SimpleSelector.Attribute>("[a=b i]").caseFlag)
        assertEquals(CaseFlag.INSENSITIVE, simple<SimpleSelector.Attribute>("[a='b'I]").caseFlag)
        assertEquals(CaseFlag.SENSITIVE, simple<SimpleSelector.Attribute>("[a=b S ]").caseFlag)
        assertInvalid(
            "[]", "[a b]", "[a=]", "[a=1]", "[a=#b]", "[a=b c]", "[a=b i i]", "[a i]", "[a! =b]", "[a~ =b]", "[a==b]",
            "[1]", "['a']", "[a=b,c]", "[[a]]"
        )
    }

    // https://drafts.csswg.org/css-syntax-3/#anb-production
    @Test
    fun `An+B`() {
        fun assertNth(step: Int, offset: Int, vararg arguments: String) = arguments.forEach {
            val nth = simple<SimpleSelector.Nth>(":nth-child($it)")
            assertEquals(step to offset, nth.step to nth.offset, it)
        }
        assertNth(2, 1, "odd", " ODD ", "2n+1", "2N + 1", "+2n+1", "2n +1", "2n+ 1")
        assertNth(2, 0, "even", "2n", "2n+0", "2n-0")
        assertNth(0, 5, "5", "+5", "0n+5", "05")
        assertNth(0, -5, "-5")
        assertNth(1, 0, "n", "+n", "1n")
        assertNth(-1, 0, "-n", "-1n")
        assertNth(1, -2, "n-2", "+n-2", "n - 2", "n- 2", "n -2", "1n-2")
        assertNth(-1, -2, "-n-2", "-n- 2", "-n - 2")
        assertNth(-1, 3, "-n+3", "-n + 3")
        assertNth(3, -2, "3n-2", "3n- 2", "3n - 2", "3\\6e -2")
        // Numbers that don't fit in an Int are limited
        assertNth(Int.MAX_VALUE, Int.MAX_VALUE, "99999999999n + 99999999999", "99999999999n+99999999999")
        assertNth(-Int.MAX_VALUE, -Int.MAX_VALUE, "-99999999999n - 99999999999", "-99999999999n-99999999999")
        for (argument in listOf(
            "", "+ n", "+ 5", "- n", "+-n", "--n", "+odd", "-even", "n + +1", "n + -1", "n- -1", "n-+1", "n 1", "2 n",
            "n+", "n-", "1.5", "1.0n", "1e1", "n+1.0", "n-1a", "2m", "a", "5%", "n+1 2", "'odd'", "n-1-1"
        )) {
            assertInvalid(":nth-child($argument)")
        }
    }

    @Test
    fun `nth pseudo-classes`() {
        fun assertNth(selector: String, fromEnd: Boolean, ofType: Boolean) {
            val nth = simple<SimpleSelector.Nth>(selector)
            assertEquals(fromEnd, nth.fromEnd, selector)
            assertEquals(ofType, nth.ofType, selector)
            assertNull(nth.of, selector)
        }
        assertNth(":nth-child(1)", fromEnd = false, ofType = false)
        assertNth(":nth-last-child(1)", fromEnd = true, ofType = false)
        assertNth(":nth-of-type(1)", fromEnd = false, ofType = true)
        assertNth(":nth-last-of-type(1)", fromEnd = true, ofType = true)
        assertNth(":last-of-type", fromEnd = true, ofType = true)
        assertEquals(2, simple<SimpleSelector.Nth>(":NTH-CHILD(2n OF a b, .c)").of!!.size)
        assertEquals(1, simple<SimpleSelector.Nth>(":nth-last-child(1 of a)").of!!.size)
        assertInvalid(
            ":nth-child", ":nth-child(1 a)", ":nth-child(1 of)", ":nth-child(1 of a,)", ":nth-child(1 of :unknown)",
            ":nth-of-type(1 of a)", ":nth-last-of-type(1 of a)", ":nth-child(1, 2)"
        )
    }

    // https://drafts.csswg.org/selectors-4/#parse-as-a-forgiving-selector-list
    @Test
    fun `forgiving lists leave out what is invalid`() {
        fun assertCount(count: Int, vararg arguments: String) = arguments.forEach {
            assertEquals(count, simple<SimpleSelector.Is>(":is($it)").selectors.size, it)
            assertEquals(count, simple<SimpleSelector.Is>(":where($it)").selectors.size, it)
        }
        assertCount(0, "", " ", ",", ":unknown", "::before", "> a", "a >", "1", "b|a", "!;@a", "{a, b}", "(a, b)")
        assertCount(1, "a,", ",a", "a,,", ":unknown, a", "a, ::before", "a, [1, 2]", ":is(a, 1)", ":not(:not()), a")
        assertCount(2, "a b, c > d", "a, :unknown(b, c), d")
        assertInvalid(":is", ":is(a))", ":is(a])", ":is(url(a b))")
    }

    @Test
    fun `many invalid items in a deeply nested forgiving list`() {
        var selectors = parse(":is(".repeat(199) + "!,".repeat(50_000) + "a")
        repeat(199) { selectors = (selectors.single().parts.single().compound.single() as SimpleSelector.Is).selectors }
        assertEquals("a", (selectors.single().parts.single().compound.single() as SimpleSelector.Type).name!!.original)
    }

    @Test
    fun `many forgiving lists in deep nesting`() {
        var selectors = parse(":not(".repeat(198) + ":is(a),".repeat(50_000) + "a")
        repeat(198) {
            selectors = (selectors.single().parts.single().compound.single() as SimpleSelector.Not).selectors
        }
        assertEquals(50_001, selectors.size)
    }

    @Test
    fun `errors after a forgiving list keep their message`() {
        for (selector in listOf(":other", ":is(!):other", ":is(:is(!), !) :other", ":not(:is(!), :other)")) {
            val error = assertFailsWith<SelectorSyntaxException>(selector) { parse(selector) }
            assertEquals("Unknown pseudo-class :other", error.message, selector)
        }
    }

    @Test
    fun `not and has are not forgiving`() {
        assertEquals(2, simple<SimpleSelector.Not>(":not(a b, c)").selectors.size)
        assertInvalid(":not()", ":not(a,)", ":not(a, :unknown)", ":not(::before)", ":not(> a)", ":not")
        assertInvalid(":has()", ":has(a,)", ":has(a, :unknown)", ":has(::before)", ":has(> > a)", ":has(>)", ":has")
    }

    // https://drafts.csswg.org/selectors-4/#relational
    @Test
    fun `has takes relative selectors`() {
        val has = simple<SimpleSelector.Has>(":has(a, > b, + c, ~ d e)")
        assertEquals(
            listOf(
                Combinator.DESCENDANT, Combinator.CHILD, Combinator.NEXT_SIBLING, Combinator.SUBSEQUENT_SIBLING
            ),
            has.selectors.map { it.parts.first().combinator }
        )
        assertEquals(2, has.selectors.last().parts.size)
    }

    @Test
    fun `has can not be nested`() {
        assertInvalid(":has(:has(a))", ":has(a :not(:has(b)))", ":has(:nth-child(1 of :has(a)))")
        assertValid(":has(a):has(b)", ":not(:has(a), :has(b))")

        val inside = simple<SimpleSelector.Has>(":has(:is(:has(a), b))").selectors.single().parts.single()
        assertEquals(1, (inside.compound.single() as SimpleSelector.Is).selectors.size)
        assertEquals(1, simple<SimpleSelector.Is>(":is(:has(:unknown), :has(a))").selectors.size)
        assertInvalid(":has(:is(:has(a)), :has(b))")
    }

    @Test
    fun `pseudo-class arguments`() {
        assertEquals(listOf("en", "*-Latn", ""), simple<SimpleSelector.Lang>(":lang(en, '*-Latn', '')").ranges)
        assertEquals(listOf("*-Latn"), simple<SimpleSelector.Lang>(":lang(\\*-Latn)").ranges)
        assertEquals("rtl", simple<SimpleSelector.Dir>(":dir( RTL )").direction)
        assertEquals(listOf(1, 2), simple<SimpleSelector.Heading>(":heading(1, 2)").levels)
        assertValid(":dir(other)", ":state(a)", ":host(a)", ":host(a.b)")
        assertInvalid(
            ":lang", ":lang()", ":lang(en,)", ":lang(en fr)", ":lang(1)", ":lang(*-Latn)", ":dir", ":dir()",
            ":dir('ltr')", ":dir(ltr rtl)", ":heading()", ":heading(a)", ":heading(1.5)", ":heading(1 2)", ":state",
            ":state()", ":state(a b)", ":host()", ":host(a b)", ":host(a, b)"
        )
    }

    @Test
    fun `pseudo-class names`() {
        assertValid(":root", ":Any-Link", ":-webkit-autofill", ":is(a)", ":WHERE(a)")
        // The Kelvin sign is not a k
        assertInvalid(":unknown", ":unknown()", ":chec\u212Aed", ":root()", ":hover(a)", ":-webkit-a", ":1", ":'root'")
    }

    // https://drafts.csswg.org/selectors-4/#pseudo-element-syntax
    @Test
    fun `pseudo-elements come last`() {
        for (selector in listOf(
            "::before", "::part(a)", "::part( a b )", "::part(a/**/b)", "a::AFTER", "a > ::marker",
            ":before", "a:first-line", "::before:hover", "::before::marker", "::slotted(a)", "::highlight(a)",
            "::-webkit-a"
        )) {
            assertTrue(parse(selector).single().selectsPseudoElement, selector)
        }
        assertEquals(listOf(true, false), parse("::before, a").map { it.selectsPseudoElement })
        assertInvalid(
            "::before a", "::before > a", "::before.a", "::before#a", "::before[a]", "::before:root", ":marker",
            "::unknown", "::-webkit-a()", "::before()", "::part()", "::part(a, b)", ":: before",
            ": :before", "::", ":::before", "::hover", "::before::before", "::before:not(p)", "::slotted(a b)",
            "::highlight(inherit)"
        )
    }

    @Test
    fun `nesting has a limit`() {
        fun nested(levels: Int, open: String, close: String) = open.repeat(levels) + "a" + close.repeat(levels)
        assertValid(nested(200, ":not(", ")"), nested(200, ":is(", ")"))
        assertValid(":not(".repeat(199) + "[a]" + ")".repeat(199), ":is(${nested(199, "[", "]")})")
        assertValid(List(201) { ":not(a)" }.joinToString(""))
        assertInvalid(nested(201, ":not(", ")"), nested(201, ":is(", ")"), ":is(${nested(200, "[", "]")})")
        assertInvalid(":not(".repeat(200) + "[a]" + ")".repeat(200))
    }
}
