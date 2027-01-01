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

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The language tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef: css/selectors/i18n/ and
 * css/selectors/selectors-4/lang-*.html.
 */
class WptCssLangTest {

    // 014 allows both results.
    @Test
    fun `lang and language attributes`() = runCases(41) {
        fun box(test: String, selector: String, expected: Boolean) = case("css3-selectors-lang-$test") {
            val page = wptPage("css/selectors/i18n/css3-selectors-lang-$test.html")
            assertEquals(expected, page.byId("box").matches(selector), selector)
        }

        box("001", "#box:lang(es)", true)
        box("002", "#box:lang(es)", true)
        box("004", "#box:lang(es)", true)
        box("005", "#box:lang(es)", true)
        box("006", "#box:lang(es-MX)", false)
        box("007", "#box:lang(es-MX)", false)
        box("008", "#box:lang(en-GB)", true)
        box("009", "#box:lang(en-GB)", true)
        box("010", "#box:lang(en-GB)", false)
        box("011", "#box:lang(az-Arab-IR)", true)
        box("012", "#box:lang(az-Arab-IR)", false)
        box("015", "#box:lang(az-Arab-IR)", true)
        box("016", "#box:lang(es)", false)
        box("021", "#box[lang|='es']", true)
        box("022", "#box[lang|='es']", false)
        box("024", "#box[lang|='es']", true)
        box("025", "#box[lang|='es']", true)
        box("026", "#box[lang|='es-MX']", false)
        box("027", "#box[lang|='es']", false)
        box("028", "#box[lang|='en-GB']", true)
        box("029", "#box[lang|='en-GB']", true)
        box("030", "#box[lang|='es-GB']", false)
        box("031", "#box[lang|='az-Arab-IR']", true)
        box("032", "#box[lang|='az-Arab-IR']", false)
        box("034", "#box[lang|='cs-CZ']", false)
        box("035", "#box[lang|='az-Arab-IR']", true)
        box("036", "#box[lang|='es']", false)
        box("041", "#box[lang='es']", true)
        box("042", "#box[lang='es']", false)
        box("044", "#box[lang='es']", true)
        box("045", "#box[lang='es']", false)
        box("046", "#box[lang='es-MX']", false)
        box("047", "#box[lang='es']", false)
        box("048", "#box[lang='en-GB']", true)
        box("049", "#box[lang='en-GB']", false)
        box("050", "#box[lang='en-GB']", false)
        box("051", "#box[lang='az-Arab-IR']", true)
        box("052", "#box[lang='az-Arab-IR']", false)
        box("054", "#box[lang='cs-CZ']", false)
        box("055", "#box[lang='az-Arab-IR']", true)
        box("056", "#box[lang='es']", false)
    }

    @Test
    fun `lang with wildcards and lists`() = runCases(26) {
        fun text(test: String, selector: String, expected: Boolean) = case("lang-$test") {
            val page = wptPage("css/selectors/selectors-4/lang-$test.html")
            val element = page.elementsNamed("span").lastOrNull() ?: page.elementsNamed("div").single()
            assertEquals(expected, element.matches(selector), selector)
        }

        // The rules that have a number as an argument are dropped.
        fun invalid(test: String, selector: String) = case("lang-$test") {
            assertInvalid(selector, wptPage("css/selectors/selectors-4/lang-$test.html"))
        }

        text("000", ":lang(en-US)", true)
        text("001", ":lang(fr)", true)
        text("002", ":lang(\"FR\")", true)
        text("003", ":lang(\"Fr\")", true)
        text("004", ":lang(\"fr\")", true)
        text("005", ":lang(\"fr-CH\")", false)
        text("006", ":lang(\"fr-CH\")", false)
        text("007", ":lang(\"*-CH\")", true)
        text("008", ":lang(\"*-Latn\")", true)
        text("009", ":lang(\"fr-FR\")", true)
        text("010", ":lang(\"*-FR\")", true)
        text("011", ":lang(\"fr\", \"nl\", \"de\")", true)
        text("012", ":lang(de, nl, fr)", true)
        invalid("013", ":lang(de, nl, 0, fr)")
        invalid("014", ":lang(0)")
        text("015", ":lang(\\*-FR)", true)
        text("016", ":lang(fr)", true)
        text("017", ":lang(\"fr-x-foobar\")", true)
        text("018", ":lang(\"*-x-foobar\")", true)
        text("019", ":lang(\"fr-x-foobar\")", false)
        text("020", ":lang(\"iw\")", true)
        text("021", "span span:lang(\"*-gb\")", true)
        text("022", ":lang(\"i-navajo\")", true)
        text("023", ":lang(\"x\")", true)
        text("024", ":lang(\"art\")", true)
        text("025", ":lang(\"art\")", true)
    }

    @Test
    fun `lang with singleton subtags`() = runCases(10) {
        val page = wptPage("css/selectors/selectors-4/lang-singleton-subtag-matching.html")

        fun count(range: String, expected: Int) = case(":lang($range)") {
            assertEquals(expected, page.querySelectorAll(":lang($range)").size)
        }

        fun languages(range: String, vararg expected: String) = case(":lang($range)") {
            assertEquals(expected.toList(), page.querySelectorAll(":lang($range)").map { it.getAttribute("lang") })
        }

        count("fr-x", 2)
        languages("fr-x", "fr-x", "fr-x-standard")
        count("fr-standard", 1)
        count("fr", 3)
        languages("cocoa-1", "cocoa-1-bar")
        languages("cocoa-a", "cocoa-a-bar")
        count("cocoa-bar", 0)
        languages("en-x", "en-x-private")
        count("zh-x", 2)
        count("en-private", 0)
    }

    @Test
    fun `lang outside of a document`() = runCases(1) {
        case("lang-pseudo-class-disconnected") {
            val page = wptPage("css/selectors/i18n/lang-pseudo-class-disconnected.html")
            val container = page.byId("container")
            val span = container.querySelector("span")!!
            assertTrue(span.matches(":lang(zh)"))
            container.parent!!.removeChild(container)
            assertTrue(span.matches(":lang(zh)"))

            val other = TreeNode.createElement("div")
            other.setInnerHtml("<div lang=\"fr\"><span></span></div>")
            val french = other.querySelector("span")!!
            assertTrue(french.matches(":lang(fr)"))
            val parent = french.parent!!
            other.removeChild(parent)
            page.body.appendChild(parent)
            assertTrue(french.matches(":lang(fr)"))
        }
    }

    @Test
    fun `empty language`() = runCases(1) {
        case("lang-pseudo-class-empty-attribute") {
            val page = wptXmlPage("css/selectors/i18n/lang-pseudo-class-empty-attribute.xhtml")
            page.assertNotMatches("span:lang(de)", "emptyLang emptyXmlLang")
            page.assertMatches("span:lang(de)", "noLang")
        }
    }
}
