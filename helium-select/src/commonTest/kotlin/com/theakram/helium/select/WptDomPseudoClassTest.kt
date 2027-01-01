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
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The files of web-platform-tests dom/nodes/ named above the tests
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomPseudoClassTest {

    // Element-matches-active-pseudo-class.html

    private val activePage = parsePage(
        """
        <!DOCTYPE html>
        <div id="test">Test element</div>
        <button id="button">Button element</button>
        <a id="link" href="#">Link element</a>
        """.trimIndent()
    )

    @Test
    fun `regular div does not match active`() {
        assertFalse(activePage.byId("test").matches(":active"))
    }

    @Test
    fun `button does not match active`() {
        assertFalse(activePage.byId("button").matches(":active"))
    }

    @Test
    fun `link does not match active`() {
        assertFalse(activePage.byId("link").matches(":active"))
    }

    @Test
    fun `no elements match active`() {
        assertEquals(0, activePage.querySelectorAll(":active").size)
    }

    // Element-matches-complex-nth-last-of-type.html

    @Test
    fun `complex nth-last-of-type selector`() {
        val div = TreeNode.createElement("div")
        div.setInnerHtml("""<div class="b"><div class="c"></div></div>""")
        val c = assertNotNull(div.querySelector(".c"))
        assertFalse(c.matches(".a:nth-last-of-type(1) .b .c"))
    }

    // Element-matches-disabled-pseudo-class.html

    private val disabledPage = parsePage(
        """
        <!DOCTYPE html>
        <fieldset id="disabled-fieldset" disabled>
          <input id="input-in-disabled-fieldset">
          <select id="select-in-disabled-fieldset"></select>
          <button id="button-in-disabled-fieldset">Button</button>
          <textarea id="textarea-in-disabled-fieldset"></textarea>
        </fieldset>

        <fieldset id="enabled-fieldset">
          <input id="input-in-enabled-fieldset">
          <select id="select-in-enabled-fieldset"></select>
          <button id="button-in-enabled-fieldset">Button</button>
          <textarea id="textarea-in-enabled-fieldset"></textarea>
        </fieldset>

        <input id="disabled-input" disabled>
        <input id="enabled-input">

        <fieldset id="fieldset-with-legend">
          <legend>A Legend</legend>
        </fieldset>
        """.trimIndent()
    )

    private val disabledIds = listOf(
        "disabled-fieldset",
        "input-in-disabled-fieldset",
        "select-in-disabled-fieldset",
        "button-in-disabled-fieldset",
        "textarea-in-disabled-fieldset",
        "disabled-input"
    )

    @Test
    fun `input in disabled fieldset is disabled`() {
        assertTrue(disabledPage.byId("input-in-disabled-fieldset").matches(":disabled"))
    }

    @Test
    fun `select in disabled fieldset is disabled`() {
        assertTrue(disabledPage.byId("select-in-disabled-fieldset").matches(":disabled"))
    }

    @Test
    fun `button in disabled fieldset is disabled`() {
        assertTrue(disabledPage.byId("button-in-disabled-fieldset").matches(":disabled"))
    }

    @Test
    fun `textarea in disabled fieldset is disabled`() {
        assertTrue(disabledPage.byId("textarea-in-disabled-fieldset").matches(":disabled"))
    }

    @Test
    fun `disabled fieldset itself is disabled`() {
        assertTrue(disabledPage.byId("disabled-fieldset").matches(":disabled"))
    }

    @Test
    fun `input in enabled fieldset is enabled`() {
        val input = disabledPage.byId("input-in-enabled-fieldset")
        assertTrue(input.matches(":enabled"))
        assertFalse(input.matches(":disabled"))
    }

    @Test
    fun `all disabled elements are selected in tree order`() {
        assertEquals(disabledIds, disabledPage.querySelectorAll(":disabled").ids())
    }

    @Test
    fun `enabled does not select elements in disabled fieldset`() {
        val enabled = disabledPage.querySelectorAll(":enabled").ids()
        val expected = listOf(
            "enabled-fieldset",
            "input-in-enabled-fieldset",
            "select-in-enabled-fieldset",
            "button-in-enabled-fieldset",
            "textarea-in-enabled-fieldset",
            "enabled-input"
        )
        for (id in expected) assertTrue(id in enabled, id)
        for (id in disabledIds) assertFalse(id in enabled, id)
    }

    @Test
    fun `first enabled input`() {
        assertEquals("input-in-enabled-fieldset", disabledPage.querySelector("input:enabled")?.id)
    }

    @Test
    fun `disabled inputs`() {
        assertEquals(
            listOf("input-in-disabled-fieldset", "disabled-input"),
            disabledPage.querySelectorAll("input:disabled").ids()
        )
    }

    @Test
    fun `fieldset with legend is not disabled`() {
        val fieldset = disabledPage.byId("fieldset-with-legend")
        assertFalse(fieldset.matches(":disabled"))
        assertTrue(fieldset.matches(":enabled"))
    }

    // ParentNode-querySelector-basic-has.html

    @Test
    fun `basic has`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <p id="p-with-span">
              <span>123</span>
            </p>
            <p></p>
            """.trimIndent()
        )
        assertSame(page.byId("p-with-span"), page.querySelector("p:has(span)"))
    }

    // ParentNode-querySelector-is-nested-pseudo-class.html

    private val nestedIsPage = parsePage(
        """
        <!DOCTYPE html>
        <div id="container">
          <button id="button1">Button 1</button>
          <input id="input1" type="text">
          <input id="input2" type="submit" value="Submit">
          <button id="button2" type="submit">Button 2</button>
          <button id="button3" disabled>Button 3</button>
        </div>
        """.trimIndent()
    )

    @Test
    fun `simple nested is`() {
        assertEquals(
            listOf("button1", "input1", "input2", "button2", "button3"),
            nestedIsPage.querySelectorAll(":is(:is(input), button)").ids()
        )
    }

    @Test
    fun `complex nested is`() {
        val selector = ":is(:is(button, input)[type=submit], button:not([type])):not([disabled])"
        assertEquals(listOf("button1", "input2", "button2"), nestedIsPage.querySelectorAll(selector).ids())
    }

    // ParentNode-querySelector-is-not.html

    @Test
    fun `is combined with not`() {
        val page = parsePage("<!DOCTYPE html><meta charset=\"utf-8\"><title>querySelector with :is():not()</title>")
        assertNull(page.querySelector(":is([a],b):not(.c)"))
        assertNull(page.querySelector(":is(a,[b]):not(.c)"))
        assertNull(page.querySelector(":is(a,b):not(.c)"))
        assertNull(page.querySelector(":is(a,b):not([c])"))
        assertNull(page.querySelector(":is(a):not([b],.c)"))
        assertNull(page.querySelector(":is(a,[b])"))
        assertNull(page.querySelector(":is(a,[b]):first-child"))
        assertNull(page.querySelector(":is([b]):not(.c)"))
    }

    // ParentNode-querySelector-last-child-combinator.html

    @Test
    fun `last-child with child combinator and attribute selector`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="container">
              <div><span title="title text">text</span></div>
            </div>
            """.trimIndent()
        )
        val span = assertNotNull(page.byId("container").querySelector("div:last-child > span[title]"))
        assertEquals("text", span.textContent)
    }

    // ParentNode-querySelector-matches.html

    private val matchesPage = parsePage(
        """
        <!DOCTYPE html>
        <div id="main">
          <p class="foo">Foo</p>
          <p>Bar</p>
        </div>
        """.trimIndent()
    )

    @Test
    fun `matches with ancestor ID and descendant type selector`() {
        assertTrue(assertNotNull(matchesPage.querySelector("#main .foo")).matches("#main p"))
    }

    @Test
    fun `matches with an ID of no element`() {
        assertFalse(assertNotNull(matchesPage.querySelector("#main .foo")).matches("#nonexistent"))
    }

    @Test
    fun `matches with not`() {
        assertTrue(assertNotNull(matchesPage.querySelector("#main p:not(.foo)")).matches("#main p:not(.foo)"))
    }

    @Test
    fun `matches with simple type selector`() {
        assertTrue(assertNotNull(matchesPage.querySelector("#main .foo")).matches("p"))
    }

    // ParentNode-querySelector-nested-nth-child.html

    @Test
    fun `nested nth-child without tag names`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <main>
              <div> <!-- :nth-child(1) of main -->
                <div> <!-- :nth-child(1) of div -->
                  <p>
                    <a href="#" id="targetLink">link</a>
                  </p>
                </div>
              </div>
            </main>
            """.trimIndent()
        )
        assertSame(page.byId("targetLink"), page.querySelector("main > :nth-child(1) > :nth-child(1) a"))
    }

    // ParentNode-querySelector-nth-of-type-complex.html

    @Test
    fun `complex nth-of-type selector`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div class="team-wrap">
              <p>Sibling to ensure div.clearfix is :nth-of-type(1) among divs</p>
              <div class="clearfix"> <!-- :nth-of-type(1) -->
                <table>
                  <tbody>
                    <tr><td>Row 1 Data</td></tr>
                    <tr> <!-- :nth-of-type(2) -->
                      <td>
                        <span class="u-hyphenate" id="targetElement">Target Text</span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <div class="clearfix">
                <!-- Another clearfix sibling -->
              </div>
            </div>
            """.trimIndent()
        )
        val selector = ".team-wrap .clearfix:nth-of-type(1) tr:nth-of-type(2) .u-hyphenate"
        assertSame(page.byId("targetElement"), page.querySelector(selector))
    }

    // ParentNode-querySelector-svg-not-root.html

    @Test
    fun `svg that is not the root of an HTML document`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <svg xmlns="http://www.w3.org/2000/svg" width="150" height="100" viewBox="0 0 3 2" id="the-svg">
              <rect width="1" height="2" x="0" fill="#008d46" />
              <rect width="1" height="2" x="1" fill="#ffffff" />
              <rect width="1" height="2" x="2" fill="#d2232c" />
            </svg>
            """.trimIndent()
        )
        assertSame(page.byId("the-svg"), page.querySelector("svg:not(:root)"))
    }

    // ParentNode-querySelector-All-multiple-not.html

    @Test
    fun `not with a selector list`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="container">
              <div id="container-inner-1"></div>
              <div id="container-inner-2">
                <p>Foo</p>
                <button>Bar</button>
              </div>
            </div>
            """.trimIndent()
        )
        assertEquals(4, page.byId("container").querySelectorAll(":not(svg, svg *)").size)
    }

    // ParentNode-querySelectorAll-nested-not-has.html

    @Test
    fun `has nested in not`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <dl>
              <dt class="a">A:</dt>
              <dd class="a" id="dd-a">A</dd>
              <dt class="b">B:</dt>
              <dd class="b" id="dd-b">
                B
                <dl>
                  <dt class="c">C:</dt>
                  <dd class="c" id="dd-c">C</dd>
                  <dt class="d">D:</dt>
                  <dd class="d" id="dd-d">D</dd>
                </dl>
              </dd>
              <dt class="e">E:</dt>
              <dd class="e" id="dd-e">E</dd>
            </dl>
            """.trimIndent()
        )
        val expected = listOf("dd-a", "dd-c", "dd-d", "dd-e")
        assertEquals(expected, page.querySelectorAll("dd:not(:has(dd))").ids())
        assertEquals(expected, page.querySelectorAll("dd:not(dd:has(dd))").ids())
    }

    // ParentNode-querySelectorAll-not-descendant.html

    @Test
    fun `not with a descendant selector`() {
        val page = parsePage(
            """
            <!DOCTYPE html>
            <div id="container">
              <p id="p1">
                <table>
                  <tbody>
                    <tr>
                      <td>
                        <p id="p2"></p>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </p>
              <p id="p3"></p>
            </div>
            """.trimIndent()
        )
        // The </p> after the table creates the one without an ID
        assertEquals(listOf("p1", "", "p3"), page.byId("container").querySelectorAll("p:not(table p)").ids())
    }

    // querySelector-id-nth-child.html

    private val idNthChildPage = parsePage(
        """
        <!DOCTYPE html>
        <div>
          <div id="target"></div>
        </div>
        """.trimIndent()
    )

    @Test
    fun `querySelector with ID and nth-child`() {
        assertSame(idNthChildPage.byId("target"), idNthChildPage.querySelector("#target:nth-child(1)"))
        assertNull(idNthChildPage.querySelector("#target:nth-child(4)"))
    }

    @Test
    fun `querySelectorAll with ID and nth-child`() {
        assertEquals(1, idNthChildPage.querySelectorAll("#target:nth-child(1)").size)
        assertEquals(0, idNthChildPage.querySelectorAll("#target:nth-child(4)").size)
    }
}
