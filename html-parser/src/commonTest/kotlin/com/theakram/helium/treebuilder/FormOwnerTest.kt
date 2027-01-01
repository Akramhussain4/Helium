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
package com.theakram.helium.treebuilder

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.Attribute
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * "Create an element for a token" associates form-associated elements with the form element pointer.
 */
internal class FormOwnerTest {

    private fun body(html: String): TreeNode =
        HTMLParser().parse("<!DOCTYPE html>$html").findChildElement("html")!!.findChildElement("body")!!

    private fun TreeNode.first(localName: String): TreeNode = descendants().first { it.localName == localName }

    @Test
    fun `form-associated elements inside a form get it as their form owner`() {
        val body = body("<form><div><input><img><button></button></div></form>")
        val form = body.first("form")

        assertSame(form, body.first("input").formOwner)
        assertSame(form, body.first("img").formOwner)
        assertSame(form, body.first("button").formOwner)
        assertNull(body.first("div").formOwner)
    }

    @Test
    fun `elements after the form end tag have no form owner`() {
        assertNull(body("<form></form><input>").first("input").formOwner)
    }

    @Test
    fun `a foster parented input is associated with the form element pointer`() {
        // In a table, the form is inserted and popped at once but stays the form element pointer, and the input,
        // foster parented before the table, is in the same tree
        val body = body("<table><form><input type=text></table>")
        val form = body.first("form")

        assertSame(form, body.first("input").formOwner)
    }

    @Test
    fun `a listed element with a form attribute is not associated`() {
        val body = body("<form><input form=other><img form=other>")
        val form = body.first("form")

        assertNull(body.first("input").formOwner)
        // img is form-associated but not listed, so its form attribute doesn't matter
        assertSame(form, body.first("img").formOwner)
    }

    @Test
    fun `elements in template contents are not associated`() {
        val body = body("<form><template><input></template>")
        val input = body.first("form").first("template").templateContent!!.first("input")

        assertNull(input.formOwner)
    }

    @Test
    fun `elements parsed as a fragment are not associated`() {
        val context = TreeNode.createElement("form")

        val input = HTMLParser().parseFragment("<input>", context).children.single()

        assertNull(input.formOwner)
    }

    @Test
    fun `an element still inside a form after its end tag is reset to that form when inserted`() {
        // The form end tag clears the form element pointer, but the div keeps the input inside the form
        val body = body("<form id=f><div></form><input>")

        assertSame(body.first("form"), body.first("input").formOwner)
    }

    @Test
    fun `elements in template contents get their nearest ancestor form`() {
        val template = body("<form><template><form id=t><input></template>").first("template")
        val contents = template.templateContent!!

        assertSame(contents.first("form"), contents.first("input").formOwner)
    }

    @Test
    fun `elements parsed as a fragment get their nearest ancestor form`() {
        val nodes = HTMLParser().parseFragment("<form id=f><input></form>", TreeNode.createElement("div"))

        assertSame(nodes.first("form"), nodes.first("input").formOwner)
    }

    @Test
    fun `a form attribute names a form already in the document`() {
        val body = body("<form id=other></form><form id=f><input form=other>")

        assertSame(body.descendants().first { it.getAttribute("id") == "other" }, body.first("input").formOwner)
    }

    @Test
    fun `an element moved out of its form by the adoption agency loses it`() {
        // The adoption agency removes the div holding the input from the form and appends it elsewhere
        assertNull(body("<div><form id=f></div><a><div><input></a>").first("input").formOwner)
        assertNull(body("<div><form id=f></div><b><p><input></b>").first("input").formOwner)
    }

    @Test
    fun `changing the form attribute resets the form owner`() {
        val body = body("<form id=a></form><form id=b><input>")
        val input = body.first("input")

        input.setAttribute("form", "a")

        assertSame(body.descendants().first { it.getAttribute("id") == "a" }, input.formOwner)
    }

    @Test
    fun `a form attribute naming a form inserted later is reset when the form is inserted`() {
        val body = body("<input form=later><form id=later></form>")

        assertSame(body.first("form"), body.first("input").formOwner)
    }

    @Test
    fun `changing an ID resets the elements whose form attribute names it`() {
        val body = body("<form id=a></form><form id=b></form><input form=b>")
        val (a, b) = body.children.filter { it.localName == "form" }
        val input = body.first("input")

        b.setAttribute("id", "c")
        assertNull(input.formOwner)

        a.setAttribute("id", "b")
        assertSame(a, input.formOwner)
    }

    @Test
    fun `a node can't be inserted into its own descendant`() {
        val outer = TreeNode.createElement("div")
        val inner = TreeNode.createElement("div")
        outer.appendChild(inner)

        kotlin.test.assertFailsWith<IllegalArgumentException> { inner.appendChild(outer) }
    }

    @Test
    fun `deep trees and many form attributes don't overflow or slow down`() {
        // A 50,000 deep chain built leaf by leaf and moved into a document, then a form attribute changed at its bottom
        val document = HTMLParser().parse("<form id=x></form>")
        var top = TreeNode.createElement("div")
        val chainTop = top
        repeat(50_000) {
            val child = TreeNode.createElement("div")
            top.appendChild(child)
            top = child
        }
        val input = TreeNode.createElement("input")
        top.appendChild(input)
        document.findChildElement("html")!!.findChildElement("body")!!.appendChild(chainTop)
        input.setAttribute("form", "x")
        assertSame(document.descendants().first { it.localName == "form" }, input.formOwner)

        // Many listed elements with a form attribute among many elements
        val html = "<form id=f></form>" + "<span></span>".repeat(20_000) + "<input form=f>".repeat(2_000)
        val body = body(html)
        assertSame(body.first("form"), body.descendants().last().formOwner)
    }

    @Test
    fun `controls inserted in a deep tree get the form above them after the tree is moved`() {
        fun chain(length: Int): List<TreeNode> = List(length) { TreeNode.createElement("div") }
            .also { it.zipWithNext { parent, child -> parent.appendChild(child) } }

        fun TreeNode.ownerOfNewInput(): TreeNode? {
            val input = TreeNode.createElement("input")
            appendChild(input)
            return input.formOwner
        }

        val forms = List(2) { TreeNode.createElement("form") }
        val upper = chain(500)
        val lower = chain(500)
        upper.last().appendChild(lower.first())
        assertNull(lower.last().ownerOfNewInput())

        // The root gets a parent
        forms[0].appendChild(upper.first())
        assertSame(forms[0], lower.last().ownerOfNewInput())
        assertSame(forms[0], lower[300].ownerOfNewInput())

        // A node in the middle moves to another tree
        forms[1].appendChild(lower.first())
        assertSame(forms[1], lower.last().ownerOfNewInput())
        assertSame(forms[0], upper.last().ownerOfNewInput())

        // A node in the middle leaves its tree
        lower[249].removeChild(lower[250])
        assertNull(lower.last().ownerOfNewInput())
        assertSame(forms[1], lower[249].ownerOfNewInput())

        // A document fragment's children move out of it
        val fragment = TreeNode.createDocumentFragment()
        fragment.appendChild(lower[250])
        assertNull(lower.last().ownerOfNewInput())
        forms[0].appendChild(fragment)
        assertSame(forms[0], lower.last().ownerOfNewInput())
    }

    @Test
    fun `removing an element with an ID resets the form attribute elements that leave with it`() {
        // The div is the first element with ID a, so the input has no owner until the form, holding it, is removed:
        // then, no longer connected, it takes its nearest ancestor form
        val body = body("<div id=a></div><form id=a><input form=a></form>")
        val form = body.first("form")
        val input = body.first("input")
        assertNull(input.formOwner)

        body.removeChild(form)

        assertSame(form, input.formOwner)
    }

    // From web-platform-tests' form-removal-resets-form-owner.html. The parser puts the form in the table, empty, and
    // associates the elements in the cell with it, even though the form is not their ancestor.
    private val formInTable = "<div><table><form><tr><td><input><img><p><select></select></table></form></div><section></section>"

    @Test
    fun `removing a form resets the elements the parser associated with it`() {
        val body = body(formInTable)
        val form = body.first("form")
        val controls = listOf("input", "img", "select").map { body.first(it) }
        controls.forEach { assertSame(form, it.formOwner) }

        form.parent!!.removeChild(form)
        controls.forEach { assertNull(it.formOwner) }

        // Inserting it again doesn't bring the association back
        body.appendChild(form)
        controls.forEach { assertNull(it.formOwner) }

        // From now on they are reset like any other when they are inserted
        controls.forEach { form.appendChild(it) }
        controls.forEach { assertSame(form, it.formOwner) }
    }

    @Test
    fun `an img with a form attribute keeps the form it left the document with`() {
        // It is not a listed element, so its form attribute doesn't matter
        val body = body("<div><table><form><tr><td><img form=x></table></form></div>")
        val form = body.first("form")
        val img = body.first("img")

        body.removeChild(body.first("div"))

        assertSame(form, img.formOwner)
    }

    @Test
    fun `a form only keeps the elements it owns that are not its descendants`() {
        val body = body("<div><form><img></div><input>")
        val form = body.first("form")
        val input = body.first("input")
        assertEquals(setOf(input), form.elementsOutsideForm!!.elements.toSet())

        body.removeChild(input)

        assertEquals(emptySet(), form.elementsOutsideForm!!.elements.toSet())
    }

    @Test
    fun `moving a form resets the elements it leaves behind to their nearest ancestor form`() {
        val body = body(formInTable)
        val form = body.first("form")
        val controls = listOf("input", "img", "select").map { body.first(it) }
        val outerForm = TreeNode.createElement("form").also { body.appendChild(it) }

        outerForm.appendChild(body.first("table"))
        controls.forEach { assertSame(form, it.formOwner) }

        body.first("section").appendChild(form)
        controls.forEach { assertSame(outerForm, it.formOwner) }
    }

    @Test
    fun `removing an ancestor of a form resets only the elements that stay in the old tree`() {
        val body = body("<section><div><form></div><input></section>")
        val section = body.first("section")
        val form = body.first("form")
        val input = body.first("input")

        // The form and the input stay in the same tree
        body.removeChild(section)
        assertSame(form, input.formOwner)

        section.removeChild(section.first("div"))
        assertNull(input.formOwner)
    }

    @Test
    fun `removing a subtree with a form deep in it resets the elements the parser associated with it`() {
        // The div end tag closes the form too, which stays the form element pointer
        val body = body("<section><div><form></div></section><input>")
        assertSame(body.first("form"), body.first("input").formOwner)

        body.removeChild(body.first("section"))

        assertNull(body.first("input").formOwner)
    }

    @Test
    fun `removing many forms that own elements outside of them stays fast`() {
        // Going through the whole tree for each form would take 1.6 billion steps
        val body = body("<section><div><form></div><input></form></section>".repeat(20_000))
        val inputs = body.descendants().filter { it.localName == "input" }.toList()
        assertSame(body.first("form"), inputs.first().formOwner)

        for (section in body.children) section.first("div").let { it.removeChild(it.children.single()) }

        assertEquals(0, inputs.count { it.formOwner != null })
    }

    // From web-platform-tests' form-attribute-tree-mutations.html
    @Test
    fun `an element with a form attribute that leaves the document falls back to its ancestor form`() {
        for (id in listOf("", " id=unrelated")) {
            val body = body("<div><form$id><input form=missing></form></div>")
            val input = body.first("input")
            assertNull(input.formOwner)

            body.removeChild(body.first("div"))

            assertSame(input.parent, input.formOwner)
        }
    }

    @Test
    fun `removing the ancestor of a named form resets elements in both trees`() {
        val body = body("<div><form id=owner></form><input form=owner></div><select form=owner></select>")
        val (inside, outside) = body.first("input") to body.first("select")
        assertSame(body.first("form"), inside.formOwner)
        assertSame(body.first("form"), outside.formOwner)

        body.removeChild(body.first("div"))

        assertNull(inside.formOwner)
        assertNull(outside.formOwner)
    }

    @Test
    fun `an element leaving the document with the form its form attribute named loses it`() {
        val body = body("<div><form id=x></form><input form=x></div>")
        val input = body.first("input")
        assertSame(body.first("form"), input.formOwner)

        body.removeChild(body.first("div"))

        assertNull(input.formOwner)
    }

    @Test
    fun `setting the form attribute to its value resets the form owner`() {
        val body = body("<div><form id=x></form><input form=x></div>")
        val input = body.first("input")
        body.removeChild(body.first("div"))
        input.setAttribute("form", "x")

        assertNull(input.formOwner)
    }

    @Test
    fun `a moved element takes its form owner from its new document`() {
        val first = body("<form id=f></form><input form=f>")
        val second = body("<form id=f></form>")
        val input = first.first("input")

        second.appendChild(input)

        assertSame(second.first("form"), input.formOwner)
    }

    @Test
    fun `template contents can't take an ancestor of their template`() {
        val body = body("<body><template></template>")
        val contents = body.first("template").templateContent!!

        kotlin.test.assertFailsWith<IllegalArgumentException> { contents.appendChild(body) }
    }

    @Test
    fun `the first element with an ID is found after elements with that ID are added and removed`() {
        val body = body("<input form=a><form id=a></form><p></p>")
        val input = body.first("input")
        val form = body.first("form")
        fun formWithIdA() = TreeNode.createElement("form").also { it.setAttribute("id", "a") }
        assertSame(form, input.formOwner)

        val later = formWithIdA().also { body.appendChild(it) }
        assertSame(form, input.formOwner)

        val earlier = formWithIdA().also { body.insertBefore(it, form) }
        assertSame(earlier, input.formOwner)

        body.removeChild(form)
        assertSame(earlier, input.formOwner)

        body.removeChild(earlier)
        assertSame(later, input.formOwner)

        body.removeChild(later)
        assertNull(input.formOwner)

        val added = formWithIdA().also { body.first("p").appendChild(it) }
        assertSame(added, input.formOwner)
    }

    @Test
    fun `an ID that is first named after several elements have it names the first of them`() {
        val body = body("<form id=a></form><input form=b><form id=a></form><input form=a>")

        assertSame(body.first("form"), body.children.last().formOwner)
    }

    @Test
    fun `many form attributes naming a repeated ID stay fast`() {
        // Each p with ID x resets every input naming x; the first element with that ID is looked up once per change
        val body = body("<input form=x>".repeat(400) + "<p id=x>".repeat(400))

        assertNull(body.first("input").formOwner)
    }

    @Test
    fun `many elements with an ID that a form attribute names are added in linear time`() {
        // The br elements put the p elements far into the list of children
        val body = body("<input form=x>" + "<br>".repeat(4000) + "<p id=x>".repeat(4000))

        assertNull(body.first("input").formOwner)
    }

    @Test
    fun `the first element with an ID is found after a subtree with several is moved`() {
        val form = "<form id=a></form>"
        val body = body("<input form=a><section>$form$form</section>$form<div></div>")
        val input = body.first("input")
        val (first, second, last) = body.descendants().filter { it.localName == "form" }.toList()
        val section = body.first("section")
        assertSame(first, input.formOwner)

        body.first("div").appendChild(section)
        assertSame(last, input.formOwner)

        body.insertBefore(section, input)
        assertSame(first, input.formOwner)

        section.removeChild(first)
        assertSame(second, input.formOwner)

        section.removeChild(second)
        assertSame(last, input.formOwner)
    }

    @Test
    fun `the first of several id attributes is the ID`() {
        val body = body("<form></form><input form=a><input form=b>")
        val form = body.first("form")
        val (a, b) = body.children.filter { it.localName == "input" }

        form.setAttributeNS(null, "p", "id", "a")
        form.setAttribute("id", "b")
        assertSame(form, a.formOwner)
        assertNull(b.formOwner)

        form.removeAttributeNS(null, "id")
        assertNull(a.formOwner)
        assertSame(form, b.formOwner)
    }

    @Test
    fun `an element created with several id attributes is found by the first one left`() {
        val body = body("<input form=a><input form=b>")
        val (a, b) = body.children
        val ids = listOf(Attribute(localName = "id", value = "a"), Attribute(localName = "id", value = "b"))
        val form = TreeNode.createElement("form", attributes = ids)

        body.appendChild(form)
        assertSame(form, a.formOwner)
        assertNull(b.formOwner)

        form.removeAttribute("id")
        assertNull(a.formOwner)
        assertSame(form, b.formOwner)

        body.removeChild(form)
        assertNull(b.formOwner)
    }

    @Test
    fun `many elements with an ID that a form attribute names are moved in linear time`() {
        // Each b end tag moves all the i elements several times
        val formatting = (0 until 90).joinToString("") { "<b a$it>" }
        val body = body("<input form=x>$formatting<p>" + "<i id=x></i>".repeat(5000) + "</b>".repeat(90))

        assertNull(body.first("input").formOwner)
    }

    @Test
    fun `elements with many IDs that form attributes name are moved in a long list in linear time`() {
        // Each b end tag moves the div element with all the p elements, which are between others with the same IDs
        fun each(markup: (String) -> String) = (0 until 2_400).joinToString("") { markup(it.toString(36)) }
        val named = each { "<p id=$it>" }
        val moves = (0 until 88).joinToString("") { "<b a$it>" } + "<div>$named" + "</b>".repeat(88)
        val lines = "<p>".repeat(40_000)
        val body = body(
            "<body>" + each { "<input form=$it>" } + named + "$lines</p><?start name='m'><?end>" +
                "$named$lines</p><template for=m>$moves"
        )

        assertNull(body.first("input").formOwner)
    }

    @Test
    fun `elements added out of tree order before their ID is named are found in tree order`() {
        val body = body("<input form=b><p id=a></p>")
        val form = TreeNode.createElement("form").also { it.setAttribute("id", "a") }
        body.insertBefore(form, body.first("p"))

        val input = TreeNode.createElement("input").also { it.setAttribute("form", "a") }
        body.appendChild(input)

        assertSame(form, input.formOwner)
    }

    @Test
    fun `all elements that name an ID get and lose the form with it`() {
        val body = body("<input form=a><button form=a></button><div></div>")
        val named = listOf(body.first("input"), body.first("button"))
        val form = TreeNode.createElement("form").also { it.setAttribute("id", "a") }

        body.first("div").appendChild(form)
        named.forEach { assertSame(form, it.formOwner) }

        body.first("div").removeChild(form)
        named.forEach { assertNull(it.formOwner) }
    }

    @Test
    fun `an element inserted with the form it names does not hide that others need it`() {
        val body = body("<input form=a><form id=a><input form=a></form>")
        val form = body.first("form")
        val (outside, inside) = body.descendants().filter { it.localName == "input" }.toList()

        body.removeChild(form)
        assertNull(outside.formOwner)
        assertSame(form, inside.formOwner)

        body.appendChild(form)
        assertSame(form, outside.formOwner)
        assertSame(form, inside.formOwner)
    }

    @Test
    fun `an ancestor with the same ID comes first`() {
        val body = body("<input form=a><div id=a><form id=a></form></div>")

        assertNull(body.first("input").formOwner)

        body.first("div").removeAttribute("id")
        assertSame(body.first("form"), body.first("input").formOwner)
    }

    @Test
    fun `the first of several form attributes counts`() {
        val body = body("<form id=a></form><form id=b></form><input>")
        val (a, b) = body.children.filter { it.localName == "form" }
        val input = body.first("input")

        input.setAttributeNS(null, "p", "form", "a")
        input.setAttribute("form", "b")
        assertSame(a, input.formOwner)

        b.setAttribute("id", "c")
        assertSame(a, input.formOwner)
        a.setAttribute("id", "c")
        assertNull(input.formOwner)
    }
}
