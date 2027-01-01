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

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * web-platform-tests dom/nodes/querySelector-mixed-case.html
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 *
 * The page has a single subtest, which queries the same tree outside and then inside the document.
 */
internal class WptDomMixedCaseTest {

    private val expectedMatches = listOf(
        "[viewBox]" to listOf("html1", "html2", "svg1", "svg5"),
        "[viewbox]" to listOf("html1", "html2"),
        "[VIEWBOX]" to listOf("html1", "html2"),
        "[mathVariant]" to listOf("html2", "math1"),
        "[mathvariant]" to listOf("html2"),
        "[dataIndex]" to listOf("html1", "svg1"),
        "[dataindex]" to listOf("html1"),
        "[testIndex]" to listOf("html3", "math2", "svg5"),
        "[TestIndex]" to listOf("html3"),
        "[testindex]" to listOf("html3"),
        "[mixedCase]" to listOf("html3", "svg2"),
        "[MixedCase]" to listOf("html3"),
        "[mixedcase]" to listOf("html3"),
        "[testAttr]" to listOf("html1", "svg1"),
        "[viewBox^=\"svg\"]" to listOf("svg1"),
        "[dataIndex=\"0\"]" to listOf("html1"),
        "[innerAttr]" to listOf("svg3"),
        "[displayStyle]" to listOf("math1"),
        "[displaystyle]" to emptyList(),
        "[testAttr=\"alpha\" s]" to listOf("html1"),
        "[testAttr=\"ALPHA\" i]" to listOf("html1"),
        "[ForeignHTML]" to listOf("html4"),
        "[foreignhtml]" to listOf("html4"),
        "[DataType]" to listOf("html4", "html6"),
        "[datatype]" to listOf("html4", "html6"),
        "[CaseSensitive]" to listOf("svg6", "svg8"),
        "[casesensitive]" to emptyList(),
        "[NestedCase]" to listOf("html5"),
        "[nestedcase]" to listOf("html5"),
        "[ReEnteredSVG]" to listOf("svg7"),
        "[reenteredsvg]" to emptyList(),
        "[DeepestAttr]" to listOf("svg8"),
        "[deepestattr]" to emptyList(),
        "[foreignAttr]" to listOf("foreign1"),
        "[foreignattr]" to emptyList(),
        "[InnerHTML]" to listOf("html6"),
        "[innerhtml]" to listOf("html6"),
        "[DeepSVG]" to listOf("svg6"),
        "[deepsvg]" to emptyList(),
        "[SecondForeign]" to listOf("foreign2"),
        "[secondforeign]" to emptyList()
    )

    @Test
    fun `mixed-case attributes in a tree of HTML SVG and MathML`() = runCases(expectedCount = 2 * 41) {
        val page = parsePage("<!DOCTYPE html><body><div id=\"test-container\"></div></body>")
        val container = page.byId("test-container")
        val tree = buildTestTree()
        checkMatches("Disconnected tree", tree)
        container.appendChild(tree)
        checkMatches("Tree in the document", container)
    }

    private fun WptCases.checkMatches(type: String, root: TreeNode) {
        for ((selector, ids) in expectedMatches) {
            case("$type: $selector") {
                assertEquals(ids, root.querySelectorAll(selector).ids().sorted())
            }
        }
    }

    private fun element(localName: String, id: String, namespace: String? = Namespaces.HTML): TreeNode =
        TreeNode.createElement(localName, namespace).also { it.setAttribute("id", id) }

    private fun TreeNode.append(vararg nodes: TreeNode) = nodes.forEach { appendChild(it) }

    private fun buildTestTree(): TreeNode {
        val html1 = element("div", "html1")
        val svg1 = element("svg", "svg1", Namespaces.SVG)
        val svg2 = element("g", "svg2", Namespaces.SVG)
        val svg3 = element("circle", "svg3", Namespaces.SVG)
        val html2 = element("div", "html2")
        val math1 = element("math", "math1", Namespaces.MATHML)
        val math2 = element("mi", "math2", Namespaces.MATHML)
        val svg4 = element("svg", "svg4", Namespaces.SVG)
        val svg5 = element("rect", "svg5", Namespaces.SVG)
        val html3 = element("div", "html3")
        val foreign1 = element("foreignObject", "foreign1", Namespaces.SVG)
        val html4 = element("div", "html4")
        val html5 = element("span", "html5")
        val svg6 = element("svg", "svg6", Namespaces.SVG)
        val foreign2 = element("foreignObject", "foreign2", Namespaces.SVG)
        val html6 = element("div", "html6")
        val svg7 = element("svg", "svg7", Namespaces.SVG)
        val svg8 = element("circle", "svg8", Namespaces.SVG)

        svg2.append(svg3)
        html4.append(html5)
        foreign1.append(html4)
        svg1.append(svg2, foreign1)
        math1.append(math2)
        svg7.append(svg8)
        html6.append(svg7)
        foreign2.append(html6)
        svg6.append(foreign2)
        html2.append(math1, svg6)
        html1.append(svg1, html2)
        svg4.append(svg5)

        val wrapper = TreeNode.createElement("div")
        wrapper.append(html1, svg4, html3)

        html1.setAttribute("viewBox", "html-val")
        html1.setAttribute("dataIndex", "0")
        html1.setAttribute("testAttr", "alpha")

        svg1.setAttribute("viewBox", "svg-val")
        svg1.setAttribute("dataIndex", "1")
        svg1.setAttribute("testAttr", "beta")

        svg2.setAttribute("mixedCase", "foo")
        svg2.setAttribute("dataValue", "first")

        svg3.setAttribute("innerAttr", "found")

        html2.setAttribute("viewBox", "nested")
        html2.setAttribute("mathVariant", "bold")

        math1.setAttribute("mathVariant", "italic")
        math1.setAttribute("displayStyle", "true")

        math2.setAttribute("testIndex", "5")
        math2.setAttribute("dataValue", "second")

        svg5.setAttribute("viewBox", "rect-val")
        svg5.setAttribute("testIndex", "10")

        html3.setAttribute("MixedCase", "bar")
        html3.setAttribute("TestIndex", "20")

        foreign1.setAttribute("foreignAttr", "foreign-val")

        html4.setAttribute("ForeignHTML", "inside-foreign")
        html4.setAttribute("DataType", "html-in-svg")

        html5.setAttribute("NestedCase", "span-val")

        svg6.setAttribute("DeepSVG", "middle-svg")
        svg6.setAttribute("CaseSensitive", "nested")

        foreign2.setAttribute("SecondForeign", "deep-foreign")

        html6.setAttribute("InnerHTML", "deep-html")
        html6.setAttribute("DataType", "nested")

        svg7.setAttribute("ReEnteredSVG", "back-to-svg")

        svg8.setAttribute("DeepestAttr", "circle-val")
        svg8.setAttribute("CaseSensitive", "deepest")

        return wrapper
    }
}
