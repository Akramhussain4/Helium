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
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The files of web-platform-tests dom/nodes/ named above the tests
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomNamesAndValuesTest {

    // Element-matches-namespaced-elements.html

    @Test
    fun `matches with an empty namespace`() {
        assertTrue(TreeNode.createElement("element", namespace = null).matches("element"))
    }

    @Test
    fun `matches with a namespace`() {
        assertTrue(TreeNode.createElement("h", "urn:ns").matches("h"))
    }

    @Test
    fun `matches with a namespace and any prefix`() {
        assertTrue(TreeNode.createElement("h", "urn:ns").matches("*|h"))
    }

    // ParentNode-querySelector-All-comma-selector.html

    @Test
    fun `basic selector list`() {
        val page = parsePage("<!DOCTYPE html>\n<h1>Hello world</h1>\n<h2>Goodbye, world</h2>")
        assertEquals(2, page.querySelectorAll("h1,h2").size)
    }

    @Test
    fun `repeated selectors on an empty element`() {
        val element = TreeNode.createElement("div")
        assertEquals(0, element.querySelectorAll(".foo, .foo, .bar").size)
        assertEquals(0, element.querySelectorAll(".foo, .foo, .bar").size)
    }

    // ParentNode-querySelector-argument-stringification.html, with the strings JavaScript turns the arguments into

    private val stringificationPage = parsePage(
        """
        <!DOCTYPE html>
        <div id="container">
          <strong>bold</strong>
          <em>italic 1</em>
          <em>italic 2</em>
          <p>paragraph</p>
        </div>
        """.trimIndent()
    )
    private val stringificationContainer = stringificationPage.byId("container")

    @Test
    fun `querySelector with a stringified array`() {
        assertEquals("bold", stringificationContainer.querySelector("strong")?.textContent)
    }

    @Test
    fun `querySelectorAll with a stringified array`() {
        assertEquals(3, stringificationContainer.querySelectorAll("strong,em").size)
    }

    @Test
    fun `querySelector with a stringified object`() {
        assertEquals("paragraph", stringificationContainer.querySelector("p")?.textContent)
    }

    // ParentNode-querySelector-case-insensitive.html

    private val caseInsensitivePage = parsePage("<!DOCTYPE html>\n<input name=\"User\" id=\"testInput\">")

    @Test
    fun `querySelector with the i flag`() {
        assertSame(
            caseInsensitivePage.byId("testInput"),
            caseInsensitivePage.querySelector("input[name*=user i]")
        )
    }

    @Test
    fun `querySelectorAll with the i flag`() {
        assertEquals(
            listOf(caseInsensitivePage.byId("testInput")),
            caseInsensitivePage.querySelectorAll("input[name*=user i]")
        )
    }

    // ParentNode-querySelectorAll-case-insensitive-attribute-flag.html

    private val attributeFlagPage = parsePage(
        """
        <!DOCTYPE html>
        <div id="testContainer">
          <div class="CasE">Test div with CasE class</div>
        </div>
        """.trimIndent()
    )

    @Test
    fun `lowercase i flag`() {
        assertEquals(1, attributeFlagPage.querySelectorAll("div[class=CasE i]").size)
    }

    @Test
    fun `uppercase I flag`() {
        assertEquals(1, attributeFlagPage.querySelectorAll("div[class=CasE I]").size)
    }

    // ParentNode-querySelector-empty-attribute-value.html

    private val emptyValuePage = parsePage(
        """
        <!DOCTYPE html>
        <div id="container">
          <div></div>
          <div title="">has empty title</div>
          <div title="yes">has non-empty title</div>
        </div>
        """.trimIndent()
    )

    @Test
    fun `empty attribute value`() {
        assertEquals(1, emptyValuePage.byId("container").querySelectorAll("div[title='']").size)
    }

    @Test
    fun `attribute presence and empty attribute value`() {
        assertEquals(1, emptyValuePage.byId("container").querySelectorAll("div[title][title='']").size)
    }

    // querySelector-empty-id.html

    @Test
    fun `empty ID attribute`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="root">
              <div id=""></div>
              <div id></div>
              <div></div>
            </div>
            """.trimIndent()
        )
        val root = page.byId("root")
        assertEquals(2, root.querySelectorAll("[id]").size)
        assertEquals(2, root.querySelectorAll("[id='']").size)
    }

    // ParentNode-querySelectors-space-and-dash-attribute-value.html

    private val spaceAndDashPage =
        parsePage("<!DOCTYPE html>\n<a title=\"test with - dash and space\" id=\"testme\">Test One</a>")

    @Test
    fun `querySelector with spaces and a dash in an attribute value`() {
        assertSame(
            spaceAndDashPage.byId("testme"),
            spaceAndDashPage.querySelector("a[title='test with - dash and space']")
        )
    }

    @Test
    fun `querySelectorAll with spaces and a dash in an attribute value`() {
        assertEquals(
            listOf(spaceAndDashPage.byId("testme")),
            spaceAndDashPage.querySelectorAll("a[title='test with - dash and space']")
        )
    }

    // ParentNode-querySelector-hyphen-prefix.html

    private val hyphenPage = parsePage("<!DOCTYPE html>\n<div id=\"-abc\" class=\"-xyz\"></div>")

    @Test
    fun `ID selector with a hyphen and letters`() {
        assertNotNull(hyphenPage.querySelector("#-abc"))
    }

    @Test
    fun `class selector with a hyphen and letters`() {
        assertNotNull(hyphenPage.querySelector(".-xyz"))
    }

    @Test
    fun `ID selector with a hyphen and numbers`() {
        assertFailsWith<SelectorSyntaxException> { hyphenPage.querySelector("#-123") }
    }

    @Test
    fun `class selector with a hyphen and numbers`() {
        assertFailsWith<SelectorSyntaxException> { hyphenPage.querySelector(".-123") }
    }

    // ParentNode-querySelector-invalid-comment-like.html

    private val commentLikeSelector =
        " //MAIN MENU - (used to keep mobile menu options hidden) // #tncms-region-nav-main-nav-right-nav"
    private val emptyPage = parsePage("<!DOCTYPE html>\n<body></body>")

    @Test
    fun `querySelector with a comment-like selector`() {
        assertFailsWith<SelectorSyntaxException> { emptyPage.querySelector(commentLikeSelector) }
    }

    @Test
    fun `querySelectorAll with a comment-like selector`() {
        assertFailsWith<SelectorSyntaxException> { emptyPage.querySelectorAll(commentLikeSelector) }
    }

    @Test
    fun `matches with a comment-like selector`() {
        val body = assertNotNull(emptyPage.querySelector("body"))
        assertFailsWith<SelectorSyntaxException> { body.matches(commentLikeSelector) }
    }

    // ParentNode-querySelector-tag-case.html

    private val tagCasePage = parsePage(
        """
        <!DOCTYPE html>
        <div id="container">
          <div class="box">
            <p id="p1">Paragraph 1</p>
            <p id="p2">Paragraph 2</p>
          </div>
        </div>

        <div id="container-for-3750"></div>
        """.trimIndent()
    )

    @Test
    fun `lowercase and uppercase div selectors`() {
        val boxDiv = assertNotNull(tagCasePage.querySelector("div.box"))
        assertSame(boxDiv, assertNotNull(tagCasePage.querySelector("DIV.box")))
    }

    @Test
    fun `lowercase and uppercase p selectors`() {
        val paragraph = assertNotNull(tagCasePage.querySelector("#container p#p1"))
        assertSame(paragraph, assertNotNull(tagCasePage.querySelector("#container P#p1")))
    }

    @Test
    fun `querySelectorAll with lowercase and uppercase p selectors`() {
        assertEquals(tagCasePage.querySelectorAll("div.box p"), tagCasePage.querySelectorAll("div.box P"))
    }

    @Test
    fun `mixed case selectors`() {
        assertEquals(2, tagCasePage.querySelectorAll("DIV.box p").size)
        assertEquals("p2", assertNotNull(tagCasePage.querySelector("div#container DIV.box P#p2")).id)
    }

    @Test
    fun `tag name case with child combinator`() {
        val div = TreeNode.createElement("div")
        val ul = TreeNode.createElement("ul")
        val li = TreeNode.createElement("li")
        ul.appendChild(li)
        div.appendChild(ul)
        assertEquals(listOf(ul), div.querySelectorAll("ul"))
        assertEquals(listOf(ul), div.querySelectorAll("UL"))
        assertEquals(listOf(li), div.querySelectorAll("ul > li"))
        assertEquals(listOf(li), div.querySelectorAll("UL > LI"))
    }

    @Test
    fun `tag name case with non-standard tag names`() {
        val container = tagCasePage.byId("container-for-3750")
        // document.createElement lowercases the name
        val element = TreeNode.createElement("myelement")
        element.appendChild(TreeNode.createText("Hello world"))
        container.appendChild(element)
        assertSame(element, container.querySelector("myelement"))
        assertSame(element, container.querySelector("myElement"))
    }

    // ParentNode-querySelectorAll-svg-class.html

    @Test
    fun `svg element with a class selector`() {
        val page = parsePage("<!DOCTYPE html>\n<div class=\"test\">\n</div>\n<svg class=\"test\">\n</svg>")
        assertEquals(1, page.querySelectorAll("svg.test").size)
    }

    // ParentNode-querySelectors-namespaces.html

    @Test
    fun `attribute with a namespace on svg`() {
        val page = parsePage("<!DOCTYPE html>\n<svg id=\"thesvg\" xlink:href=\"foo\"></svg>")
        val svg = page.byId("thesvg")
        assertSame(svg, page.querySelector("[*|href]"))
        assertEquals(listOf(svg), page.querySelectorAll("[*|href]"))
    }

    // svg-template-querySelector.html

    private val templatePage = parsePage(
        """
        <!DOCTYPE html>
        <template id="template1"><div></div></template>
        <template id="template2"><svg></svg></template>
        <template id="template3"><div><svg></svg></div></template>
        """.trimIndent()
    )

    private fun templateContent(selector: String): TreeNode =
        assertNotNull(assertNotNull(templatePage.querySelector(selector)).templateContent)

    @Test
    fun `template contents with HTML elements`() {
        assertNotNull(templateContent("#template1").querySelector("div"))
    }

    @Test
    fun `template contents with SVG elements`() {
        assertNotNull(templateContent("#template2").querySelector("svg"))
    }

    @Test
    fun `template contents with nested SVG elements`() {
        assertNotNull(assertNotNull(templateContent("#template3").firstChild).querySelector("svg"))
    }
}
