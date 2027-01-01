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
import kotlin.test.assertNull

/**
 * web-platform-tests dom/nodes/Element-closest.html and Element-closest-null-selectors.html
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */
internal class WptDomClosestTest {

    private val document = parsePage(
        """
        <!DOCTYPE HTML>
        <meta charset=utf8>
        <title>Test for Element.closest</title>
        <body id="body">
          <div id="test8" class="div3" style="display:none">
            <div id="test7" class="div2">
              <div id="test6" class="div1">
                <form id="test10" class="form2"></form>
                <form id="test5" class="form1" name="form-a">
                  <input id="test1" class="input1" required>
                  <fieldset class="fieldset2" id="test2">
                    <select id="test3" class="select1" required>
                      <option default id="test4" value="">Test4</option>
                      <option selected id="test11">Test11</option>
                      <option id="test12">Test12</option>
                      <option id="test13">Test13</option>
                    </select>
                    <input id="test9" type="text" required>
                  </fieldset>
                </form>
              </div>
            </div>
          </div>
          <div id=log></div>
        """.trimIndent()
    )

    // The selector, the ID of the element it starts from and the ID of the match, which is empty if there is none
    private val tests = listOf(
        Triple("select", "test12", "test3"),
        Triple("fieldset", "test13", "test2"),
        Triple("div", "test13", "test6"),
        Triple("body", "test3", "body"),
        Triple("[default]", "test4", "test4"),
        Triple("[selected]", "test4", ""),
        Triple("[selected]", "test11", "test11"),
        Triple("[name=\"form-a\"]", "test12", "test5"),
        Triple("form[name=\"form-a\"]", "test13", "test5"),
        Triple("input[required]", "test9", "test9"),
        Triple("select[required]", "test9", ""),
        Triple("div:not(.div1)", "test13", "test7"),
        Triple("div.div3", "test6", "test8"),
        Triple("div#test7", "test1", "test7"),
        Triple(".div3 > .div2", "test12", "test7"),
        Triple(".div3 > .div1", "test12", ""),
        Triple("form > input[required]", "test9", ""),
        Triple("fieldset > select[required]", "test12", "test3"),
        Triple("input + fieldset", "test6", ""),
        Triple("form + form", "test3", "test5"),
        Triple("form + form", "test5", "test5"),
        Triple(":empty", "test10", "test10"),
        Triple(":last-child", "test11", "test2"),
        Triple(":first-child", "test12", "test3"),
        Triple(":invalid", "test11", "test2"),
        Triple(":scope", "test4", "test4"),
        Triple("select > :scope", "test4", "test4"),
        Triple("div > :scope", "test4", ""),
        Triple(":has(> :scope)", "test4", "test3")
    )

    @Test
    fun `closest`() = runCases(expectedCount = 29) {
        for ((selector, elementId, targetId) in tests) {
            case("Element.closest with context node '$elementId' and selector '$selector'") {
                assertEquals(targetId, document.byId(elementId).closest(selector)?.id.orEmpty())
            }
        }
    }

    private val nullSelectorsPage = parsePage("<!DOCTYPE html><p id=\"testP\">Some text</p>")

    @Test
    fun `closest with a null ID selector`() {
        assertNull(nullSelectorsPage.byId("testP").closest("#null"))
    }

    @Test
    fun `closest with a null class selector`() {
        assertNull(nullSelectorsPage.byId("testP").closest(".null"))
    }
}
