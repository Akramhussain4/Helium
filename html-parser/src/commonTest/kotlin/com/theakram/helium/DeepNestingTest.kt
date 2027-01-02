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

package com.theakram.helium

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Deeply nested markup, which the parser must handle without recursing and in time proportional to its length: each of
 * the [DEPTH] deep inputs takes minutes if inserting an element, looking for one in scope or handling an end tag goes
 * through the whole stack of open elements.
 */
internal class DeepNestingTest {

    private fun firstChildOf(node: TreeNode): TreeNode? = (node.templateContent ?: node).children.firstOrNull()

    private fun depthOf(node: TreeNode): Int = generateSequence(firstChildOf(node), ::firstChildOf).count()

    private fun deepestFirstChild(node: TreeNode): TreeNode = generateSequence(node, ::firstChildOf).last()

    private fun body(html: String): TreeNode =
        HTMLParser().parse(html).findChildElement("html")!!.findChildElement("body")!!

    @Test
    fun `nested block elements parse in linear time`() = assertEquals(DEPTH, depthOf(body("<div>".repeat(DEPTH))))

    @Test
    fun `nested formatting elements parse in linear time`() = assertEquals(DEPTH, depthOf(body("<b>".repeat(DEPTH))))

    @Test
    fun `nested foreign elements parse in linear time`() =
        assertEquals(DEPTH + 1, depthOf(body("<svg>" + "<g>".repeat(DEPTH))))

    @Test
    fun `nested form controls parse in linear time`() {
        for (name in listOf("fieldset", "object")) {
            val body = body("<$name>".repeat(DEPTH))
            assertEquals(DEPTH, depthOf(body))
            assertNull(deepestFirstChild(body).formOwner)
        }
    }

    @Test
    fun `form controls nested in a form parse in linear time`() {
        val body = body("<form>" + "<fieldset>".repeat(DEPTH))
        assertSame(body.children.single(), deepestFirstChild(body).formOwner)
    }

    @Test
    fun `form controls nested in a table whose form is empty parse in linear time`() {
        val body = body("<table><form><tr><td>" + "<fieldset>".repeat(DEPTH))
        val form = body.descendants().first { it.localName == "form" }
        val fieldsets = body.descendants().filter { it.localName == "fieldset" }.toList()
        assertEquals(DEPTH, fieldsets.size)
        assertTrue(fieldsets.all { it.formOwner === form })
    }

    @Test
    fun `form controls at every level of a deep tree parse in linear time`() {
        // The form's end tag leaves it open, so that the inputs after it look for their form owner in the tree
        val body = body("<form><div></form>" + "<div>".repeat(DEPTH) + "<input></div>".repeat(DEPTH))
        val inputs = body.descendants().filter { it.localName == "input" }.toList()
        assertEquals(DEPTH, inputs.size)
        assertTrue(inputs.all { it.formOwner === body.children.single() })
    }

    @Test
    fun `form controls outside their form in many nested forms parse in linear time`() {
        val forms = "<form><div></form>".repeat(DEPTH)
        for (lastForm in listOf("<table><form><tr><td>", "<div><form>x</div>")) {
            val body = body(forms + lastForm + "<input>".repeat(DEPTH))
            val form = body.descendants().last { it.localName == "form" }
            val inputs = body.descendants().filter { it.localName == "input" }.toList()
            assertEquals(DEPTH, inputs.size)
            assertTrue(inputs.all { it.formOwner === form })
        }
    }

    @Test
    fun `nested elements with IDs parse in linear time`() {
        // The form attribute makes the parser keep track of the IDs
        val body = body("<input form=a><form id=a>" + (0 until DEPTH).joinToString("") { "<div id=$it>" })
        assertSame(body.children.last(), body.children.first().formOwner)
        assertEquals("${DEPTH - 1}", deepestFirstChild(body.children.last()).getAttribute("id"))
    }

    @Test
    fun `nested elements with the same ID parse in linear time`() {
        val body = body("<input form=a><form id=a>" + "<div id=a>".repeat(DEPTH))
        assertEquals(DEPTH, depthOf(body.children.last()))
        assertSame(body.children.last(), body.children.first().formOwner)
    }

    @Test
    fun `elements with the same ID at every level of a deep tree parse in linear time`() {
        val body = body("<input form=a>" + "<div>".repeat(DEPTH) + "<form id=a></form></div>".repeat(DEPTH))
        val forms = body.descendants().filter { it.localName == "form" }.toList()
        assertEquals(DEPTH, forms.size)
        // The first in tree order is the deepest
        assertSame(forms.first(), body.children.first().formOwner)
        assertSame(forms.first(), deepestFirstChild(body.children.last()))
    }

    @Test
    fun `options deep in a tree parse in linear time`() {
        val body = body("<div>".repeat(DEPTH) + "<option></option>".repeat(DEPTH))
        assertEquals(DEPTH, body.descendants().count { it.localName == "option" })
    }

    @Test
    fun `options deep in a select parse in linear time`() {
        val body = body("<select>" + "<div>".repeat(DEPTH) + "<option></option>".repeat(DEPTH))
        val options = body.descendants().filter { it.localName == "option" }.toList()
        assertEquals(DEPTH, options.size)
        assertSame(options.first(), options.single { it.selectedness })
    }

    @Test
    fun `selected options at every level of a deep select parse in linear time`() {
        val body = body("<select>" + "<div>".repeat(DEPTH) + "<option selected></option></div>".repeat(DEPTH))
        val options = body.descendants().filter { it.localName == "option" }.toList()
        assertEquals(DEPTH, options.size)
        assertSame(options.last(), options.single { it.selectedness })
    }

    @Test
    fun `options deep in a disabled optgroup parse in linear time`() {
        val body = body("<select><optgroup disabled>" + "<div>".repeat(DEPTH) + "<option></option>".repeat(DEPTH))
        val options = body.descendants().filter { it.localName == "option" }.toList()
        assertEquals(DEPTH, options.size)
        assertTrue(options.none { it.selectedness })
    }

    @Test
    fun `nested templates parse in linear time`() =
        assertEquals(DEPTH, depthOf(body("<body>" + "<template>".repeat(DEPTH))))

    @Test
    fun `end tags without an open element are ignored in linear time`() {
        val parser = HTMLParser()
        parser.parse("<!doctype html><body>" + "<span>".repeat(DEPTH) + "</x>".repeat(DEPTH))
        // One for each end tag, and one for the elements still open at the end of the file
        assertEquals(DEPTH + 1, parser.errors.size)
    }

    @Test
    fun `a template with a for attribute searches a deep tree without a marker in linear time`() {
        val body = body("<body>" + "<div>".repeat(PATCHING_DEPTH) + "</div>".repeat(PATCHING_DEPTH) + "<template for=x>y</template>")
        assertEquals(PATCHING_DEPTH, depthOf(body))
        assertEquals(listOf("div", "template"), body.children.map { it.localName })
    }

    @Test
    fun `a template with a for attribute patches a marker deep in the tree in linear time`() {
        val body = body(
            "<body>" + "<div>".repeat(PATCHING_DEPTH) + "<?start name=\"x\"?>old<b></b><?end?>" + "</div>".repeat(PATCHING_DEPTH) +
                "<template for=x>new</template>"
        )
        assertEquals(listOf("div"), body.children.map { it.localName })
        // The text is one level below the deepest div
        assertEquals(PATCHING_DEPTH + 1, depthOf(body))
        assertEquals("new", deepestFirstChild(body).data)
    }

    @Test
    fun `a template with a for attribute patches a marker deep in template contents in linear time`() {
        val body = body(
            "<body><template>" + "<div>".repeat(PATCHING_DEPTH) + "<?marker name=\"x\"?>" + "</div>".repeat(PATCHING_DEPTH) +
                "<template for=x>new</template></template>"
        )
        assertEquals(listOf("div"), body.children.single().templateContent!!.children.map { it.localName })
        // The template, the divs and the text
        assertEquals(PATCHING_DEPTH + 2, depthOf(body))
        assertEquals("new", deepestFirstChild(body).data)
    }

    @Test
    fun `deep trees convert to a tree string without overflowing the stack`() {
        // The indentation makes the string's length quadratic in the depth
        val depth = 5_000
        val lines = body("<div>".repeat(depth) + "x").toTreeString().lines()
        assertEquals(depth + 2, lines.size)
        assertEquals("| " + "  ".repeat(depth + 1) + "\"x\"", lines.last())
    }

    @Test
    fun `a new template can not be inserted into its own contents`() {
        val template = TreeNode.createElement("template")
        assertFailsWith<IllegalArgumentException> { template.templateContent!!.appendChild(template) }
        assertFailsWith<IllegalArgumentException> { template.appendChild(template) }
    }

    @Test
    fun `a template can be inserted into contents that another template has taken over`() {
        val template = TreeNode.createElement("template")
        val contents = template.templateContent!!
        TreeNode.createElement("template").templateContent = contents
        contents.appendChild(template)
        assertEquals(listOf(template), contents.children)
    }

    private companion object {
        const val DEPTH = 50_000

        // Deep enough that a recursive search for markers overflows the stack, or takes minutes if the stack is large
        const val PATCHING_DEPTH = 200_000
    }
}
