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
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * web-platform-tests css/selectors/attribute-selectors/attribute-case: semantics.html, syntax.html and cssom.html
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 *
 * The rows with an @namespace rule are left out, and so are the runs in an XML document.
 */
internal class WptCssAttributeCaseTest {

    private class Row(val selector: String, vararg val attributes: Attribute)

    private fun attribute(name: String, value: String) = Attribute(localName = name, value = value)

    private val matching = listOf(
        Row("[foo='BAR'] /* sanity check (match) */", attribute("foo", "BAR")),
        Row("[foo='bar'] /* sanity check (match) */", attribute("foo", "bar")),
        Row("[align='left'] /* sanity check (match) */", attribute("align", "left")),
        Row("[class~='a'] /* sanity check (match) */", attribute("class", "X a b")),
        Row("[class~='A'] /* sanity check (match) */", attribute("class", "x A B")),
        Row("[id^='a'] /* sanity check (match) */", attribute("id", "ab")),
        Row("[id\$='A'] /* sanity check (match) */", attribute("id", "XA")),
        Row("[lang|='a'] /* sanity check (match) */", attribute("lang", "a-b")),
        Row("[lang*='A'] /* sanity check (match) */", attribute("lang", "XAB")),
        Row("[foo='bar' i]", attribute("foo", "BAR")),
        Row("[foo='' i]", attribute("foo", "")),
        Row("[foo='a\u0308' i] /* COMBINING in both */", attribute("foo", "A\u0308")),
        Row("[foo='A\u0308' i] /* COMBINING in both */", attribute("foo", "a\u0308")),
        Row(
            "[*|foo='bar' i]",
            attribute("foo", "x"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "BAR"),
            Attribute("c", null, "foo", "x")
        ),
        Row(
            "[*|foo='bar' i]",
            attribute("foo", "BAR"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "x"),
            Attribute("c", null, "foo", "x")
        ),
        Row("[align='left' i]", attribute("align", "LEFT")),
        Row("[align='LEFT' i]", attribute("align", "left")),
        Row("[class~='a' i]", attribute("class", "X A B")),
        Row("[class~='A' i]", attribute("class", "x a b")),
        Row("[id^='a' i]", attribute("id", "AB")),
        Row("[id\$='A' i]", attribute("id", "xa")),
        Row("[lang|='a' i]", attribute("lang", "A-B")),
        Row("[lang*='A' i]", attribute("lang", "xab")),
        Row("[*|lang='a' i]", Attribute(Namespaces.XML, null, "lang", "A")),
        Row("[*|lang='A' i]", Attribute(Namespaces.XML, null, "lang", "a")),
        Row("[foo='bar' i][foo='bar' i]", attribute("foo", "BAR")),
        Row("[foo='BAR'][foo='bar' i]", attribute("foo", "BAR")),
        Row("[foo='bar' i][foo='BAR']", attribute("foo", "BAR")),
        Row("[foo='bar' s]", attribute("foo", "bar")),
        Row("[foo='' s]", attribute("foo", "")),
        Row("[foo='a\u0308' s] /* COMBINING in both */", attribute("foo", "a\u0308")),
        Row(
            "[*|foo='bar' s]",
            attribute("foo", "x"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "bar"),
            Attribute("c", null, "foo", "x")
        ),
        Row(
            "[*|foo='bar' s]",
            attribute("foo", "bar"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "x"),
            Attribute("c", null, "foo", "x")
        ),
        Row("[align='left' s]", attribute("align", "left")),
        Row("[align='LEFT' s]", attribute("align", "LEFT")),
        Row("[class~='a' s]", attribute("class", "x a b")),
        Row("[class~='A' s]", attribute("class", "X A B")),
        Row("[id^='a' s]", attribute("id", "ab")),
        Row("[id\$='A' s]", attribute("id", "XA")),
        Row("[lang|='a' s]", attribute("lang", "a-b")),
        Row("[lang*='A' s]", attribute("lang", "XAB")),
        Row("[*|lang='a' s]", Attribute(Namespaces.XML, null, "lang", "a")),
        Row("[*|lang='A' s]", Attribute(Namespaces.XML, null, "lang", "A")),
        Row("[foo='BAR' s][foo='BAR' s]", attribute("foo", "BAR"))
    )

    private val matchingInHtmlOnly = listOf(
        Row("[align='left'] /* sanity check (match HTML) */", attribute("align", "LEFT")),
        Row("[align='LEFT'] /* sanity check (match HTML) */", attribute("align", "left")),
        Row("[lang|='a'] /* sanity check (match HTML) */", attribute("lang", "A-B")),
        Row("[lang*='A'] /* sanity check (match HTML) */", attribute("lang", "xab"))
    )

    private val notMatching = listOf(
        Row("[missingattr] /* sanity check (no match) */", attribute("foo", "BAR")),
        Row("[foo='bar'] /* sanity check (no match) */", attribute("foo", "BAR")),
        Row("[class~='a'] /* sanity check (no match) */", attribute("class", "X A B")),
        Row("[class~='A'] /* sanity check (no match) */", attribute("class", "x a b")),
        Row("[id^='a'] /* sanity check (no match) */", attribute("id", "AB")),
        Row("[id\$='A']", attribute("id", "xa")),
        Row("[*|lang='a'] /* sanity check (no match) */", Attribute(Namespaces.XML, null, "lang", "A")),
        Row("[*|lang='A'] /* sanity check (no match) */", Attribute(Namespaces.XML, null, "lang", "a")),
        Row("[foo='' i]", attribute("foo", "BAR")),
        Row("[foo='\u0000' i] /* \\0 in selector */", attribute("foo", "")),
        Row("[foo='' i] /* \\0 in attribute */", attribute("foo", "\u0000")),
        Row("[foo='ä' i]", attribute("foo", "Ä")),
        Row("[foo='Ä' i]", attribute("foo", "ä")),
        Row("[foo='a\u0308' i] /* COMBINING in selector */", attribute("foo", "Ä")),
        Row("[foo~='a\u0308' i] /* COMBINING in selector */", attribute("foo", "ä")),
        Row("[foo^='A\u0308' i] /* COMBINING in selector */", attribute("foo", "Ä")),
        Row("[foo\$='A\u0308' i] /* COMBINING in selector */", attribute("foo", "ä")),
        Row("[foo*='ä' i] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo|='ä' i] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='Ä' i] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='Ä' i] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='a\u0308' i] /* COMBINING in selector */", attribute("foo", "a")),
        Row("[foo='a\u0308' i] /* COMBINING in selector */", attribute("foo", "A")),
        Row("[foo='A\u0308' i] /* COMBINING in selector */", attribute("foo", "a")),
        Row("[foo='A\u0308' i] /* COMBINING in selector */", attribute("foo", "A")),
        Row("[foo='a' i] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='A' i] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='a' i] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='A' i] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='i' i]", attribute("foo", "\u0130")),
        Row("[foo='i' i]", attribute("foo", "\u0131")),
        Row("[foo='I' i]", attribute("foo", "\u0130")),
        Row("[foo='I' i]", attribute("foo", "\u0131")),
        Row("[foo='\u0130' i]", attribute("foo", "i")),
        Row("[foo='\u0131' i]", attribute("foo", "i")),
        Row("[foo='\u0130' i]", attribute("foo", "I")),
        Row("[foo='\u0131' i]", attribute("foo", "I")),
        Row("[foo='bar' i]", attribute("foo", "x"), Attribute("a", null, "foo", "BAR")),
        Row("[|foo='bar' i]", attribute("foo", "x"), Attribute("a", null, "foo", "BAR")),
        Row("[foo='bar' i]", attribute("FOO", "bar")),
        Row("[foo='\t' i] /* tab in selector */", attribute("foo", " ")),
        Row("[foo=' ' i] /* tab in attribute */", attribute("foo", "\t")),
        Row("[foo='bar' i][foo='bar']", attribute("foo", "BAR")),
        Row("[foo='bar' i]", attribute("baz", "BAR")),
        Row("[foo^='é' i]", attribute("foo", "É")),
        Row("[foo\$='é' i]", attribute("foo", "É")),
        Row("[foo*='é' i]", attribute("foo", "É")),
        Row("[foo|='é' i]", attribute("foo", "É")),
        Row("[foo^='É' i]", attribute("foo", "é")),
        Row("[foo\$='É' i]", attribute("foo", "é")),
        Row("[foo*='É' i]", attribute("foo", "é")),
        Row("[foo|='É' i]", attribute("foo", "é")),
        Row("[foo='' s]", attribute("foo", "BAR")),
        Row("[foo='\u0000' s] /* \\0 in selector */", attribute("foo", "")),
        Row("[foo='' s] /* \\0 in attribute */", attribute("foo", "\u0000")),
        Row("[foo='ä' s]", attribute("foo", "Ä")),
        Row("[foo='Ä' s]", attribute("foo", "ä")),
        Row("[foo='a\u0308' s] /* COMBINING in selector */", attribute("foo", "Ä")),
        Row("[foo~='a\u0308' s] /* COMBINING in selector */", attribute("foo", "ä")),
        Row("[foo^='A\u0308' s] /* COMBINING in selector */", attribute("foo", "Ä")),
        Row("[foo\$='A\u0308' s] /* COMBINING in selector */", attribute("foo", "ä")),
        Row("[foo*='ä' s] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo|='ä' s] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='Ä' s] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='Ä' s] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='a\u0308' s] /* COMBINING in selector */", attribute("foo", "a")),
        Row("[foo='a\u0308' s] /* COMBINING in selector */", attribute("foo", "A")),
        Row("[foo='A\u0308' s] /* COMBINING in selector */", attribute("foo", "a")),
        Row("[foo='A\u0308' s] /* COMBINING in selector */", attribute("foo", "A")),
        Row("[foo='a' s] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='A' s] /* COMBINING in attribute */", attribute("foo", "a\u0308")),
        Row("[foo='a' s] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='A' s] /* COMBINING in attribute */", attribute("foo", "A\u0308")),
        Row("[foo='i' s]", attribute("foo", "\u0130")),
        Row("[foo='i' s]", attribute("foo", "\u0131")),
        Row("[foo='I' s]", attribute("foo", "\u0130")),
        Row("[foo='I' s]", attribute("foo", "\u0131")),
        Row("[foo='\u0130' s]", attribute("foo", "i")),
        Row("[foo='\u0131' s]", attribute("foo", "i")),
        Row("[foo='\u0130' s]", attribute("foo", "I")),
        Row("[foo='\u0131' s]", attribute("foo", "I")),
        Row("[foo='bar' s]", attribute("foo", "x"), Attribute("a", null, "foo", "BAR")),
        Row("[|foo='bar' s]", attribute("foo", "x"), Attribute("a", null, "foo", "BAR")),
        Row("[foo='bar' s]", attribute("FOO", "bar")),
        Row("[foo='\t' s] /* tab in selector */", attribute("foo", " ")),
        Row("[foo=' ' s] /* tab in attribute */", attribute("foo", "\t")),
        Row("[foo='bar' s][foo='bar']", attribute("foo", "BAR")),
        Row("[foo='bar' s]", attribute("baz", "BAR")),
        Row("[foo='bar' s]", attribute("foo", "BAR")),
        Row("[foo='a\u0308' s] /* COMBINING in both */", attribute("foo", "A\u0308")),
        Row("[foo='A\u0308' s] /* COMBINING in both */", attribute("foo", "a\u0308")),
        Row(
            "[*|foo='bar' s]",
            attribute("foo", "x"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "BAR"),
            Attribute("c", null, "foo", "x")
        ),
        Row(
            "[*|foo='bar' s]",
            attribute("foo", "BAR"),
            Attribute("a", null, "foo", "x"),
            Attribute("b", null, "foo", "x"),
            Attribute("c", null, "foo", "x")
        ),
        Row("[align='left' s]", attribute("align", "LEFT")),
        Row("[align='LEFT' s]", attribute("align", "left")),
        Row("[class~='a' s]", attribute("class", "X A B")),
        Row("[class~='A' s]", attribute("class", "x a b")),
        Row("[id^='a' s]", attribute("id", "AB")),
        Row("[id\$='A' s]", attribute("id", "xa")),
        Row("[lang|='a' s]", attribute("lang", "A-B")),
        Row("[lang*='A' s]", attribute("lang", "xab")),
        Row("[*|lang='a' s]", Attribute(Namespaces.XML, null, "lang", "A")),
        Row("[*|lang='A' s]", Attribute(Namespaces.XML, null, "lang", "a")),
        Row("[foo='bar' s][foo='bar' s]", attribute("foo", "BAR")),
        Row("[foo='BAR' s][foo='bar']", attribute("foo", "BAR")),
        Row("[foo='bar'][foo='BAR' s]", attribute("foo", "BAR")),
        Row("[foo='BAR'][foo='bar' s]", attribute("foo", "BAR")),
        Row("[foo='bar' s][foo='BAR']", attribute("foo", "bar"))
    )

    private val valid = listOf(
        "[foo='BAR'] /* sanity check (valid) */",
        "[baz='quux'] /* sanity check (valid) */",
        "[foo='bar' i]",
        "[foo='bar' I]",
        "[foo=bar i]",
        "[foo=\"bar\" i]",
        "[foo='bar'i]",
        "[foo='bar'i ]",
        "[foo='bar' i ]",
        "[foo='bar' /**/ i]",
        "[foo='bar' i /**/ ]",
        "[foo='bar'/**/i/**/]",
        "[foo=bar/**/i]",
        "[foo='bar'\ti\t] /* \\t */",
        "[foo='bar'\ni\n] /* \\n */",
        "[foo='bar'\ri\r] /* \\r */",
        "[foo='bar' \\i]",
        "[foo='bar' \\69]",
        "[foo='bar' \\49]",
        "[foo~='bar' i]",
        "[foo^='bar' i]",
        "[foo\$='bar' i]",
        "[foo*='bar' i]",
        "[foo|='bar' i]",
        "[|foo='bar' i]",
        "[*|foo='bar' i]",
        "[baz='quux' s]",
        "[baz='quux' S]",
        "[baz=quux s]",
        "[baz=\"quux\" s]",
        "[baz='quux's]",
        "[baz='quux's ]",
        "[baz='quux' s ]",
        "[baz='quux' /**/ s]",
        "[baz='quux' s /**/ ]",
        "[baz='quux'/**/s/**/]",
        "[baz=quux/**/s]",
        "[baz='quux'\ts\t] /* \\t */",
        "[baz='quux'\ns\n] /* \\n */",
        "[baz='quux'\rs\r] /* \\r */",
        "[baz='quux' \\s]",
        "[baz='quux' \\73]",
        "[baz='quux' \\53]",
        "[baz~='quux' s]",
        "[baz^='quux' s]",
        "[baz\$='quux' s]",
        "[baz*='quux' s]",
        "[baz|='quux' s]",
        "[|baz='quux' s]",
        "[*|baz='quux' s]"
    )

    private val invalid = listOf(
        "[foo[ /* sanity check (invalid) */",
        "[foo='bar' i i]",
        "[foo i ='bar']",
        "[foo= i 'bar']",
        "[i foo='bar']",
        "[foo='bar' i\u0000] /* \\0 */",
        "[foo='bar' \u0130]",
        "[foo='bar' \u0131]",
        "[foo='bar' ii]",
        "[foo='bar' ij]",
        "[foo='bar' j]",
        "[foo='bar' \\\\i]",
        "[foo='bar' \\\\69]",
        "[foo='bar' i()]",
        "[foo='bar' i ()]",
        "[foo='bar' () i]",
        "[foo='bar' (i)]",
        "[foo='bar' i []]",
        "[foo='bar' [] i]",
        "[foo='bar' [i]]",
        "[foo='bar' i {}]",
        "[foo='bar' {} i]",
        "[foo='bar' {i}]",
        "[foo='bar' 1i]",
        "[foo='bar' 1]",
        "[foo='bar' 'i']",
        "[foo='bar' url(i)]",
        "[foo='bar' ,i]",
        "[foo='bar' i,]",
        "[foo='bar']i",
        "[foo='bar' |i]",
        "[foo='bar' \\|i]",
        "[foo='bar' *|i]",
        "[foo='bar' \\*|i]",
        "[foo='bar' *]",
        "[foo='bar' \\*]",
        "[foo i]",
        "[foo/**/i]"
    )

    // The serializations it expects can't be checked, only that the selectors are valid
    private val cssom = listOf(
        "[foo=\"bar\"] /* sanity check */",
        "[foo=\"bar\" i]",
        "[foo=\"bar\" /**/ i]",
        "[foo=\"bar\"/**/i]",
        "[*|foo=\"bar\" i]",
        "[foo=\"bar\" s]",
        "[foo=\"bar\" /**/ s]",
        "[foo=\"bar\"/**/s]",
        "[*|foo=\"bar\" s]",
        "[class~=\"bar\"]",
        "[class~=\"bar\" i]",
        "[class~=\"bar\" s]"
    )

    private val doctypes = mapOf(QuirksMode.NO_QUIRKS to "<!DOCTYPE html>", QuirksMode.QUIRKS to "")

    // Each case stands for two subtests: one reads a style set through the selector and one calls querySelector
    @Test
    fun `semantics`() = runCases(expectedCount = 312) {
        for ((mode, doctype) in doctypes) {
            for (row in matching + matchingInHtmlOnly) case("${row.selector} in $mode") {
                val (document, div) = pageWithDiv(doctype, row)
                assertSame(div, document.querySelector(row.selector))
            }
            for (row in notMatching) case("${row.selector} ${row.attributes.toList()} in $mode") {
                val (document, _) = pageWithDiv(doctype, row)
                assertNull(document.querySelector(row.selector))
            }
        }
    }

    private fun pageWithDiv(doctype: String, row: Row): Pair<TreeNode, TreeNode> {
        val document = parsePage("$doctype<style></style>")
        val div = TreeNode.createElement("div", attributes = row.attributes.toList())
        document.body.appendChild(div)
        return document to div
    }

    // As above, a case stands for two subtests
    @Test
    fun `syntax`() = runCases(expectedCount = 176) {
        for ((mode, doctype) in doctypes) {
            val document = parsePage("$doctype<style></style><div id=\"test\" foo=\"BAR\" baz=\"quux\"></div>")
            assertEquals(mode, document.quirksMode)
            for (selector in valid) case("$selector in $mode") {
                assertSame(document.byId("test"), document.querySelector(selector))
            }
            for (selector in invalid) case("$selector in $mode") { assertInvalid(selector, document) }
        }
    }

    @Test
    fun `cssom`() = runCases(expectedCount = 12) {
        for (selector in cssom) case(selector) { assertValid(selector) }
    }
}
