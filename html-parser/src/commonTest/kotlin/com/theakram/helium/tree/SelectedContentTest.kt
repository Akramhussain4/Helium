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
package com.theakram.helium.tree

import com.theakram.helium.HTMLParser
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * selectedcontent elements, which reflect the contents of their select element's selected option.
 */
internal class SelectedContentTest {

    private fun body(html: String): TreeNode =
        HTMLParser().parse("<!DOCTYPE html>$html").findChildElement("html")!!.findChildElement("body")!!

    private fun TreeNode.descendants(): Sequence<TreeNode> =
        children.asSequence().flatMap { sequenceOf(it) + it.descendants() }

    private fun TreeNode.first(localName: String): TreeNode = descendants().first { it.localName == localName }

    /** The node's descendants as markup, without attributes. */
    private fun TreeNode.contents(): String = children.joinToString("") { child ->
        when (child.type) {
            NodeType.TEXT -> child.data!!
            NodeType.ELEMENT -> "<${child.localName}>${child.contents()}</${child.localName}>"
            else -> ""
        }
    }

    private fun TreeNode.listOfOptions(): List<TreeNode> = buildList { forEachInListOfOptions { add(it) } }

    private fun option(text: String, selected: Boolean = false): TreeNode =
        TreeNode.createElement("option").apply {
            if (selected) setAttribute("selected", "")
            appendChild(TreeNode.createText(text))
        }

    @Test
    fun `a selectedcontent element gets a copy of the contents of the first option by default`() {
        val body = body("<select><button><selectedcontent></button><option>a<b>b</b><option>c</select>")

        assertEquals("a<b>b</b>", body.first("selectedcontent").contents())
    }

    @Test
    fun `a selectedcontent element reflects the option with a selected attribute`() {
        val body = body("<select><button><selectedcontent></button><option>a<option selected>b<option>c</select>")

        assertEquals("b", body.first("selectedcontent").contents())
    }

    @Test
    fun `the copy is a clone and not the option's own nodes`() {
        val body = body("<select><button><selectedcontent></button><option><span id=x>a</span></select>")
        val original = body.first("option").first("span")
        val copy = body.first("selectedcontent").first("span")

        assertNotSame(original, copy)
        assertEquals("x", copy.getAttribute("id"))
    }

    @Test
    fun `a select with a multiple attribute leaves its selectedcontent elements alone`() {
        val body = body("<select multiple><button><selectedcontent></button><option selected>a</select>")

        assertEquals("", body.first("selectedcontent").contents())
    }

    @Test
    fun `every selectedcontent element of the select is updated`() {
        val body = body(
            "<select><button><selectedcontent></selectedcontent><span><selectedcontent></span></button>" +
                "<option>a</select>"
        )

        val selectedcontents = body.descendants().filter { it.localName == "selectedcontent" }
        assertEquals(listOf("a", "a"), selectedcontents.map { it.contents() }.toList())
    }

    @Test
    fun `a selectedcontent element in an option or in a nested select is disabled`() {
        val select = body("<select><option>a</select>").first("select")
        val inOption = TreeNode.createElement("selectedcontent")
        select.first("option").appendChild(inOption)
        val inner = TreeNode.createElement("select")
        val inNestedSelect = TreeNode.createElement("selectedcontent")
        inner.appendChild(inNestedSelect)
        select.appendChild(inner)

        assertTrue(inOption.selectedcontentDisabled)
        assertTrue(inNestedSelect.selectedcontentDisabled)
        assertEquals("", inOption.contents())
        assertEquals("", inNestedSelect.contents())
    }

    @Test
    fun `inserting a selectedcontent element into a document copies the selected option`() {
        val select = body("<select><option>a<option selected>b</select>").first("select")
        val selectedcontent = TreeNode.createElement("selectedcontent")
        select.insertBefore(selectedcontent, select.firstChild)

        assertFalse(selectedcontent.selectedcontentDisabled)
        assertEquals("b", selectedcontent.contents())
    }

    @Test
    fun `a select that is not connected doesn't update when a selectedcontent element is inserted`() {
        // Post-connection steps run only for connected nodes
        val select = TreeNode.createElement("select")
        select.appendChild(option("a"))
        val selectedcontent = TreeNode.createElement("selectedcontent")
        select.appendChild(selectedcontent)

        assertEquals("", selectedcontent.contents())
    }

    @Test
    fun `selecting another option updates the selectedcontent element`() {
        val body = body("<select><button><selectedcontent></button><option>a<option>b</select>")
        body.first("select").children.last().setAttribute("selected", "")

        assertEquals("b", body.first("selectedcontent").contents())
    }

    @Test
    fun `appending a selected option updates the selectedcontent element`() {
        val body = body("<select><button><selectedcontent></button><option>a</select>")
        body.first("select").appendChild(option("b", selected = true))

        assertEquals("b", body.first("selectedcontent").contents())
    }

    @Test
    fun `removing the selected option copies the next selected one`() {
        val body = body("<select><button><selectedcontent></button><option>a<option selected>b</select>")
        val select = body.first("select")
        select.removeChild(select.children.last())

        assertEquals("a", body.first("selectedcontent").contents())
    }

    @Test
    fun `removing the last option clears the selectedcontent element`() {
        val body = body("<select><button><selectedcontent></button><option>a</select>")
        val select = body.first("select")
        select.removeChild(select.children.last())

        assertEquals("", body.first("selectedcontent").contents())
    }

    @Test
    fun `inserting a selectedcontent element updates the others too`() {
        val body = body("<select><button><selectedcontent></selectedcontent></button><option>a</select>")
        body.first("option").appendChild(TreeNode.createText("b"))
        val existing = body.first("selectedcontent")
        val inserted = TreeNode.createElement("selectedcontent")
        body.first("button").appendChild(inserted)

        assertEquals(listOf("ab", "ab"), listOf(existing, inserted).map { it.contents() })
    }

    @Test
    fun `a selectedcontent element whose contents were changed is updated again`() {
        val body = body("<select><button><selectedcontent></selectedcontent></button><option>a<template><i>b</i></template></select>")
        val selectedcontent = body.first("selectedcontent")
        val changes = listOf<(TreeNode) -> Unit>(
            { it.children[0].data = "c" },
            { it.removeChild(it.children[0]) },
            { it.first("template").setAttribute("id", "d") },
            { it.first("template").templateContent!!.first("i").appendChild(TreeNode.createText("e")) }
        )
        for (change in changes) {
            change(selectedcontent)
            body.first("button").appendChild(TreeNode.createElement("selectedcontent"))
            assertEquals("a<template><i>b</i></template>", selectedcontent.innerHtml())
        }
        for (change in changes) {
            change(body.first("option"))
            body.first("button").appendChild(TreeNode.createElement("selectedcontent"))
            assertEquals(body.first("option").innerHtml(), selectedcontent.innerHtml())
        }
    }

    @Test
    fun `a selectedcontent element that text was added to by the parser is updated again`() {
        val body = body(
            "<select><option>z</option><selectedcontent>y</selectedcontent><selectedcontent></selectedcontent></select>"
        )

        val contents = body.descendants().filter { it.localName == "selectedcontent" }.map { it.innerHtml() }.toList()
        assertEquals(listOf("z", "z"), contents)
    }

    @Test
    fun `an option whose template contents were moved out is copied again`() {
        val body = body(
            "<select><option>a<template>b</template></option><button><selectedcontent></selectedcontent></button></select><p>"
        )
        assertEquals("a<template>b</template>", body.first("selectedcontent").innerHtml())

        body.first("p").appendChild(body.first("option").first("template").templateContent!!)
        body.first("button").appendChild(TreeNode.createElement("selectedcontent"))

        assertEquals("a<template></template>", body.first("selectedcontent").innerHtml())
    }

    @Test
    fun `moving both the selected option and the selectedcontent element within a detached select queues no update`() {
        val select = TreeNode.createElement("select")
        val button = TreeNode.createElement("button")
        button.appendChild(TreeNode.createElement("selectedcontent"))
        button.appendChild(TreeNode.createElement("option").also { it.appendChild(TreeNode.createText("a")) })
        select.appendChild(button)

        select.appendChild(button)

        assertEquals("", select.first("selectedcontent").innerHtml())
    }

    @Test
    fun `inserting an option that loses to a later one updates the selectedcontent element`() {
        val body = body("<select><button><selectedcontent></selectedcontent></button><option>a<option selected>b</select>")
        val options = body.first("select").listOfOptions()
        options[1].appendChild(TreeNode.createText("c"))
        // The inserted option is selected until the selectedness setting algorithm deselects it
        body.first("select").insertBefore(option("d", selected = true), options[0])

        assertEquals("bc", body.first("selectedcontent").contents())
    }

    @Test
    fun `patches that insert a selectedcontent element or an option update every selectedcontent element`() {
        val inserted = body(
            "<select><option selected>A<?marker name='y'></option><button><selectedcontent></selectedcontent>" +
                "<?marker name='x'></button></select><template for=y>new</template>" +
                "<template for=x><selectedcontent></selectedcontent></template>"
        )
        val selectedcontents = inserted.descendants().filter { it.localName == "selectedcontent" }
        assertEquals(listOf("Anew", "Anew"), selectedcontents.map { it.contents() }.toList())

        // The first patch goes to the copy, which the update that the second one starts replaces
        val option = body(
            "<select><button><selectedcontent></selectedcontent></button><?marker name='x'>" +
                "<option selected>B<?marker name='y'></option></select><template for=y>new</template>" +
                "<template for=x><option selected>A</option></template>"
        )
        assertEquals("B", option.first("selectedcontent").contents())
    }

    @Test
    fun `a selectedcontent element is updated again once its select is taken out of an option`() {
        val body = body("<div>")
        val select = TreeNode.createElement("select")
        val selectedcontent = TreeNode.createElement("selectedcontent")
        select.appendChild(selectedcontent)
        select.appendChild(option("a"))
        val outer = TreeNode.createElement("option")
        outer.appendChild(select)
        body.appendChild(outer)
        assertEquals("", selectedcontent.contents())

        outer.removeChild(select)
        select.appendChild(option("b"))
        select.listOfOptions()[1].setAttribute("selected", "")

        assertEquals("b", selectedcontent.contents())
    }

    @Test
    fun `moving the selected option to another tree updates the selectedcontent element after the move`() {
        val body = body(
            "<select><button><selectedcontent></selectedcontent></button><option>a<template></template></option>" +
                "<option selected>b</option></select>"
        )
        val contents = body.first("option").first("template").templateContent!!
        contents.appendChild(body.first("select").listOfOptions()[1])

        assertEquals("a<template><option>b</option></template>", body.first("selectedcontent").innerHtml().replace(" selected=\"\"", ""))
    }

    @Test
    fun `adding a multiple attribute stops updates`() {
        val body = body("<select><button><selectedcontent></button><option>a<option>b</select>")
        val select = body.first("select")
        select.setAttribute("multiple", "")
        select.children.last().setAttribute("selected", "")

        assertEquals("a", body.first("selectedcontent").contents())
    }

    @Test
    fun `the parser updates selectedcontent in template contents when it pops the option`() {
        // The option's insertion steps and the parser's pop run in template contents too, though the post-connection
        // steps don't
        val head = body("<template><select><button><selectedcontent></button><option>a</select></template>")
            .parent!!.findChildElement("head")!!
        val contents = head.findChildElement("template")!!.templateContent!!

        assertEquals("a", contents.first("selectedcontent").contents())
    }

    // From web-platform-tests' selectedcontent-cloned-option-is-not-an-option.tentative.html
    @Test
    fun `an option copied into a selectedcontent element is not in the select's list of options`() {
        val body = body(
            "<select><button><selectedcontent></selectedcontent></button>" +
                "<option>X<span><option>Y</option></span></option></select>"
        )
        val select = body.first("select")
        val copy = body.first("selectedcontent").first("option")

        assertEquals("X<span><option>Y</option></span>", body.first("selectedcontent").contents())
        assertEquals(listOf(select.children.last()), select.listOfOptions())
        assertNull(copy.cachedNearestAncestorSelect)
    }

    @Test
    fun `a selected option copied with the option around it doesn't become the selected option`() {
        val body = body(
            "<select><option>X<span><option selected>Y</option></span></option>" +
                "<button><selectedcontent></selectedcontent></button></select>"
        )

        assertEquals("X<span><option>Y</option></span>", body.first("selectedcontent").contents())
        assertSame(body.first("select").children.first(), body.first("select").firstSelectedOption())
    }

    @Test
    fun `an option written in a selectedcontent element is not the select's`() {
        val body = body("<select><button><selectedcontent><option selected>a</option></selectedcontent></button></select>")

        assertEquals("<option>a</option>", body.first("selectedcontent").contents())
        assertNull(body.first("select").firstSelectedOption())
    }

    @Test
    fun `an option in an optgroup in a selectedcontent element is not the select's`() {
        val body = body("<select><button><selectedcontent></button><option>a</select>")
        val group = TreeNode.createElement("optgroup")
        group.appendChild(option("b", selected = true))
        body.first("selectedcontent").appendChild(group)

        assertEquals("a<optgroup><option>b</option></optgroup>", body.first("selectedcontent").contents())
        assertNull(group.children.single().cachedNearestAncestorSelect)
        assertSame(body.first("select").children.last(), body.first("select").firstSelectedOption())
    }

    @Test
    fun `an option moved out of a selectedcontent element becomes the select's`() {
        val body = body("<select><button><selectedcontent></button><option>a</select>")
        val select = body.first("select")
        val option = option("b", selected = true)
        body.first("selectedcontent").appendChild(option)
        select.appendChild(option)

        assertSame(select, option.cachedNearestAncestorSelect)
        assertSame(option, select.firstSelectedOption())
        assertEquals("b", body.first("selectedcontent").contents())
    }

    @Test
    fun `moving an option into a selectedcontent element before one of its children works`() {
        // Removing the option from the select updates the selectedcontent element, but only once the insertion is
        // done, as the spec's microtask would
        val body = body("<select><button><selectedcontent></button><option>a</option><option>b</option></select>")
        val selectedcontent = body.first("selectedcontent")
        val option = body.first("select").children[1]
        selectedcontent.insertBefore(option, selectedcontent.firstChild)

        assertEquals("b", selectedcontent.contents())
    }

    @Test
    fun `an option parsed into a selectedcontent element leaves the others alone`() {
        val body = body(
            "<select><button><selectedcontent></button><option>o0</option><selectedcontent><option selected>p</select>"
        )
        val selectedcontents = body.descendants().filter { it.localName == "selectedcontent" }

        assertEquals(listOf("o0", "o0<option>p</option>"), selectedcontents.map { it.contents() }.toList())
    }

    @Test
    fun `selecting an option in a selectedcontent element updates nothing`() {
        val body = body("<select><button><selectedcontent></button><option>o0</option><selectedcontent></select>")
        val selectedcontents = body.descendants().filter { it.localName == "selectedcontent" }.toList()
        val option = option("y")
        selectedcontents[1].appendChild(option)
        option.setAttribute("selected", "")

        assertEquals(listOf("o0", "o0<option>y</option>"), selectedcontents.map { it.contents() })
    }

    // From web-platform-tests' selectedcontent-parser-adoption-agency.html
    @Test
    fun `an option that the adoption agency algorithm takes off the stack updates the selectedcontent element`() {
        val body = body("<select><button><selectedcontent></selectedcontent></button><b><option>X<div>Y</b>Z</option></select>")

        // The option's contents at that time, before the div is moved out of it
        assertEquals("X<div>Y</div>", body.first("selectedcontent").contents())
        assertEquals("X", body.first("option").contents())
    }

    @Test
    fun `an option that is not selected updates nothing when it leaves the stack`() {
        // An update would remove "extra"
        val body = body(
            "<select><option>a</option><button><selectedcontent>extra</selectedcontent></button><b><option>X<div>Y</b>Z</select>"
        )

        assertEquals("aextra", body.first("selectedcontent").contents())
    }

    @Test
    fun `cloning deeply nested template contents doesn't recurse`() {
        val html = "<select><button><selectedcontent></button><option>" + "<template>".repeat(20_000) + "x"
        val body = body(html)

        assertEquals("template", body.first("selectedcontent").children.single().localName)
    }

    @Test
    fun `cloning copies attributes and descendants and template contents`() {
        val body = body("<div id=a>x<template><p>t</p></template><!--c--></div>")
        val copy = body.first("div").cloneNode(subtree = true)

        assertEquals("a", copy.getAttribute("id"))
        assertEquals(body.first("div").toTreeString(), copy.toTreeString())
        assertNotSame(body.first("template").templateContent, copy.first("template").templateContent)
    }

    @Test
    fun `cloning without the subtree copies only the node`() {
        val copy = body("<div id=a>x</div>").first("div").cloneNode(subtree = false)

        assertEquals("a", copy.getAttribute("id"))
        assertTrue(copy.children.isEmpty())
    }

    // Based on web-platform-tests' selectedcontent-omits-scripts-frames-and-plugins.html
    @Test
    fun `scripts and frames and plugins are not copied`() {
        val body = body(
            "<select><button><selectedcontent></selectedcontent></button><option selected><span>one</span>" +
                "<iframe></iframe><embed><object><i>x</i></object><script>s</script><svg><script></script><g></g></svg>" +
                "<div><object><b>y</b></object>z</div></option></select>"
        )
        assertEquals("<span>one</span><svg><g></g></svg><div>z</div>", body.first("selectedcontent").contents())
    }

    @Test
    fun `a frame is not copied when its option is selected`() {
        val body = body("<select><button><selectedcontent></button><option>a<option><span>b</span></select>")
        val option = body.first("select").children.last()
        option.appendChild(TreeNode.createElement("frame"))
        option.setAttribute("selected", "")

        assertEquals("<span>b</span>", body.first("selectedcontent").contents())
    }

    @Test
    fun `elements in other namespaces with the names of those left out are copied`() {
        val body = body(
            "<select><button><selectedcontent></button><option><svg><iframe></iframe><object></object></svg>" +
                "<math><script></script></math></select>"
        )
        assertEquals("<svg><iframe></iframe><object></object></svg><math><script></script></math>",
            body.first("selectedcontent").contents())
    }

    @Test
    fun `nothing is left out of template contents`() {
        // The template element's cloning steps clone its contents without leaving anything out
        val body = body(
            "<select><button><selectedcontent></button><option><div><template><script>s</script><p><object></object>" +
                "</p><template><embed></template></template></div></select>"
        )
        val copied = body.first("selectedcontent").first("template").templateContent!!
        assertEquals("<script>s</script><p><object></object></p><template></template>", copied.contents())
        assertEquals("<embed></embed>", copied.first("template").templateContent!!.contents())
    }

    /** The select element that a selectedcontent element reflects, found from its ancestors as the spec does. */
    private fun TreeNode.reflectedSelect(): TreeNode? {
        var select: TreeNode? = null
        var ancestor = parent
        while (ancestor != null) {
            if (ancestor.isHtmlElement("select")) {
                if (select != null) return null
                select = ancestor
            } else if (ancestor.isHtmlElement("option") || ancestor.isHtmlElement("selectedcontent")) {
                return null
            }
            ancestor = ancestor.parent
        }
        return select
    }

    @Test
    fun `selectedcontent elements reflect the selected option through random changes`() {
        val random = Random(7)
        repeat(300) { round ->
            val body = body("<select><button><selectedcontent></button><option>o0</select><select></select>")
            var counter = 0
            fun elements(localName: String) = body.descendants().filter { it.isHtmlElement(localName) }.toList()
            repeat(40) { step ->
                val selects = elements("select")
                val options = elements("option")
                when (random.nextInt(11)) {
                    0, 1 -> {
                        val containers = selects + elements("optgroup") + elements("button")
                        val parent = containers.random(random)
                        val option = TreeNode.createElement("option")
                        if (random.nextInt(4) == 0) option.setAttribute("selected", "")
                        if (random.nextInt(5) == 0) option.setAttribute("disabled", "")
                        option.appendChild(TreeNode.createText("o${++counter}"))
                        parent.insertBefore(option, parent.children.randomOrNull(random))
                    }

                    2 -> options.randomOrNull(random)?.let { it.parent!!.removeChild(it) }
                    3 -> options.randomOrNull(random)?.setAttribute("selected", "")
                    4 -> (options + elements("optgroup")).randomOrNull(random)?.setAttribute("disabled", "")
                    5 -> selects.random(random).let { it.appendChild(TreeNode.createElement("optgroup")) }
                    6 -> {
                        // Not into an option: changing an option's children doesn't update selectedcontent
                        val parent = (selects + elements("button")).random(random)
                        val selectedcontent = TreeNode.createElement("selectedcontent")
                        parent.insertBefore(selectedcontent, parent.children.randomOrNull(random))
                    }

                    7 -> selects.random(random).setAttribute("size", "${random.nextInt(3)}")
                    8 -> options.randomOrNull(random)?.let { option ->
                        val parent = (selects + elements("optgroup")).random(random)
                        if (!option.isHostIncludingInclusiveAncestorOf(parent)) {
                            parent.insertBefore(option, parent.children.randomOrNull(random))
                        }
                    }

                    9 -> selects.random(random).let { select ->
                        val button = TreeNode.createElement("button")
                        select.insertBefore(button, select.firstChild)
                    }

                    10 -> elements("selectedcontent").randomOrNull(random)?.let { selectedcontent ->
                        val parent = (selects + elements("button")).random(random)
                        parent.insertBefore(selectedcontent, parent.children.randomOrNull(random))
                    }
                }

                val where = "round $round step $step"
                for (select in elements("select")) {
                    val selected = select.listOfOptions().filter { it.selectedness }
                    assertTrue(selected.size <= 1, "$where: ${selected.size} selected")
                    assertEquals(selected.firstOrNull(), select.firstSelectedOption(), where)
                }
                for (selectedcontent in elements("selectedcontent")) {
                    val select = selectedcontent.reflectedSelect() ?: continue
                    assertFalse(selectedcontent.selectedcontentDisabled, where)
                    val expected = select.firstSelectedOption()?.contents().orEmpty()
                    assertEquals(expected, selectedcontent.contents(), where)
                }
            }
        }
    }
}
