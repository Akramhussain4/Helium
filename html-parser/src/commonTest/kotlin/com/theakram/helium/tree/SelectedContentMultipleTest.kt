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
import com.theakram.helium.ParserLimitExceededException
import com.theakram.helium.ParserLimits
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * selectedcontent elements of a select element with a multiple attribute, which have a copy of each of its options.
 *
 * Many are from web-platform-tests, html/semantics/forms/the-select-element/customizable-select-multiple-popup.
 */
internal class SelectedContentMultipleTest {

    private fun body(html: String): TreeNode =
        HTMLParser().parse("<!DOCTYPE html><body>$html").findChildElement("html")!!.findChildElement("body")!!

    private fun TreeNode.descendants(): Sequence<TreeNode> =
        children.asSequence().flatMap { sequenceOf(it) + it.descendants() }

    private fun TreeNode.all(localName: String): List<TreeNode> =
        descendants().filter { it.localName == localName }.toList()

    private fun TreeNode.first(localName: String): TreeNode = all(localName).first()

    /** The children as markup without attributes, with a star after the name of each selected option. */
    private fun TreeNode.contents(): String = children.joinToString("") { child ->
        when (child.type) {
            NodeType.TEXT -> child.data!!
            NodeType.ELEMENT -> {
                val star = if (child.isHtmlElement("option") && child.selectedness) "*" else ""
                "<${child.localName}$star>${child.contents()}</${child.localName}>"
            }

            else -> ""
        }
    }

    /** The text of each copy in every selectedcontent element, with a star after that of a selected one. */
    private fun TreeNode.copies(): String = all("selectedcontent").joinToString(" | ") { it.copiesInIt() }

    private fun TreeNode.copiesInIt(): String = children.joinToString(" ") { child ->
        assertTrue(child.isHtmlElement("option"))
        child.children.joinToString("") { it.data!! } + if (child.selectedness) "*" else ""
    }

    private fun option(text: String, selected: Boolean = false): TreeNode =
        TreeNode.createElement("option").apply {
            if (selected) setAttribute("selected", "")
            appendChild(TreeNode.createText(text))
        }

    private fun selectWithTwoOptions(): TreeNode = body(
        "<select multiple><button><selectedcontent></selectedcontent></button><option selected>One</option>" +
            "<option>Two</option></select>"
    ).first("select")

    @Test
    fun `every option is copied whether it is selected or not`() {
        val body = body(
            "<select multiple><option selected id=a>One</option><button><selectedcontent></selectedcontent></button>" +
                "<option class=b>T<b>w</b>o</option></select>"
        )
        val selectedcontent = body.first("selectedcontent")

        assertEquals("<option*>One</option><option>T<b>w</b>o</option>", selectedcontent.contents())
        assertEquals("a", selectedcontent.children[0].getAttribute("id"))
        assertEquals("b", selectedcontent.children[1].getAttribute("class"))
        assertNotSame(body.first("select").children[0], selectedcontent.children[0])
    }

    @Test
    fun `options are copied from the list of options only`() {
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><optgroup><option>a</option>" +
                "</optgroup><datalist><option>b</option></datalist><div><option selected>c</option></div></select>"
        )

        assertEquals("a c*", body.copies())
    }

    @Test
    fun `the copies replace what the selectedcontent element had`() {
        val body = body(
            "<select multiple><button><selectedcontent>x<selectedcontent>y</selectedcontent></selectedcontent>" +
                "<selectedcontent>z</selectedcontent></button><option>a</option></select>"
        )

        assertEquals("a | a", body.copies())
    }

    @Test
    fun `a selectedcontent element is emptied if there are no options`() {
        assertEquals("", body("<select multiple><selectedcontent>x</selectedcontent></select>").copies())
    }

    @Test
    fun `scripts and frames are left out of the copies`() {
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><option>a<script>b</script>" +
                "<i><object></object>c</i></option></select>"
        )

        assertEquals("<option>a<i>c</i></option>", body.first("selectedcontent").contents())
    }

    @Test
    fun `a select that is still open at the end of the input is copied`() {
        val html = "<select multiple><button><selectedcontent></selectedcontent></button><option selected>a<option>b"

        assertEquals("a* b", body(html).copies())
    }

    @Test
    fun `a select in template contents or a fragment is copied`() {
        val select = "<select multiple><button><selectedcontent></selectedcontent></button><option selected>a</select>"

        assertEquals("a*", body("<template>$select</template>").first("template").templateContent!!.copies())
        assertEquals("a*", HTMLParser().parseFragment(select, TreeNode.createElement("div")).copies())
    }

    @Test
    fun `long text in an option is copied whole`() {
        val text = "long text &amp; more ".repeat(10)
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><option>$text<option>$text</select>"
        )
        val expected = text.replace("&amp;", "&")

        assertEquals("$expected $expected", body.copies())
    }

    @Test
    fun `a change of selectedness only changes that of the copies`() {
        val select = selectWithTwoOptions()
        val copies = select.first("selectedcontent").children.toList()
        val (first, second) = select.children.filter { it.localName == "option" }

        second.setAttribute("selected", "")
        first.removeAttribute("selected")

        assertEquals("One Two*", select.copies())
        val after = select.first("selectedcontent").children
        assertSame(copies[0], after[0])
        assertSame(copies[1], after[1])
        // The copies keep the attributes they were copied with
        assertEquals("", after[0].getAttribute("selected"))
        assertNull(after[1].getAttribute("selected"))
    }

    @Test
    fun `inserting and removing options updates the copies`() {
        val select = selectWithTwoOptions()

        select.appendChild(option("Three", selected = true))
        assertEquals("One* Two Three*", select.copies())

        select.insertBefore(option("Zero"), select.children.first())
        assertEquals("Zero One* Two Three*", select.copies())

        select.removeChild(select.children.last { it.localName == "option" })
        assertEquals("Zero One* Two", select.copies())

        // Moves it to the end
        select.appendChild(select.children.first())
        assertEquals("One* Two Zero", select.copies())
    }

    @Test
    fun `a change in an option is copied with the next change of the options`() {
        val select = selectWithTwoOptions()
        val first = select.children.first { it.localName == "option" }
        first.children.single().data = "Changed"
        assertEquals("One* Two", select.copies())

        select.appendChild(option("Three"))

        assertEquals("Changed* Two Three", select.copies())
    }

    @Test
    fun `a copy that was changed is replaced with the next change of the options`() {
        val select = selectWithTwoOptions()
        val selectedcontent = select.first("selectedcontent")
        selectedcontent.children[1].children.single().data = "x"
        selectedcontent.appendChild(TreeNode.createText("y"))

        select.appendChild(option("Three"))

        assertEquals("One* Two Three", select.copies())
    }

    @Test
    fun `inserting a selectedcontent element copies the options into all of them`() {
        val select = selectWithTwoOptions()
        select.children.first { it.localName == "option" }.children.single().data = "Changed"

        select.appendChild(TreeNode.createElement("selectedcontent"))

        assertEquals("Changed* Two | Changed* Two", select.copies())
    }

    @Test
    fun `adding a multiple attribute copies the options and removing it copies the contents of the selected one`() {
        val body = body(
            "<select><button><selectedcontent></selectedcontent></button><option>a</option>" +
                "<option selected>b</option></select>"
        )
        val select = body.first("select")
        assertEquals("b", body.first("selectedcontent").contents())

        select.setAttribute("multiple", "")
        assertEquals("a b*", body.copies())

        select.children.first { it.localName == "option" }.setAttribute("selected", "")
        assertEquals("a* b*", body.copies())

        select.removeAttribute("multiple")
        assertEquals("a", body.first("selectedcontent").contents())
    }

    @Test
    fun `the parser updates the copies once it has parsed the text of an option inserted into a closed select`() {
        // The option is inserted before its text is
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><option>a</option>" +
                "<?marker name='x'></select><template for=x><option selected>new text</option></template>"
        )

        assertEquals("a new text*", body.copies())
    }

    @Test
    fun `the parser updates the copies after it removed options from a closed select`() {
        val select = "<select multiple><button><selectedcontent></selectedcontent></button><option>a</option>" +
            "<?start name='x'><option>b</option><?end></select><template for=x></template>"

        assertEquals("a", body(select).copies())
        assertEquals("a", body("<template>$select</template>").first("template").templateContent!!.copies())
        assertEquals("a", HTMLParser().parseFragment(select, TreeNode.createElement("div")).copies())
    }

    @Test
    fun `changes after parsing update the copies at once`() {
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><?marker name='x'></select>" +
                "<template for=x><option>a</option></template>"
        )
        body.first("select").appendChild(option("b"))

        assertEquals("a b", body.copies())
    }

    @Test
    fun `copies that would stay the same are kept when options are added and removed`() {
        val select = selectWithTwoOptions()
        val selectedcontent = select.first("selectedcontent")
        val (one, two) = selectedcontent.children.toList()

        select.appendChild(option("Four"))
        val four = selectedcontent.children[2]
        select.insertBefore(option("Three"), select.children.last())
        assertEquals("One* Two Three Four", select.copies())
        select.removeChild(select.children.first { it.localName == "option" })
        assertEquals("Two Three Four", select.copies())

        assertNull(one.parent)
        assertSame(two, selectedcontent.children[0])
        assertSame(four, selectedcontent.children[2])
    }

    @Test
    fun `a selectedcontent element that comes back has the selectedness that changed meanwhile`() {
        val select = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><selectedcontent></selectedcontent>" +
                "<option selected>A</option><option selected>B</option></select>"
        ).first("select")
        val button = select.first("button")
        val selectedcontent = button.children.single()

        button.removeChild(selectedcontent)
        select.removeAttribute("multiple")
        select.setAttribute("multiple", "")
        button.appendChild(selectedcontent)

        assertEquals("A* B | A* B", select.copies())
    }

    @Test
    fun `an option that comes back has the selectedness that changed meanwhile`() {
        val body = body(
            "<select multiple><button><selectedcontent></selectedcontent></button><option selected>A</option></select>" +
                "<select><option selected>B</option></select>"
        )
        val (multiple, single) = body.children
        val button = multiple.first("button")
        val selectedcontent = button.children.single()
        val option = multiple.children.last()

        button.removeChild(selectedcontent)
        // B is later, so A is deselected
        single.insertBefore(option, single.children.single())
        multiple.appendChild(option)
        button.appendChild(selectedcontent)

        assertEquals("A", body.copies())
    }

    @Test
    fun `a selectedcontent element moved to another select has copies of its options`() {
        val body = body(
            "<select multiple><selectedcontent></selectedcontent><option>a</option></select>" +
                "<select multiple><option>b</option></select>"
        )
        body.children[1].appendChild(body.first("selectedcontent"))

        assertEquals("b", body.copies())
    }

    @Test
    fun `removing an option from a select that is not in a document updates the copies`() {
        val select = selectWithTwoOptions()
        select.parent!!.removeChild(select)

        select.removeChild(select.children.last())

        assertEquals("One*", select.copies())
    }

    @Test
    fun `the depth limit applies to the copies`() {
        // The div elements make the copy deeper than the option
        val html = "<!doctype html><select multiple><div><div><selectedcontent></selectedcontent></div></div>" +
            "<option><b><i>x"

        HTMLParser(ParserLimits(maxDepth = 9)).parse(html)
        assertFailsWith<ParserLimitExceededException> { HTMLParser(ParserLimits(maxDepth = 8)).parse(html) }
    }
}
