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

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The :nth-child() family in web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef:
 * css/selectors/nth-*.html, of-type-selectors.xhtml, child-indexed-*.html and the files for :first-child and the like.
 */
class WptCssNthTest {

    // The numbers are positions in tree order among the elements inside the body, where 1 is the first. For the unknown
    // ones the page looks the same whether they match or not.
    @Test
    fun `matching elements of reftests`() = runCases(37) {
        fun reftest(name: String, selector: String, matched: String, unknown: String = "") = case("$name $selector") {
            val body = wptPage("css/selectors/$name.html").body
            val elements = body.innerElements()
            val positions = elements.indices.filter { elements[it].matches(selector) }.map { it + 1 }
            assertEquals(matched.toPositions(), positions - unknown.toPositions().toSet())
        }

        reftest(
            "nth-child-of-attribute",
            "div:nth-child(3n-1 of [align])",
            matched = "6 10 13",
            unknown = "3 4 5 7 8 9 11 12"
        )
        reftest(
            "nth-child-of-classname",
            "p:nth-child(even of .webkit, .fast)",
            matched = "5 10"
        )
        reftest(
            "nth-child-of-classname-002",
            "div:nth-child(-n+3 of .test)",
            matched = "5 7 11",
            unknown = "3 4 6 8 9 10 12 13"
        )
        reftest(
            "nth-child-of-complex-selector",
            "p:nth-child(4n of html:root>body>p+p:not(empty), :not(*), p:not(p), span, .notthere)",
            matched = "5 9"
        )
        reftest(
            "nth-child-of-complex-selector-many-children",
            "p:nth-child(4n of html:root>body>p+p:not(empty), :not(*), p:not(p), span, .notthere)",
            matched = "5 9 13 17 21 25 29 33 37 41"
        )
        reftest(
            "nth-child-of-complex-selector-many-children-2",
            "p:nth-child(16 of .c)",
            matched = "",
            unknown = "2 3 4 5 8 9 12 13 15 16 18 20 21 22 23 25 26 27 30 31 34 35"
        )
        reftest(
            "nth-child-of-compound-selector",
            "p:nth-child(3n+1 of p.foobar:not([class=foobar]))",
            matched = "8",
            unknown = "1"
        )
        reftest(
            "nth-child-of-has",
            "div:nth-child(even of :has(span))",
            matched = "8 14",
            unknown = "3 4 5 7 10 11 13 16 17"
        )
        reftest(
            "nth-child-of-nesting",
            ":nth-child(2n + 1 of :nth-child(n of .target))",
            matched = "2 6 10"
        )
        reftest(
            "nth-child-of-no-space-after-of",
            ":nth-child(3 of/* my comment */target)",
            matched = "7",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-child-of-no-space-after-of",
            ":nth-child(3 of.target)",
            matched = "13",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-child-of-no-space-after-of",
            ":nth-child(3 of[target])",
            matched = "19",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-last-child-of-no-space-after-of",
            ":nth-last-child(1 of/* my comment */target)",
            matched = "7",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-last-child-of-no-space-after-of",
            ":nth-last-child(1 of.target)",
            matched = "13",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-last-child-of-no-space-after-of",
            ":nth-last-child(1 of[target])",
            matched = "19",
            unknown = "2 4 6 8 10 12 14 16 18"
        )
        reftest(
            "nth-child-of-not",
            "div:nth-child(even of :not(.reference))",
            matched = "7 11",
            unknown = "3 4 5 6 8 9 10 12 13"
        )
        reftest(
            "nth-child-of-nth-child",
            "div:nth-child(even of :nth-child(even))",
            matched = "7 11",
            unknown = "3 4 5 6 8 9 10 12 13"
        )
        reftest(
            "nth-child-of-tagname",
            ":nth-child(odd of webkit, fast)",
            matched = "8",
            unknown = "1"
        )
        reftest(
            "nth-child-of-universal-selector",
            "div:nth-child(even of *|*)",
            matched = "5 7 9 11 13",
            unknown = "3 4 6 8 10 12"
        )
        reftest(
            "nth-child-and-nth-last-child",
            ":nth-child(1 of target1):nth-last-child(1 of target1)",
            matched = "11",
            unknown = "2 3 5 7 8 9 10 12 13 14 16 18 19 20 21 23 24 25 27 29 30 31 32 34"
        )
        reftest(
            "nth-child-and-nth-last-child",
            ":nth-child(1 of .target):nth-last-child(1 of .target)",
            matched = "22",
            unknown = "2 3 5 7 8 9 10 12 13 14 16 18 19 20 21 23 24 25 27 29 30 31 32 34"
        )
        reftest(
            "nth-child-and-nth-last-child",
            ":nth-child(1 of [data-target]):nth-last-child(1 of [data-target])",
            matched = "33",
            unknown = "2 3 5 7 8 9 10 12 13 14 16 18 19 20 21 23 24 25 27 29 30 31 32 34"
        )
        reftest(
            "nth-last-child-of-classname",
            "p:nth-last-child(even of .webkit, .fast)",
            matched = "4 9"
        )
        reftest(
            "nth-last-child-of-complex-selector",
            "p:nth-last-child(4n of html:root>body>p+p:not(empty), :not(*), p:not(p), span, .notthere)",
            matched = "2 6"
        )
        reftest(
            "nth-last-child-of-compound-selector",
            "p:nth-last-child(3n+1 of p.foobar:not([class=foobar]))",
            matched = "7",
            unknown = "13"
        )
        reftest(
            "nth-last-child-of-nesting",
            ":nth-last-child(2n - 2 of :nth-last-child(n of .target))",
            matched = "2 6 10"
        )
        reftest(
            "nth-last-child-of-style-sharing-1",
            ":nth-last-child(3n+1 of .target)",
            matched = "2 5 8"
        )
        reftest(
            "nth-last-child-of-style-sharing-2",
            ":nth-last-child(3n+1 of .target)",
            matched = "4 7 10"
        )
        reftest(
            "nth-last-child-of-tagname",
            ":nth-last-child(odd of webkit, fast)",
            matched = "5 9"
        )
        reftest(
            "nth-child-specificity-1",
            ":nth-child(3n of foo, bar, target)",
            matched = "7",
            unknown = "2 4 6 8 10"
        )
        reftest(
            "nth-child-specificity-2",
            ":nth-child(even of .foo, #bar, target)",
            matched = "3 5 7 9",
            unknown = "1"
        )
        reftest(
            "nth-child-specificity-3",
            ":nth-child(even of target.foo, .foo#bar, target.foo#bar, target#bar)",
            matched = "5 7 9",
            unknown = "1"
        )
        reftest(
            "nth-child-specificity-4",
            ":nth-child(even of target.foo, .foo#bar, target.foo#bar, target#bar)",
            matched = "5 7 9",
            unknown = "1"
        )
        reftest(
            "nth-last-child-specificity-1",
            ":nth-last-child(3n of foo, bar, target)",
            matched = "7",
            unknown = "2 4 6 8 10"
        )
        reftest(
            "nth-last-child-specificity-2",
            ":nth-last-child(even of .foo, #bar, target)",
            matched = "2 4 6 8",
            unknown = "1"
        )
        reftest(
            "nth-last-child-specificity-3",
            ":nth-last-child(even of target.foo, .foo#bar, target.foo#bar, target#bar)",
            matched = "4 6 8",
            unknown = "1"
        )
        reftest(
            "nth-last-child-specificity-4",
            ":nth-last-child(even of target.foo, .foo#bar, target.foo#bar, target#bar)",
            matched = "4 6 8",
            unknown = "1"
        )
    }

    @Test
    fun `nth child before a pseudo element`() = runCases(2) {
        case("nth-child-of-pseudo") {
            val page = wptPage("css/selectors/nth-child-of-pseudo.html")
            assertValid("div:nth-child(odd of .b)::before")
            val divs = page.elementsNamed("div")
            assertEquals(listOf(divs[1], divs[5]), page.querySelectorAll("div:nth-child(odd of .b)"))
        }
        case("nth-of-selector-before") {
            val page = wptPage("css/selectors/nth-of-selector-before.html")
            assertValid(".pass:nth-child(2 of .item)::before")
            assertEquals(listOf(page.elementsNamed("span")[1]), page.querySelectorAll(".pass:nth-child(2 of .item)"))
        }
    }

    @Test
    fun `invalid arguments`() = runCases(23) {
        val page = wptPage("css/selectors/nth-of-invalid.html")
        for (selector in listOf(
            "div:nth-child(1 of)",
            "div:nth-last-child(n of)",
            "div:nth-child(even of)",
            "div:nth-child(even .test)",
            "div:nth-last-child(of)",
            "div:nth-child(of )",
            "div:nth-last-child(of .)",
            "div:nth-child(of .test)",
            "div:nth-last-child(n + of )",
            "div:nth-child(n - of )",
            "div:nth-last-child(n + 1of)",
            "div:nth-child(+ of .test)",
            "div:nth-last-child(1 + of .test)",
            "div:nth-child(1 - of .test)",
            "div:nth-last-child(1 n)",
            "div:nth-child(\"1\" of div)",
            "div:nth-last-child(1 \"of\" div)",
            "div:nth-child(1 of \"\" div)",
            "div:nth-last-child(n-1of div)",
            "div:nth-of-type(n of div)",
            "div:nth-last-of-type(n of div)"
        )) {
            case(selector) { assertInvalid(selector, page) }
        }
        case("valid just not matching") { assertNull(page.querySelector("div:nth-last-child(even of even)")) }
        case("nth-last-child-invalid") { assertInvalid("#target:nth-last-child()") }
    }

    // The pages check the serialization, where the numbers are the largest 32-bit integer.
    @Test
    fun `large numbers are valid`() = runCases(3) {
        for (selector in listOf(
            ":nth-child(99999999999999999999)",
            ":nth-child(99999999999999999999n)",
            ":nth-child(2n+99999999999999999999)"
        )) {
            case(selector) { assertValid(selector) }
        }
    }

    @Test
    fun `large negative numbers`() = runCases(7) {
        val list = wptPage("css/selectors/nth-child-large-negative-b-no-overflow.html").byId("list")
        for ((selector, id) in listOf(
            ":nth-child(3n-2147483647)" to "second",
            ":nth-child(3n-2147483648)" to "first",
            ":nth-last-child(3n-2147483647)" to "second",
            ":nth-of-type(3n-2147483647)" to "second"
        )) {
            case(selector) { list.assertSelects(selector, id) }
        }
        case("querySelectorAll() with a large negative b term") {
            list.assertSelects("li:nth-child(3n-2147483647)", "second")
            list.assertSelects("li:nth-child(3n-2147483648)", "first")
            list.assertSelects("li:nth-last-child(3n-2147483647)", "second")
            list.assertSelects("li:nth-of-type(3n-2147483647)", "second")
            list.assertSelects("li:nth-child(3n-2147483647 of li)", "second")
        }
        case(":nth-child(-2147483648n+2)") { list.assertSelects("li:nth-child(-2147483648n+2)", "second") }
        case("whitespace and of S forms match the second child") {
            assertTrue(list.querySelector("#second")!!.matches(":nth-child(3n - 2147483647)"))
            assertTrue(list.querySelector("#second")!!.matches(":nth-child(3n-2147483647 of li)"))
        }
    }

    @Test
    fun `of type and namespaces`() = runCases(6) {
        for (namespace in listOf("http://www.w3.org/1999/xhtml", "http://dummy1/", "http://dummy2/")) {
            case("nth-of-type-namespace $namespace") {
                val container = wptPage("css/selectors/nth-of-type-namespace.html").byId("container")
                for (added in listOf("http://www.w3.org/1999/xhtml", "http://dummy1/", "http://dummy2/")) {
                    repeat(99) { container.appendChild(TreeNode.createElement("span", added)) }
                    val span = TreeNode.createElement("span", added)
                    span.setAttribute("test-span", "")
                    container.appendChild(span)
                }
                val span = container.querySelectorAll("[test-span]").single { it.namespace == namespace }
                assertTrue(span.matches("[test-span]:nth-of-type(100)"))
            }
        }

        fun last(id: String, others: TreeNode, element: TreeNode) = case("nth-last-of-type-namespace $id") {
            val container = wptPage("css/selectors/nth-last-of-type-namespace.html").byId(id)
            repeat(40) { container.appendChild(others.deepCopy()) }
            container.appendChild(element)
            assertTrue(element.matches("#$id > :nth-of-type(1)"))
            assertTrue(element.matches("#$id > :nth-last-of-type(1)"))
            assertTrue(element.matches(":nth-of-type(1)"))
            assertTrue(element.matches(":nth-last-of-type(1)"))
        }

        last("html-vs-foreign", TreeNode.createElement("DIV", "urn:example:foreign"), TreeNode.createElement("div"))
        last(
            "foreign-vs-foreign",
            TreeNode.createElement("item", "urn:example:a"),
            TreeNode.createElement("item", "urn:example:b")
        )
        case("of-type-selectors") {
            val page = wptXmlPage("css/selectors/of-type-selectors.xhtml")
            for (selector in listOf(
                ".first-of-type > *|*:first-of-type",
                ".nth-of-type > *|*:nth-of-type(1)"
            )) {
                val lines = page.querySelectorAll(selector.substringBefore(':'))
                assertEquals(5, lines.size)
                assertEquals(lines.filter { "green" in it.textContent!! }, page.querySelectorAll(selector))
            }
        }
    }

    @Test
    fun `elements without a parent element`() = runCases(57) {
        val selectors = listOf(
            ":first-child" to true,
            ":last-child" to true,
            ":only-child" to true,
            ":first-of-type" to true,
            ":last-of-type" to true,
            ":only-of-type" to true,
            ":nth-child(1)" to true,
            ":nth-child(n)" to true,
            ":nth-last-child(1)" to true,
            ":nth-last-child(n)" to true,
            ":nth-of-type(1)" to true,
            ":nth-of-type(n)" to true,
            ":nth-last-of-type(1)" to true,
            ":nth-last-of-type(n)" to true,
            ":nth-child(0)" to false,
            ":nth-child(2)" to false,
            ":nth-last-child(2)" to false,
            ":nth-of-type(2)" to false,
            ":nth-last-of-type(2)" to false
        )

        fun check(element: TreeNode, root: TreeNode?) {
            for ((selector, expected) in selectors) case("$selector on $element in $root") {
                assertEquals(expected, element.matches(selector))
                if (root != null) {
                    assertEquals(expected, element === root.querySelector(selector))
                    assertEquals(expected, element === root.querySelectorAll(selector).firstOrNull())
                }
            }
        }

        val page = wptPage("css/selectors/child-indexed-pseudo-class.html")
        check(page.documentElement, page)
        check(TreeNode.createElement("div"), null)
        val fragment = TreeNode.createDocumentFragment()
        val div = TreeNode.createElement("div")
        fragment.appendChild(div)
        check(div, fragment)
    }

    @Test
    fun `root element`() = runCases(3) {
        case("child-indexed-no-parent") {
            val page = wptPage("css/selectors/child-indexed-no-parent.html")
            page.assertMatches(":root:first-child #a", "a")
            page.assertMatches(":root:nth-child(n) #b", "b")
            page.assertMatches(":root:first-of-type #c", "c")
            page.assertMatches(":root:nth-of-type(1) #d", "d")
            page.assertMatches(":root:last-of-type #e", "e")
            page.assertMatches(":root:last-child #f", "f")
            page.assertMatches(":root:nth-last-child(1) #g", "g")
            page.assertMatches(":root:nth-last-of-type(n) #h", "h")
            page.assertNotMatches(":root:nth-last-child(2) #i", "i")
        }
        case("selector-structural-pseudo-root") {
            val page = wptPage("css/selectors/selector-structural-pseudo-root.html")
            val selector = "html:nth-child(1):nth-last-child(1):nth-of-type(1):nth-last-of-type(1)" +
                ":first-child:last-child:only-child:first-of-type:last-of-type:only-of-type"
            assertEquals(listOf(page.documentElement), page.querySelectorAll(selector))
        }
        case("root-siblings") {
            assertNull(wptPage("css/selectors/root-siblings.html").querySelector("* ~ :root div"))
        }
    }

    @Test
    fun `first and last child`() = runCases(15) {
        fun targets(name: String, matched: String, unmatched: String) {
            val page = wptPage("css/selectors/$name.html")
            for (id in matched.split(' ')) case("$name $id") { page.assertMatches(":$name", id) }
            for (id in unmatched.split(' ')) case("$name $id") { page.assertNotMatches(":$name", id) }
        }

        targets("first-child", "target1 target2 target3 target4", "target5")
        targets("last-child", "target1 target2 target3 target4", "target5")
        targets("only-child", "target1 target2 target3", "target4")
        case("only-child dynamic addition and removal") {
            val page = wptPage("css/selectors/only-child.html")
            page.assertMatches(":only-child", "target5")
            val parent = page.byId("target5").parent!!
            val another = TreeNode.createElement("div")
            parent.appendChild(another)
            assertEquals(emptyList(), parent.querySelectorAll(":only-child"))
            parent.removeChild(another)
            page.assertMatches(":only-child", "target5")
        }
    }

    @Test
    fun `first and last and only of type`() = runCases(23) {
        for (name in listOf("first-of-type", "last-of-type")) {
            val page = wptPage("css/selectors/$name.html")
            for (i in 1..6) case("$name target$i") { page.assertMatches("div:$name", "target$i") }
            for (i in 7..8) case("$name target$i") { page.assertNotMatches("div:$name", "target$i") }
            case("$name dynamic insertion and removal") {
                val existing = page.byId(if (name == "first-of-type") "insertBefore1" else "insertAfter1")
                val parent = existing.parent!!
                assertTrue(existing.matches("div:$name"))
                val target = TreeNode.createElement("div")
                parent.insertBefore(target, if (name == "first-of-type") existing else existing.nextSibling)
                assertEquals(listOf(target), parent.querySelectorAll("div:$name"))
                parent.removeChild(target)
                assertTrue(existing.matches("div:$name"))
            }
        }

        val page = wptPage("css/selectors/only-of-type.html")
        for (i in 1..4) case("only-of-type target$i") { page.assertMatches(":only-of-type", "target$i") }
        case("only-of-type dynamic addition and removal") {
            val target = page.byId("target5")
            val parent = target.parent!!
            val span = TreeNode.createElement("span")
            val div = TreeNode.createElement("div")
            assertEquals(listOf(target), parent.querySelectorAll(":only-of-type"))
            parent.appendChild(span)
            assertEquals(listOf(target, span), parent.querySelectorAll(":only-of-type"))
            parent.appendChild(div)
            assertEquals(listOf(span), parent.querySelectorAll(":only-of-type"))
            parent.removeChild(div)
            assertTrue(target.matches(":only-of-type"))
        }
    }

    // The pages run their scripts while the parser still has the elements open.
    @Test
    fun `last child of an open element`() = runCases(6) {
        val page = wptPage("css/selectors/child-indexed-during-parse.html")
        for ((name, pseudo, type) in listOf(
            Triple("last-child", ":last-child", ""),
            Triple("only-child", ":only-child", ""),
            Triple("last-of-type", ":last-of-type", "div"),
            Triple("only-of-type", ":only-of-type", "div"),
            Triple("nth-last-child", ":nth-last-child(1)", ""),
            Triple("nth-last-of-type", ":nth-last-of-type(1)", "div")
        )) {
            case(pseudo) {
                page.assertMatches(pseudo, "$name-target")
                page.byId("$name-container").assertSelects(":scope > $type$pseudo", "$name-target")
            }
        }
    }

    private fun TreeNode.innerElements(): List<TreeNode> =
        descendants().filter { it.type == NodeType.ELEMENT }.toList()

    private fun String.toPositions(): List<Int> = split(' ').filter { it.isNotEmpty() }.map { it.toInt() }
}
