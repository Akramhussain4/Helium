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
import kotlin.test.assertNull
import kotlin.test.assertSame

/** The :dir() tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef: css/selectors/dir-*.html. */
class WptCssDirTest {

    @Test
    fun `bdi elements`() = runCases(5) {
        fun hebrew() = TreeNode.createText("\u05EA")

        for ((name, dir) in listOf("without dir" to null, "with invalid dir" to "foo", "with dir=auto" to "auto")) {
            case(name) {
                val bdi = TreeNode.createElement("bdi")
                if (dir != null) bdi.setAttribute("dir", dir)
                assertDirection("ltr", bdi)
                bdi.appendChild(hebrew())
                assertDirection("rtl", bdi)
                if (dir == "auto") {
                    bdi.setAttribute("dir", "AUTO")
                    assertDirection("rtl", bdi)
                }
            }
        }
        for (dir in listOf("ltr", "rtl")) {
            case("with dir=$dir") {
                val bdi = TreeNode.createElement("bdi")
                bdi.setAttribute("dir", dir)
                assertDirection(dir, bdi)
                bdi.setAttribute("dir", dir.uppercase())
                assertDirection(dir, bdi)
                bdi.appendChild(hebrew())
                assertDirection(dir, bdi)
            }
        }
    }

    // The value is set with its attribute here.
    @Test
    fun `input elements`() = runCases(20) {
        fun changeDir(type: String, auto: String): TreeNode {
            val input = TreeNode.createElement("input")
            input.setAttribute("type", type)
            assertDirection("ltr", input)
            val directions = listOf(
                "foo" to "ltr", "rtl" to "rtl", "RTL" to "rtl", "ltr" to "ltr", "LTR" to "ltr", "auto" to "ltr"
            )
            for ((dir, expected) in directions) {
                input.setAttribute("dir", dir)
                assertDirection(expected, input)
            }
            input.setAttribute("value", "\u05EA")
            assertDirection(auto, input)
            input.setAttribute("dir", "AUTO")
            assertDirection(auto, input)
            input.removeAttribute("dir")
            assertDirection("ltr", input)
            return input
        }

        case("telephone state") { changeDir("tel", "rtl") }
        case("telephone state in a RTL block") {
            val input = TreeNode.createElement("input")
            input.setAttribute("type", "tel")
            val container = TreeNode.createElement("div")
            container.setAttribute("dir", "rtl")
            container.appendChild(input)
            assertDirection("ltr", input)
            input.setAttribute("type", "text")
            assertDirection("rtl", input)
            input.setAttribute("type", "tel")
            assertDirection("ltr", input)
        }
        for (type in listOf("password", "text", "search", "url", "email", "submit", "reset", "button", "hidden")) {
            case("$type state") { changeDir(type, "rtl") }
        }
        case("changes to type") {
            val input = TreeNode.createElement("input")
            input.setAttribute("type", "text")
            input.setAttribute("value", "\u05EA")
            input.setAttribute("dir", "auto")
            TreeNode.createElement("div").appendChild(input)
            assertDirection("rtl", input)
            input.setAttribute("type", "radio")
            assertDirection("ltr", input)
            input.setAttribute("type", "text")
            assertDirection("rtl", input)
        }
        for (type in listOf("date", "time", "number", "range", "color", "checkbox", "radio", "image")) {
            case("$type state") {
                val input = changeDir(type, "ltr")
                val parent = TreeNode.createElement("div")
                parent.setAttribute("dir", "rtl")
                input.setAttribute("dir", "auto")
                parent.appendChild(input)
                assertDirection("ltr", input)
            }
        }
    }

    @Test
    fun `dir auto`() = runCases(22) {
        val page = wptPage("css/selectors/dir-selector-auto.html")

        fun directions(step: String, vararg expected: Pair<String, String>) {
            for ((id, direction) in expected) case("$step $id") {
                assertDirection(direction, page.byId(id))
            }
        }

        directions(
            "Initial",
            "div1" to "ltr", "div1_1" to "ltr",
            "div2" to "rtl", "div2_1" to "rtl",
            "div3" to "ltr", "div3_1" to "rtl", "div3_2" to "ltr",
            "div4" to "ltr", "div4_1" to "ltr", "div4_1_1" to "ltr"
        )
        page.byId("div1_1").setInnerHtml("\u05EA")
        directions("Updated", "div1" to "rtl", "div1_1" to "rtl")
        page.byId("div1_1").setAttribute("dir", "ltr")
        directions("Updated", "div1" to "ltr", "div1_1" to "ltr")
        page.byId("div1_1").setInnerHtml("a")
        directions("Reupdated", "div1" to "ltr", "div1_1" to "ltr")
        page.byId("div2").removeChild(page.byId("div2_1"))
        directions("Updated", "div2" to "ltr")
        val moved = page.byId("div3_1")
        moved.setAttribute("dir", "")
        directions("Updated", "div3" to "rtl")
        page.byId("div3").removeChild(moved)
        page.byId("div3").appendChild(moved)
        directions("Updated", "div3" to "ltr")
        page.byId("div4_1_1").setInnerHtml("\u05EA")
        directions("Updated", "div4" to "rtl", "div4_1" to "rtl", "div4_1_1" to "rtl")
    }

    @Test
    fun `querySelector with dir`() = runCases(4) {
        val page = wptPage("css/selectors/dir-selector-querySelector.html")

        fun first(vararg expected: Pair<String, String?>) {
            for ((selector, id) in expected) {
                assertSame(id?.let { page.byId(it) }, page.querySelector(selector), selector)
            }
        }

        case(":dir() allows any ident value but strings other than ltr/rtl don't match") {
            for (selector in listOf(":dir(lol)", ":dir(lol )", ":dir( auto)", ":dir(\nauto\t)")) {
                assertNull(page.querySelector(selector), selector)
            }
        }
        case(":dir() requires exactly an ident argument") {
            assertInvalid(":dir()", page)
            assertInvalid(":dir(ltr, rtl)", page)
            assertInvalid(":dir('ltr')", page)
        }
        case(":dir() works in compound selectors") {
            first(
                ":dir(rtl)" to "div2_3",
                "*:dir(rtl)" to "div2_3",
                "div:dir(ltr)" to "outer",
                "div:dir(ltr):dir(ltr)" to "outer",
                ":dir(rtl)#div3_3" to "div3_3",
                ":nth-child(2):dir(rtl)" to null,
                ":nth-child(3):dir(rtl)" to "div2_3",
                ":nth-child(4):dir(ltr)" to "div4",
                ":nth-last-child(3):dir(rtl)" to "div3"
            )
        }
        case(":dir() works in complex selectors") {
            first(
                "#div2 :dir(ltr)" to "div2_1",
                ":dir(rtl) div" to "div3_1",
                "div + :dir(ltr)" to "div2",
                ":dir(ltr) + :dir(rtl)" to "div2_3",
                ":dir(rtl) :dir(rtl)" to "div3_1",
                ":dir(rtl) + :dir(ltr)" to "div3_2",
                ":dir(rtl) ~ :dir(rtl)" to "div3_3",
                ":dir(rtl) :dir(ltr)" to "div3_2",
                "* :dir(rtl) *" to "div3_1",
                "div :dir(rtl) div" to "div3_1",
                ":dir(ltr) :dir(rtl) + :dir(ltr)" to "div3_2",
                ":dir(ltr) + :dir(rtl) + * + *" to "div5",
                ":dir(rtl) > * > :dir(rtl)" to "div3_1_1"
            )
        }
    }

    @Test
    fun `matching elements of reftests`() = runCases(17) {
        fun reftest(name: String, test: (TreeNode) -> Unit) = case(name) { test(wptPage("css/selectors/$name.html")) }

        fun directions(page: TreeNode, vararg expected: String) {
            val divs = page.elementsNamed("div")
            assertEquals(expected.size, divs.size)
            divs.forEachIndexed { i, div -> assertDirection(expected[i], div) }
            // Their text says which direction they have.
            for (span in page.elementsNamed("span")) assertDirection(span.textContent!!.takeLast(3), span)
            assertNull(page.querySelector(":dir(foopy)"))
        }

        reftest("dir-pseudo-in-has") { page ->
            val ltr = page.querySelectorAll(".ltr")
            assertEquals(3, ltr.size)
            assertEquals(ltr, page.querySelectorAll(".ltr:has(*:dir(ltr))"))
            assertNull(page.querySelector(".ltr:has(*:dir(rtl))"))
            val rtl = page.querySelectorAll(".rtl")
            assertEquals(2, rtl.size)
            assertEquals(rtl, page.querySelectorAll(".rtl:has(*:dir(rtl))"))
            assertNull(page.querySelector(".rtl:has(*:dir(ltr))"))
        }
        reftest("dir-pseudo-update-document-element") { page ->
            page.documentElement.setAttribute("dir", "rtl")
            assertDirection("rtl", page.elementsNamed("div").single())
        }
        reftest("dir-selector-ltr-001") { page ->
            assertEquals(page.elementsNamed("div"), page.querySelectorAll("div:dir(ltr)"))
        }
        reftest("dir-selector-ltr-002") { page -> assertNull(page.querySelector("div:dir(ltrr)")) }
        reftest("dir-selector-ltr-003") { page -> assertInvalid("div:dir(ltr, rtl)", page) }
        reftest("dir-selector-rtl-001") { page ->
            assertEquals(page.elementsNamed("div"), page.querySelectorAll("div:dir(rtl)"))
        }
        reftest("dir-selector-white-space-001") { page ->
            page.assertMatches("#a:dir( ltr)", "a")
            page.assertMatches("#b:dir(ltr )", "b")
            page.assertMatches("#c:dir( ltr )", "c")
        }
        reftest("dir-selector-auto-direction-change-001") { page ->
            page.byId("inner").firstChild!!.data = "LTR"
            page.assertMatches(":dir(ltr) + #target", "target")
        }
        reftest("dir-selector-change-001") { page ->
            page.byId("outer").setAttribute("dir", "rtl")
            assertEquals(page.elementsNamed("span"), page.querySelectorAll("#x:dir(rtl) + span"))
        }
        reftest("dir-selector-change-002") { page ->
            page.byId("inner").setAttribute("dir", "rtl")
            page.assertSelects("div:dir(rtl)", "inner")
        }
        reftest("dir-selector-change-003") { page ->
            page.byId("outer").setAttribute("dir", "auto")
            assertEquals(page.elementsNamed("span"), page.querySelectorAll("#x:dir(ltr) + span"))
        }
        reftest("dir-selector-change-004") { page ->
            page.byId("inner").setInnerHtml("מקור השם עברית")
            page.assertSelects("#x:dir(rtl) + span", "inner")
        }

        val nested = arrayOf(
            "ltr", "ltr", "rtl",
            "ltr", "ltr", "ltr", "rtl", "ltr",
            "rtl", "rtl", "ltr", "rtl", "rtl",
            "ltr"
        )
        reftest("dir-style-01a") { page -> directions(page, *nested) }
        reftest("dir-style-01b") { page ->
            for (div in page.elementsNamed("div")) {
                when (div.getAttribute("dir")) {
                    "ltr" -> div.setAttribute("dir", "rtl")
                    "rtl" -> div.setAttribute("dir", "ltr")
                }
            }
            directions(page, *nested)
        }
        val insideRtl = arrayOf("rtl", "ltr", "rtl", "ltr", "ltr", "ltr", "rtl", "rtl", "rtl", "ltr", "rtl", "rtl")
        reftest("dir-style-02a") { page -> directions(page, *insideRtl) }
        reftest("dir-style-02b") { page ->
            page.documentElement.setAttribute("dir", "rtl")
            directions(page, *insideRtl)
        }
        reftest("dir-style-04") { page ->
            for ((id, direction) in listOf("d1" to "ltr", "d2" to "rtl")) {
                val outer = TreeNode.createElement("span")
                val inner = TreeNode.createElement("span")
                outer.appendChild(inner)
                page.byId(id).appendChild(outer)
                assertDirection(direction, page.byId(id))
                assertDirection(direction, outer)
                assertDirection(direction, inner)
            }
        }
    }

    @Test
    fun `sibling of an element that is not ltr`() = runCases(2) {
        fun lastDiv(page: TreeNode) =
            assertEquals(listOf(page.elementsNamed("div")[1]), page.querySelectorAll(":not(:dir(ltr)) + div"))

        case("dir-style-03a") { lastDiv(wptPage("css/selectors/dir-style-03a.html")) }
        case("dir-style-03b") {
            val page = wptPage("css/selectors/dir-style-03b.html")
            page.byId("div").setAttribute("dir", "rtl")
            lastDiv(page)
        }
    }

    private fun assertDirection(expected: String, element: TreeNode) {
        assertEquals(expected == "ltr", element.matches(":dir(ltr)"), "$element matches :dir(ltr)")
        assertEquals(expected == "rtl", element.matches(":dir(rtl)"), "$element matches :dir(rtl)")
    }
}
