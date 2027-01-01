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

/**
 * html/semantics/selectors/case-sensitivity/values.window.js of web-platform-tests at
 * dba3b9d1682d330b2843515602966e70614b38ef.
 *
 * It runs the same subtests on elements of an XML document too, which Helium doesn't have.
 */
class WptHtmlCaseSensitivityTest {

    private val attributes = """
        accept accept-charset align alink axis bgcolor charset checked clear codetype color compact declare
        defer dir direction disabled enctype face frame hreflang http-equiv lang language link media method
        multiple nohref noresize noshade nowrap readonly rel rev rules scope scrolling selected shape target
        text type valign valuetype vlink
    """.split(Regex("\\s+")).filter { it.isNotEmpty() }

    @Test
    fun `attribute values that ignore case`() = runCases(138) {
        for (attribute in attributes) {
            for ((element, expected) in listOf(
                TreeNode.createElement("a") to true,
                TreeNode.createElement("unknown") to true,
                TreeNode.createElement("unknown", namespace = null) to false
            )) {
                case("$attribute on $element") {
                    element.setAttribute(attribute, "HEY\u00CF")
                    assertEquals(expected, element.matches("[$attribute^=hey]"))
                    assertFalse(element.matches("[$attribute^=heyi]"))
                }
            }
        }
    }
}
