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
import kotlin.test.assertTrue

/**
 * Tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef in css/selectors/invalidation/
 * that only need changes of the tree and of attributes. Where they look at the color of an element, its color is the
 * one of the last style rule that matches.
 */
class WptCssInvalidationTest {

    @Test
    fun `is with complex selectors inside has`() = runCases(238) {
        runChanges("css/selectors/invalidation/is-pseudo-containing-complex-in-has.html")
    }

    @Test
    fun `not with complex selectors inside has`() = runCases(230) {
        runChanges("css/selectors/invalidation/not-pseudo-containing-complex-in-has.html")
    }

    // The steps are calls in the script of the page. Each of them also checks a color, which says the same again.
    private fun WptCases.runChanges(path: String) {
        val page = wptPage(path)
        val selectorLine = Regex("""(?:let )?selector = "(.*)";?""")
        val classChange = Regex("""testClassChange\((\w+), "(\w+)", "(\w+)", selector, (\w+), "(\w+)", \w+\);""")
        val insertion = Regex(
            """testSiblingInsertionRemoval\("(\w+)", "(\w+)", selector, "(\w+)", (\w+), \w+, (\w+), \w+\);"""
        )
        var selector = ""

        fun check(line: String, subject: String, expected: String) = case("$selector: $line") {
            assertEquals(expected.toBoolean(), page.byId(subject).matches(selector))
        }

        for (line in readWptFile(path).lines()) {
            selectorLine.matchEntire(line)?.let { selector = it.groupValues[1] }
            classChange.matchEntire(line)?.let {
                val (operation, name, id, expected, subject) = it.destructured
                if (operation == "addClass") page.byId(id).addClass(name) else page.byId(id).removeClass(name)
                check(line, subject, expected)
            }
            insertion.matchEntire(line)?.let {
                val (name, before, subject, inserted, removed) = it.destructured
                val next = page.byId(before)
                val div = TreeNode.createElement("div")
                div.addClass(name)
                next.parent!!.insertBefore(div, next)
                check("$line inserted", subject, inserted)
                next.parent!!.removeChild(div)
                check("$line removed", subject, removed)
            }
        }
    }

    @Test
    fun `siblings inside has`() = runCases(71) {
        val page = wptPage("css/selectors/invalidation/has-sibling.html")
        val check = colorCheck(
            page.byId("subject"),
            "div, main" to "grey",
            "#subject:has(~ .test)" to "red",
            "#subject:has(+ .test)" to "green",
            "#subject:has(~ div .test)" to "blue",
            "#subject:has(~ div > .test)" to "purple",
            "#subject:has(+ div .test)" to "yellow",
            "#subject:has(+ div > .test)" to "pink"
        )
        check("initial", "grey")
        for ((id, color) in listOf(
            "first_sibling" to "green",
            "second_sibling" to "red",
            "third_sibling" to "red",
            "first_sibling_child" to "pink",
            "first_sibling_descendant" to "yellow",
            "third_sibling_child" to "purple",
            "third_sibling_descendant" to "blue"
        )) {
            page.byId(id).addClass("test")
            check("add .test to $id", color)
            page.byId(id).removeClass("test")
            check("remove .test from $id", "grey")
        }

        fun insert(after: Boolean, html: String, vararg expected: Pair<String, String>) {
            for ((id, color) in expected) checkInsertion(page.byId(id), after, html, color, check)
        }

        insert(
            after = false, "<div class=test></div>",
            "first_sibling" to "green",
            "second_sibling" to "red",
            "third_sibling" to "red",
            "first_sibling_child" to "pink",
            "first_sibling_descendant" to "yellow",
            "third_sibling_child" to "purple",
            "third_sibling_descendant" to "blue"
        )
        insert(
            after = true, "<div class=test></div>",
            "first_sibling" to "red",
            "second_sibling" to "red",
            "third_sibling" to "red",
            "first_sibling_child" to "pink",
            "first_sibling_descendant" to "yellow",
            "third_sibling_child" to "purple",
            "third_sibling_descendant" to "blue"
        )
        insert(
            after = false, "<div><div class=test></div></div>",
            "first_sibling" to "pink",
            "second_sibling" to "purple",
            "third_sibling" to "purple",
            "first_sibling_child" to "yellow",
            "first_sibling_descendant" to "yellow",
            "third_sibling_child" to "blue",
            "third_sibling_descendant" to "blue"
        )
        insert(
            after = true, "<div><div class=test></div></div>",
            "first_sibling" to "purple",
            "second_sibling" to "purple",
            "third_sibling" to "purple",
            "first_sibling_child" to "yellow",
            "first_sibling_descendant" to "yellow",
            "third_sibling_child" to "blue",
            "third_sibling_descendant" to "blue"
        )
    }

    @Test
    fun `not inside has`() = runCases(21) {
        val page = wptPage("css/selectors/invalidation/has-with-not.html")
        val check = colorCheck(
            page.byId("subject"),
            "div, main" to "grey",
            "#subject:has(:not(.test))" to "green",
            "#subject:has(.test :not(.test))" to "red"
        )
        check("initial", "grey")
        val colors = listOf("subject_child" to "green", "subject_descendant" to "red")
        for ((id, color) in colors) {
            page.byId(id).removeClass("test")
            check("remove .test from $id", color)
            page.byId(id).addClass("test")
            check("add .test to $id", "grey")
        }
        for (html in listOf("<div></div>", "<div><div></div></div>")) {
            for (after in listOf(false, true)) {
                for ((id, color) in colors) checkInsertion(page.byId(id), after, html, color, check)
            }
        }
    }

    @Test
    fun `is with child combinator inside has`() = runCases(10) {
        val page = wptPage("css/selectors/invalidation/has-with-is-child-combinator.html")
        val subject = page.byId("subject")
        val child = page.byId("direct_child")
        val grandchild = page.byId("grandchild")
        val check = colorCheck(
            subject,
            "div, main" to "grey",
            "#subject:has(> :is(.parent > .child))" to "green",
            "#subject:has(> :is(.parent .descendant))" to "blue",
            "#subject:has(:is(.deep-parent > .deep-child))" to "red"
        )
        check("initial", "grey")
        subject.addClass("parent")
        check("add .parent to subject", "grey")
        child.addClass("child")
        check("add .child to direct_child", "green")
        child.removeClass("child")
        check("remove .child from direct_child", "grey")
        check("add .parent to subject for .descendant test", "grey")
        child.addClass("descendant")
        check("add .descendant to direct_child", "blue")
        child.removeClass("descendant")
        check("remove .descendant from direct_child", "grey")
        subject.removeClass("parent")
        grandchild.addClass("deep-child")
        check("add .deep-child to grandchild", "grey")
        child.addClass("deep-parent")
        check("add .deep-parent to direct_child", "red")
        child.removeClass("deep-parent")
        check("remove .deep-parent from direct_child", "grey")
    }

    @Test
    fun `empty inside has`() = runCases(6) {
        val page = wptPage("css/selectors/invalidation/empty-pseudo-in-has.html")
        val subject = page.byId("subject")
        val check = colorCheck(
            subject,
            "#subject" to "red",
            "#subject:has(:empty)" to "green",
            "#subject:has(:not(:empty))" to "blue"
        )
        check("Empty #subject", "red")
        val child = TreeNode.createElement("div")
        subject.appendChild(child)
        check("Insert div#child to #subject", "green")
        child.setInnerHtml("<div></div>")
        check("Insert div to div.#child", "blue")
        child.setInnerHtml("")
        check("Remove div from div.#child", "green")
        child.setInnerHtml("Test")
        check("Insert text into div.#child", "blue")
        child.setInnerHtml("")
        check("Remove text from div.#child", "green")
    }

    @Test
    fun `heading inside has`() = runCases(72) {
        val page = wptPage("css/selectors/invalidation/heading-pseudo-class-in-has.html")
        val ancestor = page.byId("ancestor")
        val sibling = page.byId("sibling")
        val rules = listOf(
            "#ancestor:has(:heading(1)) ~ #has_heading_1",
            "#ancestor:has(:heading(2)) ~ #has_heading_2",
            "#ancestor:has(:heading(3)) ~ #has_heading_3",
            "#ancestor:has(:heading(1, 2)) ~ #has_heading_1_2",
            "#sibling:has(+ :heading(1)) ~ #has_adjacent_heading_1",
            "#sibling + :heading(1) ~ #adjacent_heading_1"
        )

        fun check(step: String, vararg matching: String) {
            for (rule in rules) {
                val id = rule.substringAfterLast('#')
                case("$step: $id") { assertEquals(id in matching, page.byId(id).matches(rule)) }
            }
        }

        val (h1, h2, h3) = listOf("h1", "h2", "h3").map { TreeNode.createElement(it) }
        check("Initial")
        ancestor.appendChild(h1)
        check("Append h1 to #ancestor", "has_heading_1", "has_heading_1_2")
        ancestor.appendChild(h2)
        check("Append h2 to #ancestor", "has_heading_1", "has_heading_2", "has_heading_1_2")
        ancestor.appendChild(h3)
        check("Append h3 to #ancestor", "has_heading_1", "has_heading_2", "has_heading_3", "has_heading_1_2")
        ancestor.removeChild(h1)
        check("Remove h1 from #ancestor", "has_heading_2", "has_heading_3", "has_heading_1_2")
        ancestor.removeChild(h2)
        check("Remove h2 from #ancestor", "has_heading_3")
        ancestor.removeChild(h3)
        check("Remove h3 from #ancestor")
        sibling.parent!!.insertBefore(h1, sibling.nextSibling)
        check("Insert h1 adjacent to #sibling", "has_adjacent_heading_1", "adjacent_heading_1")
        sibling.parent!!.removeChild(h1)
        check("Remove h1 adjacent to #sibling")
        ancestor.setInnerHtml("<div></div>")
        check("Append div to #ancestor")
        ancestor.setInnerHtml("<h1></h1>")
        check("Replace div with h1 in #ancestor", "has_heading_1", "has_heading_1_2")
        ancestor.setInnerHtml("")
        check("Remove h1_replacement from #ancestor")
    }

    @Test
    fun `siblings before and after the match`() = runCases(3) {
        val page = wptPage("css/selectors/invalidation/has-side-effect.html")
        val block = page.byId("blocks_match")
        val next = page.byId("next_sibling")

        fun check(name: String, expected: Boolean) = case(name) {
            assertEquals(expected, page.byId("subject").matches("#subject:has(+ #next_sibling)"))
            val previous = page.byId("prev_sibling")
            assertEquals(expected, previous.matches("#prev_sibling:has(+ #subject + #next_sibling)"))
        }

        check("Initial colors", false)
        page.byId("main").removeChild(block)
        check("Matches after #blocks_match removed", true)
        page.byId("main").insertBefore(block, next)
        check("Does not match after #blocks_match added", false)
    }

    @Test
    fun `small pages`() = runCases(8) {
        val not = wptPage("css/selectors/invalidation/not-001.html")
        val divs = not.elementsNamed("div")
        case("not-001 precondition") {
            assertEquals(listOf(true, true, true), divs.map { it.matches(":not(.b ~ *)") })
        }
        case("not-001") {
            not.byId("b").addClass("b")
            assertEquals(listOf(true, false, false), divs.map { it.matches(":not(.b ~ *)") })
        }
        case("any-link-pseudo") {
            val page = wptPage("css/selectors/invalidation/any-link-pseudo.html")
            page.assertNotMatches("#link:any-link", "link")
            page.byId("link").setAttribute("href", "not-visited.html")
            page.assertMatches("#link:any-link", "link")
        }
        for ((name, selector) in listOf(
            "nth-child-of-is" to "p:nth-child(even of :is(.c))",
            "nth-child-of-in-is" to "p:is(:nth-child(even of .c))"
        )) {
            case(name) {
                val page = wptPage("css/selectors/invalidation/$name.html")
                page.byId("toggler").removeClass("c")
                val paragraphs = page.elementsNamed("p")
                assertEquals(listOf(paragraphs[4], paragraphs[6]), page.querySelectorAll(selector))
            }
        }
        case("negated-has-in-nonsubject-position") {
            val page = wptPage("css/selectors/invalidation/negated-has-in-nonsubject-position.html")
            page.byId("dut").addClass("a")
            assertFalse(page.byId("dut").querySelector(".c")!!.matches(".b:not(.ancestor:has(+ .sibling) .a) .c"))
        }
        case("svg-mixed-case-attribute") {
            val page = wptPage("css/selectors/invalidation/svg-mixed-case-attribute.html")
            val svg = page.elementsNamed("svg").single()
            assertFalse(svg.matches("svg[viewBox]"))
            svg.setAttribute("viewBox", "0 0 100 100")
            assertTrue(svg.matches("svg[viewBox]"))
            svg.removeAttribute("viewBox")
            assertFalse(svg.matches("svg[viewBox]"))
        }
        case("lang-pseudo-class-in-has-multiple-document-elements") {
            val page = wptPage("css/selectors/invalidation/lang-pseudo-class-in-has-multiple-document-elements.html")
            assertTrue(page.querySelector("div")!!.matches("*:has(:lang(fr))"))
        }
    }

    private fun WptCases.colorCheck(
        element: TreeNode,
        vararg rules: Pair<String, String>
    ): (String, String) -> Unit = { name, expected ->
        case(name) { assertEquals(expected, rules.last { (selector) -> element.matches(selector) }.second) }
    }

    private fun checkInsertion(
        element: TreeNode,
        after: Boolean,
        html: String,
        color: String,
        check: (String, String) -> Unit
    ) {
        val parent = element.parent!!
        val holder = TreeNode.createElement("div")
        holder.setInnerHtml(html)
        val added = holder.firstChild!!
        holder.removeChild(added)
        parent.insertBefore(added, if (after) element.nextSibling else element)
        val place = if (after) "after" else "before"
        check("insert $html $place ${element.id}", color)
        parent.removeChild(added)
        check("remove $html $place ${element.id}", "grey")
    }
}
