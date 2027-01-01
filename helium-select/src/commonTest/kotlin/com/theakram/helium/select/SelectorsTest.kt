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

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.QuirksMode
import com.theakram.helium.tree.TreeNode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SelectorsTest {

    @Test
    fun `scope is the node that is searched`() {
        val page = parsePage("<div id=outer><div id=inner><p id=a></p></div><p id=b></p></div>")
        val outer = page.byId("outer")
        outer.assertSelects(":scope > p", "b")
        outer.assertSelects(":scope p", "a b")
        outer.assertSelects(":scope", "")
        outer.assertSelects("body :scope > div p", "a")
        assertTrue(outer.matches(":scope"))
        assertSame(outer, outer.closest(":scope"))
        assertNull(outer.closest(":scope :scope"))
        assertSame(outer, page.byId("a").closest(":has(> div > :scope)"))
    }

    @Test
    fun `scope is the root element when a document is searched`() {
        val page = parsePage("<body><p id=a>")
        assertSame(page.documentElement, page.querySelector(":scope"))
        page.assertSelects(":scope > body > p", "a")
        page.assertSelects(":scope > p", "")
    }

    @Test
    fun `scope in a fragment`() {
        val fragment = HTMLParser().parseFragment(
            "<p id=a></p><div id=b><p id=c></p></div><p id=d></p>", TreeNode.createElement("div")
        )
        fragment.assertSelects(":scope > p", "a d")
        fragment.assertSelects(":scope p", "a c d")
        fragment.assertSelects(":is(:scope) > p", "a d")
        fragment.assertSelects(":scope:has(div) > p", "a d")
        fragment.assertSelects(":scope:has(span) > p", "")
        fragment.assertSelects(":not(:scope) > p", "c")
        fragment.assertSelects("* > p", "c")
        fragment.assertSelects(":root", "")
        fragment.assertSelects(":scope", "")
        fragment.assertSelects("p:first-child", "a c")
        assertFalse(fragment.children[0].matches(":scope > p"))
    }

    @Test
    fun `template contents are a tree of their own`() {
        val page = parsePage("<template id=t><p id=a></p><div><p id=b></p></div></template><p id=c></p>")
        page.assertSelects("p", "c")
        page.assertSelects("template p", "")
        page.assertSelects("template:empty", "t")
        page.assertSelects("template:has(p)", "")
        val content = page.byId("t").templateContent!!
        content.assertSelects("p", "a b")
        content.assertSelects(":scope > p", "a")
        content.assertSelects("template p", "")
        assertNull(content.children[0].closest("template"))
    }

    @Test
    fun `quirks mode ignores the case of IDs and classes`() {
        val html = "<p id=One class='Two Three'></p>"
        val quirks = parsePage(html)
        assertEquals(QuirksMode.QUIRKS, quirks.quirksMode)
        for (selector in listOf("#one", "#ONE", ".two", ".THREE", "p.two.three", ":is(#one)")) {
            quirks.assertSelects(selector, "One")
        }
        quirks.assertSelects("[class~=two]", "")
        quirks.assertSelects("[id=one]", "")

        val standards = parsePage("<!DOCTYPE html>$html")
        for (selector in listOf("#one", ".two", ".THREE")) standards.assertSelects(selector, "")
        standards.assertSelects("#One.Two.Three", "One")
    }

    @Test
    fun `quirks mode ignores the case of ASCII letters only`() {
        val page = parsePage("<p id=\u00C9 class=\u212A></p>")
        page.assertSelects("#\u00E9", "")
        page.assertSelects(".k", "")
        page.assertSelects("#\u00C9", "\u00C9")
    }

    @Test
    fun `whitespace in empty elements`() {
        val page = parsePage("<p id=a></p><p id=b> \n\t</p><p id=c><!-- --></p><p id=d>&nbsp;</p><p id=e><b></b></p>")
        page.assertSelects("p:empty", "a b c")
    }

    @Test
    fun `restrictions pass through logical combinations`() {
        assertInvalid(":host(:not(.a .b))", ":host(:not(:not(.a .b)))", ":host-context(:not(a b))", "::slotted(:not(a b))")
        assertInvalid("::before:not(p)", "::before:not(:hover :hover)", "::before:has(:hover)", "::before:not(:has(p))")
        assertMatchesNothing(
            ":host(:is(.a .b))", ":host(:not(.a))", ":host(:has(a b))", ":host(:nth-child(1 of a b))",
            "::before:not(:hover)", "::before:is(p)", "::before:is(:hover :hover)", "::before:not(:hover):hover"
        )
        parsePage("<p id=a>").assertSelects("p:not(:host(b), b p):not(b p)", "a")
    }

    @Test
    fun `pseudo-elements after other pseudo-elements`() {
        assertMatchesNothing(
            "::slotted(p)::marker", "::slotted(p)::placeholder", "::slotted(p)::file-selector-button",
            "::slotted(p)::part(x)", "::slotted(p)::backdrop", "::part(x)::part(y)", "::details-content::slotted(p)",
            "::part(x)::slotted(p.a:not(b))::before:hover"
        )
        assertInvalid(
            "::slotted(p)::selection", "::slotted(p)::first-line", "::slotted(p)::slotted(p)", "::before::before",
            "::before::slotted(p)", "::part(x)::prefix", "::part(x)p", "::part(x).a", "::part(x) p"
        )
    }

    // https://drafts.csswg.org/css-pseudo-4/#typedef-highlight-name-selector
    @Test
    fun `highlight takes a name or a star`() {
        assertMatchesNothing("::highlight(a)", "::highlight(*)", "p::highlight( * )")
        assertInvalid("::highlight", "::highlight()", "::highlight(a b)", "::highlight(* *)", "::highlight(a, b)")
        assertInvalid("::highlight(inherit)", "::highlight(DEFAULT)", "::highlight(revert-layer)")
    }

    @Test
    fun `has-slotted never matches`() {
        assertMatchesNothing(":has-slotted", "p:has-slotted", "slot:has-slotted")
        parsePage("<slot id=a><b></b></slot>").assertSelects("slot:not(:has-slotted)", "a")
        assertInvalid(":has-slotted()", ":has-slotted(p)")
    }

    @Test
    fun `any pseudo-class can follow an element-backed pseudo-element`() {
        assertMatchesNothing(
            "::part(x):has(.a)", "::part(x):has(p > b)", "::part(x):nth-child(1 of p)", "::part(x):host(p)",
            "::part(x):not(p)", "::details-content:not(a b):empty"
        )
        assertInvalid("::part(x)::before:has(p)", "::part(x)::before:empty", "::part(x):not(::before)")
    }

    @Test
    fun `no space is needed before of`() {
        val page = parsePage("<p id=a></p><b id=b></b><p id=c></p>")
        page.assertSelects("body > :nth-child(n/**/of p)", "a c")
        page.assertSelects("body > :nth-child(odd/**/of p)", "a")
        page.assertSelects("body > :nth-child(2/**/of p)", "c")
        assertInvalid(":nth-child(nof p)", ":nth-child(oddof p)", ":nth-child(2of p)", ":nth-child(n+1of p)")
    }

    private fun assertInvalid(vararg selectors: String) = selectors.forEach {
        assertFailsWith<SelectorSyntaxException>(it) { SelectorParser(it).parse() }
    }

    private fun assertMatchesNothing(vararg selectors: String) = selectors.forEach {
        parsePage("<p class=a><b></b></p>").assertSelects(it, "")
    }

    @Test
    fun `attribute values`() {
        val page = parsePage(
            "<p id=a data-x=one-two></p><p id=b data-x=''></p><p id=c data-x=ONE></p><p id=d data-x='one two'></p>" +
                "<p id=e></p><input id=f type=TEXT><svg><a id=g type=TEXT xlink:href=x></a></svg>"
        )
        for ((selector, ids) in listOf(
            "[data-x]" to "a b c d", "[data-x='one two']" to "d", "[data-x='']" to "b",
            "[data-x^=one]" to "a d", "[data-x^=two]" to "", "[data-x^='']" to "",
            "[data-x$=two]" to "a d", "[data-x$=one]" to "", "[data-x$='']" to "",
            "[data-x*=e-t]" to "a", "[data-x*=x]" to "", "[data-x*='']" to "",
            "[data-x|=one]" to "a", "[data-x|=on]" to "", "[data-x|='']" to "b",
            "[data-x~=two]" to "d", "[data-x~='one two']" to "", "[data-x~='']" to "",
            "[data-x^=ONE i]" to "a c d", "[data-x=one i]" to "c", "[data-x=one s]" to "", "[data-x=ONE s]" to "c",
            // HTML compares the values of some attributes without case, but only on its own elements
            "[type=text]" to "f", "[type=text s]" to "", "[type=text i]" to "f g", "[type=TEXT]" to "f g",
            "[href]" to "", "[|href]" to "", "[*|href]" to "g", "[*|href=x]" to "g", "[*|href=y]" to ""
        )) {
            page.assertSelects(selector, ids)
        }
    }

    @Test
    fun `pseudo-classes of elements`() {
        fun check(html: String, matchesA: String, matchesB: String? = null) {
            val page = parsePage("<!DOCTYPE html>$html")
            page.assertSelects("[id]$matchesA", "a")
            if (matchesB != null) page.assertSelects("[id]$matchesB", "b")
        }
        check("<html id=a><body id=b>", ":root")
        check("<p id=a></p><p id=b>x</p>", ":empty")
        check("<p><b id=a></b></p><p><b id=b></b><i></i></p>", ":only-child")
        check("<p><b id=a></b><i></i></p><p><b id=b></b><b></b></p>", ":only-of-type")
        check("<a id=a href=x></a><a id=b></a>", ":link")
        check("<a id=a href=x></a><a id=b></a>", ":any-link")
        check("<p id=a></p><x-a id=b></x-a>", ":defined")
        check("<details id=a open></details><details id=b></details>", ":open")
        check("<video id=a></video><p id=b></p>", ":paused")
        check("<video id=a muted></video><video id=b></video>", ":muted")
        check("<h1 id=a></h1><p id=b></p>", ":heading")
        check("<form><button id=a></button><button id=b></button></form>", ":default")
        check("<input id=a placeholder=x><input id=b placeholder=x value=y>", ":placeholder-shown")
        check("<progress id=a></progress><progress id=b value=1></progress>", ":indeterminate")
        check("<input id=a><input id=b disabled>", ":enabled", ":disabled")
        check("<input id=a><input id=b readonly>", ":read-write", ":read-only")
        check("<input id=a type=checkbox checked><input id=b type=checkbox>", ":checked", ":unchecked")
        check("<input id=a required><input id=b>", ":required", ":optional")
        check("<input id=a required value=x><input id=b required>", ":valid", ":invalid")
        check(
            "<input id=a type=number max=5 value=1><input id=b type=number max=5 value=9>",
            ":in-range", ":out-of-range"
        )
    }

    @Test
    fun `nodes that can not be searched`() {
        val text = TreeNode.createText("a")
        assertFailsWith<IllegalArgumentException> { text.querySelector("a") }
        assertFailsWith<IllegalArgumentException> { text.querySelectorAll("a") }
        assertFailsWith<IllegalArgumentException> { text.matches("a") }
        assertFailsWith<IllegalArgumentException> { parsePage("").closest("a") }
    }

    // A search that is repeated for every element would take minutes in the trees below

    @Test
    fun `very deep trees`() {
        val depth = 100_000
        val root = TreeNode.createElement("a")
        var deepest = root
        repeat(depth - 1) {
            val child = TreeNode.createElement("a")
            deepest.appendChild(child)
            deepest = child
        }
        deepest.appendChild(TreeNode.createElement("b"))

        fun count(selector: String) = root.querySelectorAll(selector).size
        assertEquals(1, count("a a a a b"))
        assertEquals(1, count("a > a > a > a > b"))
        assertEquals(0, count("i a a a a"))
        assertEquals(0, count("i > a a > a a"))
        assertEquals(depth - 1, count(":scope a"))
        assertEquals(1, count(":scope > a"))
        assertEquals(depth, count(":is(a a, i) b, a"))
        assertEquals(depth - 4, count("a:has(a a a)"))
        assertEquals(depth - 1, count("a:has(a b), a:has(> b)"))
        assertEquals(0, count(":has(i)"))
        assertEquals(depth - 1, count("a:not(:has(a i))"))
        assertEquals(depth, count(":only-child"))
        assertEquals(depth, count(":dir(ltr)"))
        assertEquals(0, count(":lang(en)"))
        assertEquals(depth, count(":read-only"))
        assertSame(root, deepest.closest(":not(a a)"))
        assertTrue(deepest.matches("a a a a"))
    }

    @Test
    fun `very wide trees`() {
        val width = 100_000
        val root = TreeNode.createElement("div")
        repeat(width) { root.appendChild(TreeNode.createElement("a")) }
        root.appendChild(TreeNode.createElement("b"))

        fun count(selector: String) = root.querySelectorAll(selector).size
        assertEquals(1, count("a ~ a ~ a ~ b"))
        assertEquals(0, count("i ~ a ~ a"))
        assertEquals(0, count("i + a ~ a + a"))
        assertEquals(0, count("i ~ a + a ~ a"))
        assertEquals(width, count(":has(~ b)"))
        assertEquals(width - 2, count("a:has(~ a ~ a)"))
        assertEquals(0, count(":has(~ i)"))
        assertEquals(0, count(":has(+ a ~ i)"))
        assertEquals(width / 2, count("a:nth-child(even)"))
        assertEquals(width / 2, count("a:nth-last-of-type(even)"))
        assertEquals(width / 4, count(":nth-child(2n of :nth-child(even):is(a))"))
        assertEquals(1, count(":only-of-type"))
    }

    @Test
    fun `many children of an element that is slow to check`() {
        val count = 100_000
        fun assertCount(selector: String, parent: TreeNode, childName: String) {
            repeat(count) { parent.appendChild(TreeNode.createElement(childName)) }
            val root = parent.parent ?: parent
            assertEquals(count, root.querySelectorAll(selector).size, selector)
        }

        val select = parsePage("<select required>").querySelector("select")!!
        assertCount("select:invalid > option", select, "option")
        assertEquals(count, select.querySelectorAll("select:invalid option").size)

        val withClasses = TreeNode.createElement("div")
        withClasses.setAttribute("class", "a ".repeat(count) + "x")
        assertCount(".x > b", withClasses, "b")
        assertEquals(count, withClasses.querySelectorAll(".x b").size)

        val withLanguage = TreeNode.createElement("div")
        withLanguage.setAttribute("lang", "x" + "-a".repeat(count))
        assertCount("b:not(:lang(en))", withLanguage, "b")
        assertEquals(count, withLanguage.querySelectorAll("b:lang(x-a)").size)

        val withComments = TreeNode.createElement("div")
        repeat(count) { withComments.appendChild(TreeNode.createComment("")) }
        assertCount("div:not(:empty) > b", withComments, "b")

        val afterComments = TreeNode.createElement("div")
        val outer = TreeNode.createElement("div")
        outer.appendChild(TreeNode.createElement("i"))
        repeat(count) { outer.appendChild(TreeNode.createComment("")) }
        outer.appendChild(afterComments)
        assertCount("i + div > b", afterComments, "b")
    }

    @Test
    fun `very long selectors`() {
        val root = TreeNode.createElement("div")
        repeat(1_000) { root.appendChild(TreeNode.createElement("a")) }
        assertEquals(1_000, root.querySelectorAll(List(20_000) { "i" }.joinToString(",") + ",a").size)
        assertEquals(1, root.querySelectorAll(List(1_000) { "a" }.joinToString("+")).size)
        assertEquals(1, root.querySelectorAll(List(1_000) { "a" }.joinToString("~")).size)
        assertFailsWith<SelectorSyntaxException> { root.querySelector(":not(".repeat(100_000)) }
    }

    /** Compares the results with a matcher that tries everything. */
    @Test
    fun `random trees and selectors`() {
        val random = Random(1)
        repeat(300) {
            val root = randomTree(random)
            val elements = root.descendants().filter { it.type == NodeType.ELEMENT }.toList()
            repeat(20) {
                val selector = randomSelector(random, allowHas = true)
                val parsed = SelectorParser(selector).parse()
                val slow = SlowMatcher(root)
                assertEquals(
                    elements.filter { element -> parsed.any { slow.matches(it, element) } },
                    root.querySelectorAll(selector),
                    selector
                )
            }
        }
    }

    private fun randomTree(random: Random): TreeNode {
        val root = if (random.nextBoolean()) TreeNode.createElement("a") else TreeNode.createDocumentFragment()
        val nodes = arrayListOf(root)
        repeat(random.nextInt(2, 25)) {
            val element = TreeNode.createElement("abc".random(random).toString())
            nodes[random.nextInt(nodes.size)].appendChild(element)
            nodes.add(element)
        }
        return root
    }

    private fun randomSelector(random: Random, allowHas: Boolean): String = buildString {
        repeat(random.nextInt(1, 6)) { index ->
            if (index > 0) append(listOf(" ", " > ", " + ", " ~ ").random(random))
            when (random.nextInt(if (allowHas) 12 else 8)) {
                in 0..5 -> append("abc".random(random))
                6 -> append("*")
                7 -> append(":scope")
                8 -> append(":is(${randomSelector(random, false)}, ${randomSelector(random, false)})")
                9 -> append(":not(${randomSelector(random, false)})")
                else -> {
                    val combinator = listOf("", "> ", "+ ", "~ ").random(random)
                    append("*:has($combinator${randomSelector(random, false)})")
                }
            }
        }
    }

    private class SlowMatcher(private val scope: TreeNode) {
        fun matches(selector: ComplexSelector, element: TreeNode): Boolean =
            matches(selector.parts, selector.parts.lastIndex, element)

        private fun matches(parts: List<Part>, index: Int, node: TreeNode): Boolean {
            if (!parts[index].compound.all { matches(it, node) }) return false
            if (node.type != NodeType.ELEMENT && !parts[index].compound.all(::canMatchFragment)) return false
            if (index == 0) return true
            return candidates(parts[index].combinator!!, node).any { matches(parts, index - 1, it) }
        }

        private fun canMatchFragment(selector: SimpleSelector): Boolean {
            val selectors = when (selector) {
                is SimpleSelector.Scope -> return true
                is SimpleSelector.Is -> selector.selectors
                is SimpleSelector.Not -> selector.selectors
                else -> return false
            }
            return selectors.any { it.parts.last().compound.all(::canMatchFragment) }
        }

        private fun matches(selector: SimpleSelector, node: TreeNode): Boolean = when (selector) {
            is SimpleSelector.Type -> selector.name == null || selector.name.original == node.localName
            is SimpleSelector.Scope -> node === scope
            is SimpleSelector.Is -> selector.selectors.any { matches(it, node) }
            is SimpleSelector.Not -> selector.selectors.none { matches(it, node) }
            is SimpleSelector.Has -> selector.selectors.any { relative -> matchesRelative(relative.parts, 0, node) }
            else -> error("Not generated")
        }

        private fun matchesRelative(parts: List<Part>, index: Int, anchor: TreeNode): Boolean {
            if (index == parts.size) return true
            val reached = scope.descendants().filter { anchor in candidates(parts[index].combinator!!, it) }
            return reached.any { node ->
                parts[index].compound.all { matches(it, node) } && matchesRelative(parts, index + 1, node)
            }
        }

        private fun candidates(combinator: Combinator, node: TreeNode): List<TreeNode> {
            val ancestors = generateSequence(node.parent) { it.parent }.toList()
            val before = node.parent?.children?.takeWhile { it !== node }.orEmpty()
            return when (combinator) {
                Combinator.DESCENDANT -> ancestors
                Combinator.CHILD -> ancestors.take(1)
                Combinator.NEXT_SIBLING -> before.takeLast(1)
                Combinator.SUBSEQUENT_SIBLING -> before
            }
        }
    }
}
