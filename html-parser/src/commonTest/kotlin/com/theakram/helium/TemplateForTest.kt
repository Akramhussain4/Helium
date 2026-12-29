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

import com.theakram.helium.tree.Attribute
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Template elements with a for attribute, for declarative out-of-order streaming.
 *
 * Spec: https://html.spec.whatwg.org/multipage/scripting.html#prepare-content-patching
 */
internal class TemplateForTest {

    private fun body(html: String) = HTMLParser().parse(html).findChildElement("html")!!.findChildElement("body")!!

    @Test
    fun `template contents replace a marker processing instruction`() {
        val body = body("<div><?marker name=\"a\"?></div><template for=\"a\"><p>x</p></template>")
        val div = body.findChildElement("div")!!

        assertEquals(listOf("p"), div.children.map { it.localName })
        assertEquals("x", div.children.single().children.single().data)
        assertEquals(listOf("div"), body.children.map { it.localName })
    }

    @Test
    fun `template contents replace the range between start and end processing instructions`() {
        val body = body("<ul><?start name=\"l\"?><li>old</li><?end?></ul><template for=\"l\"><li>new</li></template>")
        val list = body.findChildElement("ul")!!

        assertEquals(listOf("li"), list.children.map { it.localName })
        assertEquals("new", list.children.single().children.single().data)
    }

    @Test
    fun `a range ends at its own end processing instruction and not at a nested one`() {
        val body = body(
            "<div><?start name=\"a\"?>1<?start name=\"b\"?>2<?end?>3<?end?>4</div><template for=\"a\">new</template>"
        )

        assertEquals(listOf("new", "4"), body.findChildElement("div")!!.children.map { it.data })
    }

    @Test
    fun `a range without an end processing instruction goes up to the last sibling`() {
        val body = body("<div>1<?start name=\"a\"?>2<b></b></div><p>3</p><template for=\"a\">new</template>")

        assertEquals(listOf("1", "new"), body.findChildElement("div")!!.children.map { it.data })
        assertEquals(listOf("div", "p"), body.children.map { it.localName })
    }

    @Test
    fun `template without a matching marker is inserted as usual`() {
        val body = body("<div><?marker name=\"a\"?></div><template for=\"b\"><p>x</p></template>")

        assertEquals(listOf("div", "template"), body.children.map { it.localName })
        assertEquals(listOf("p"), body.children[1].templateContent!!.children.map { it.localName })
    }

    @Test
    fun `template in body can patch a marker in head`() {
        val html = HTMLParser().parse("<head><?marker name=\"t\"?></head><body><template for=\"t\"><meta charset=\"x\"></template>")
            .findChildElement("html")!!

        assertEquals(listOf("meta"), html.findChildElement("head")!!.children.map { it.localName })
    }

    // The MathML cases of web-platform-tests' template-for-namespace.html
    @Test
    fun `a marker in a MathML text integration point or annotation-xml is not patched`() {
        val targets = listOf(
            "mi", "mo", "mn", "ms", "mtext", "annotation-xml", "annotation-xml encoding=text/html",
            "annotation-xml encoding=application/xhtml+xml", "annotation-xml encoding=application/mathml-presentation+xml"
        )
        for (target in targets) {
            val body = body("<math><$target><?marker name=\"m\"></${target.substringBefore(' ')}></math><template for=m><a>x</a></template>")
            val host = body.findChildElement("math")!!.children.single()

            assertEquals(listOf(NodeType.PROCESSING_INSTRUCTION), host.children.map { it.type }, target)
            assertEquals("<a>x</a>", body.findChildElement("template")!!.templateContent!!.innerHtml(), target)
        }
    }

    @Test
    fun `the content after a start marker in a MathML text integration point stays`() {
        val body = body("<math><mi><?start name=\"m\">old<?end></mi></math><template for=m>new</template>")

        assertEquals("old", body.findChildElement("math")!!.children.single().children[1].data)
    }

    @Test
    fun `a later marker is not used when the first one is in a MathML text integration point`() {
        val html = "<math><mi><?marker name=\"m\"></mi></math><div><?marker name=\"m\"></div><template for=\"m\">x</template>"

        assertEquals(html, body(html).innerHtml().replace("?>", ">"))
    }

    @Test
    fun `a template in an open annotation-xml does not patch it`() {
        val html = "<math><annotation-xml encoding=\"text/html\"><?marker name=\"m\"><template for=\"m\"><a>x</a></template>" +
            "</annotation-xml></math>"

        assertEquals(html, body(html).innerHtml().replace("?>", ">"))
    }

    @Test
    fun `a marker directly in a fragment for annotation-xml or a MathML text integration point is not patched`() {
        val encoding = Attribute(localName = "encoding", value = "text/html")
        val targets = listOf(
            TreeNode.createElement("mi", Namespaces.MATHML),
            TreeNode.createElement("annotation-xml", Namespaces.MATHML, attributes = listOf(encoding))
        )
        val html = "<?marker name=\"m\"><template for=\"m\"><span>x</span></template>"
        for (target in targets) {
            assertEquals(html, HTMLParser().parseFragment(html, target).innerHtml().replace("?>", ">"), target.localName)
        }
    }

    @Test
    fun `other markers in MathML are patched`() {
        val math = body("<math><mrow><?marker name=\"m\"></mrow></math><template for=m>x</template>").findChildElement("math")!!
        assertEquals("<math><mrow>x</mrow></math>", math.outerHtml())

        // Only the marker's parent matters
        val nested = body("<math><mi><b><?marker name=\"m\"></b></mi></math><template for=m>x</template>")
        assertEquals("<math><mi><b>x</b></mi></math>", nested.findChildElement("math")!!.outerHtml())

        // The marker is in the div element, whatever the fragment's target is
        val fragment = HTMLParser().parseFragment(
            "<div><?marker name=\"m\"></div><template for=m>x</template>",
            TreeNode.createElement("mi", Namespaces.MATHML)
        )
        assertEquals("<div>x</div>", fragment.innerHtml())
    }

    @Test
    fun `a marker in template contents in a MathML text integration point is patched`() {
        val template = "<template><?marker name=\"m\"><template for=m>x</template></template>"

        val math = body("<math><mi>$template</mi></math>").findChildElement("math")!!
        assertEquals("<math><mi><template>x</template></mi></math>", math.outerHtml())

        val fragment = HTMLParser().parseFragment(template, TreeNode.createElement("mi", Namespaces.MATHML))
        assertEquals("<template>x</template>", fragment.innerHtml())
    }

    @Test
    fun `the first of several markers with the same name is patched`() {
        val markers = "<p><i><?marker name='a'></i></p><b><?start name='a'>old</b><?marker name='a'>"
        val patches = "<template for=a>1</template><template for=a>2</template><template for=a>3</template>"

        assertEquals("<p><i>1</i></p><b>2</b>3", body("<body>$markers$patches").innerHtml())
        // Many nodes before them change how the first one is found
        val lines = "<br>".repeat(100)
        assertEquals("$lines<p><i>1</i></p><b>2</b>3", body("<body>$lines$markers$patches").innerHtml())
    }

    @Test
    fun `only markers in the scope are patched`() {
        val lines = "<br>".repeat(100)
        val outside = "<p><?marker name='a'></p>"

        val body = body("<body>$outside$outside<div>$lines<template for=a>x</template></div>")
        assertEquals("$outside$outside<div>$lines<template for=\"a\">x</template></div>", body.innerMarkup())

        val inside = "<p><?marker name='a'></p>"
        val patched = body("<body>$outside$outside<div>$lines$inside<template for=a>x</template></div>")
        assertEquals("$outside$outside<div>$lines<p>x</p></div>", patched.innerMarkup())
    }

    @Test
    fun `a marker that a patch adds can be patched`() {
        val chained = "<template for=a>x<?marker name='a'></template>".repeat(3)

        val body = body("<div><?marker name='a'></div>$chained<template for=a>!</template>")
        assertEquals("<div>xxx!</div>", body.innerHtml())
    }

    @Test
    fun `a marker that a patch removes is not patched again`() {
        val html = "<div><?start name='a'><?marker name='b'><i><?marker name='c'></i><?end></div>" +
            "<template for=a>x</template>"
        val unmatched = "<template for=\"b\">y</template><template for=\"c\">z</template>"

        assertEquals("<div>x</div>$unmatched", body(html + unmatched).innerHtml())
    }

    @Test
    fun `a marker that misnested end tags move is patched where it is now`() {
        // The b end tag moves the p element out of the b element, and what is in it into a new b element
        val body = body("<div><b>1<p>2<?marker name='a'></b><template for=a>x</template></p></div>")
        assertEquals("<div><b>1</b><p><b>2x</b></p></div>", body.innerHtml())
    }

    @Test
    fun `a foster parented marker comes before one in the table`() {
        // The parser creates the marker in the td element first
        val lines = "<br>".repeat(100)
        val table = "<table><tr><td><?marker name='a'></td></tr><b><?marker name='a'></b></table>"
        val body = body("<body>$lines$table<template for=a>1</template><template for=a>2</template>")

        assertEquals("$lines<b>1</b><table><tbody><tr><td>2</td></tr></tbody></table>", body.innerHtml())
    }

    @Test
    fun `only a marker or start processing instruction starts a patch`() {
        val body = body("<div><?end name='a'><?other name='a'><?marker name='a'></div><template for=a>x</template>")

        assertEquals("<div><?end name='a'><?other name='a'>x</div>", body.innerMarkup())
    }

    @Test
    fun `a marker copied into selectedcontent is patched`() {
        val select = "<select><button><selectedcontent></selectedcontent></button>" +
            "<option>1<b><?marker name='a'></b></option><option selected>2<i><?marker name='a'></i></option></select>"
        // The second option replaced the copy of the first one
        assertEquals(
            "<select><button><selectedcontent>2<i>x</i></selectedcontent></button>" +
                "<option>1<b>y</b></option><option selected=\"\">2<i><?marker name='a'></i></option></select>",
            body("<body>$select<template for=a>x</template><template for=a>y</template>").innerMarkup()
        )
    }

    // Serializing a processing instruction ends it with ?>, whatever the input had
    private fun TreeNode.innerMarkup() = innerHtml().replace("?>", ">")

    /** The children as markup, with s: before the names of SVG elements and m: before those of MathML elements. */
    private fun TreeNode.contents(): String = children.joinToString("") { child ->
        val prefix = when (child.namespace) {
            Namespaces.SVG -> "s:"
            Namespaces.MATHML -> "m:"
            else -> ""
        }
        val attributes = child.attributes.joinToString("") { " ${it.name}=${it.value}" }
        when (child.type) {
            NodeType.TEXT -> child.data!!
            NodeType.ELEMENT -> "<$prefix${child.localName}$attributes>${child.contents()}</>"
            else -> "<!${child.data}>"
        }
    }

    /** Patches [html] into an empty [target], a start tag without its brackets, in the element [root]. */
    private fun patch(root: String, target: String, html: String): String {
        val name = target.substringBefore(' ')
        val body = body("<$root><$target><?marker name='m'></$name></$root><template for=m>$html</template><hr>")
        assertEquals(listOf(root, "hr"), body.children.map { it.localName }, html)
        return body.children[0].children.single().contents()
    }

    // The SVG and MathML cases of web-platform-tests' template-for-namespace.html
    @Test
    fun `contents that patch an SVG element are parsed as SVG`() {
        val cases = mapOf(
            "<circle r=1 /><g>x</g>" to "<s:circle r=1></><s:g>x</>",
            "<lineargradient viewbox=1></lineargradient>" to "<s:linearGradient viewBox=1></>",
            "<a xlink:href=#x></a>" to "<s:a xlink:href=#x></>",
            "<![CDATA[<raw>&text</raw>]]>" to "<raw>&text</raw>",
            "long text &amp; more\u0000" to "long text & more\uFFFD",
            "<!--c-->" to "<!c>",
            "<foreignObject><td>x</td><b>y</b></foreignObject>" to "<s:foreignObject>x<b>y</></>",
            "<style><g></g></style>" to "<s:style><s:g></></>",
            "<template><g></g></template>x" to "<s:template><s:g></></>x",
            "<svg></svg><math></math>" to "<s:svg></><s:math></>",
            // What is left open ends at the end of the template
            "<g><circle>" to "<s:g><s:circle></></>",
            "</g></span><g></svg><circle /></g>" to "<s:g><s:circle></></>"
        )
        for ((html, expected) in cases) {
            assertEquals(expected, patch("svg", "g", html), html)
        }
    }

    @Test
    fun `contents that patch a MathML element are parsed as MathML`() {
        val cases = mapOf(
            "<msup><mi>x</mi><mn>2</mn></msup>" to "<m:msup><m:mi>x</><m:mn>2</></>",
            "<![CDATA[a<b]]>" to "a<b",
            "<mi definitionurl=q>a<b>c</b></mi>d" to "<m:mi definitionURL=q>a<b>c</></>d",
            "<annotation-xml><svg><g></g></svg></annotation-xml>" to "<m:annotation-xml><s:svg><s:g></></></>",
            "<mrow></mrow><p>hi</p><mrow></mrow>" to "<m:mrow></>hi<m:mrow></>"
        )
        for ((html, expected) in cases) assertEquals(expected, patch("math", "mrow", html), html)
    }

    @Test
    fun `tags that end foreign content are ignored in contents that patch an SVG element`() {
        val cases = mapOf(
            "<circle/><div>hi</div><circle/>" to "<s:circle></>hi<s:circle></>",
            "<circle/></p><circle/>" to "<s:circle></><s:circle></>",
            "<circle/></br><circle/>" to "<s:circle></><s:circle></>",
            "<g>a<p>b</p>c</g><rect/>" to "<s:g>abc</><s:rect></>",
            "<font></font><font face=serif></font><circle/>" to "<s:font></><s:circle></>",
            "<g><font color=red>hi</font><circle/></g>" to "<s:g>hi<s:circle></></>",
            // They end foreign content up to an integration point
            "<foreignObject><svg><div>hi</div></svg></foreignObject><circle/>" to
                "<s:foreignObject><s:svg></><div>hi</></><s:circle></>",
            // This one is no integration point
            "<foreignObject></foreignObject><g><div>hi" to "<s:foreignObject></><s:g>hi</>"
        )
        for ((html, expected) in cases) assertEquals(expected, patch("svg", "g", html), html)
        assertEquals(
            "<m:mi><s:svg></><p>hi</></><m:mrow></>",
            patch("math", "mrow", "<mi><svg><p>hi</p></svg></mi><mrow></mrow>")
        )
        // An annotation-xml element is an HTML integration point only with an encoding
        assertEquals("<m:annotation-xml>hi</>", patch("math", "mrow", "<annotation-xml><p>hi"))
        assertEquals(
            "<m:annotation-xml encoding=text/html><s:svg></><p>hi</></>",
            patch("math", "mrow", "<annotation-xml encoding=text/html><svg><p>hi")
        )
    }

    @Test
    fun `contents that patch any other element are parsed as HTML`() {
        for (target in listOf("foreignObject", "desc", "title")) {
            assertEquals("<a>x</><circle></>", patch("svg", target, "<a>x</a><circle></circle>"), target)
        }
        assertEquals("<![CDATA[<b]>]]>", patch("div", "p", "<![CDATA[<b]>]]>"))
        // The svg element in an HTML patch ends as usual
        assertEquals("<s:svg></><i>hi</>", patch("div", "p", "<svg><i>hi</i></svg>"))
        // Template contents are HTML wherever the template element is
        val desc = body("<svg><desc><template><?marker name='m'><template for=m><circle></circle></template>")
            .children.single().children.single()
        assertEquals("<circle></>", desc.findChildElement("template")!!.templateContent!!.contents())
        // Without a marker, the template stays
        val unmatched = body("<p></p><template for=m><circle></circle></template>").findChildElement("template")!!
        assertEquals("<circle></>", unmatched.templateContent!!.contents())
    }

    @Test
    fun `contents that patch an SVG element replace a range`() {
        val body = body(
            "<svg><?start name='m'><g></g><?end></svg><template for=m><circle/><div>hi</div><circle/></template>"
        )

        assertEquals("<s:svg><s:circle></>hi<s:circle></></>", body.contents())
    }

    @Test
    fun `a patch of an SVG element in a fragment is parsed as SVG`() {
        val patch = "<?marker name='m'><template for=m><circle></circle><p>x</template>"
        fun parse(html: String, target: TreeNode) = HTMLParser().parseFragment(html, target).contents()

        val svg = "<svg><?marker name='m'></svg><template for=m><circle/></template>"
        assertEquals("<s:svg><s:circle></></>", parse(svg, TreeNode.createElement("div")))
        // Directly in the fragment, the target decides
        assertEquals("<circle></><p>x</>", parse(patch, TreeNode.createElement("div")))
        assertEquals("<circle></><p>x</>", parse(patch, TreeNode.createElement("foreignObject", Namespaces.SVG)))
    }

    @Test
    fun `the insertion mode is in body again after a table or template in a patch of an SVG element`() {
        assertEquals(
            "<s:foreignObject><table></>x</>",
            patch("svg", "g", "<foreignObject><table></table><td>x</foreignObject>")
        )
        assertEquals(
            "<s:foreignObject><template></>x</>",
            patch("svg", "g", "<foreignObject><template></template><td>x</foreignObject>")
        )
    }

    @Test
    fun `the insertion mode is restored after a patch of an SVG element`() {
        val body = body(
            "<table><caption><svg><?marker name='m'></svg></caption><template for=m><circle/><foreignObject><table><tr>" +
                "</template><tr><td>x</table>"
        )

        assertEquals(
            "<table><caption><s:svg><s:circle></><s:foreignObject><table><tbody><tr></></></></></></><tbody><tr><td>x</></></></>",
            body.contents()
        )
    }
}
