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
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * The files of web-platform-tests dom/nodes/ named above the tests
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 *
 * WPT parses these documents as XML. Helium has no XML parser, so their trees are built here, without the whitespace
 * between elements. None of the results depend on whether the document is an XML document: the elements are in no or
 * another namespace, or the selectors are lowercase.
 */
internal class WptDomXmlTest {

    private fun element(
        name: String,
        vararg children: TreeNode,
        id: String? = null,
        namespace: String? = null
    ): TreeNode {
        val prefix = name.substringBefore(':', "").ifEmpty { null }
        val element = TreeNode.createElement(name.substringAfter(':'), namespace, prefix)
        if (id != null) element.setAttribute("id", id)
        children.forEach { element.appendChild(it) }
        return element
    }

    private fun html(name: String, vararg children: TreeNode, id: String? = null): TreeNode =
        element(name, *children, id = id, namespace = Namespaces.HTML)

    private fun text(data: String) = TreeNode.createText(data)

    private fun document(root: TreeNode): TreeNode = TreeNode.createDocument().also { it.appendChild(root) }

    private fun htmlDocument(vararg bodyChildren: TreeNode): TreeNode {
        val document = TreeNode.createDocument()
        document.appendChild(TreeNode.createDocumentType("html"))
        document.appendChild(html("html", html("head", html("title")), html("body", *bodyChildren)))
        return document
    }

    // ParentNode-querySelector-All-scope.html

    @Test
    fun `querySelectorAll in an unattached svg document`() {
        val g = element("g", id = "g")
        val svg = element("svg", element("defs"), g)
        document(svg)
        assertEquals(listOf(g), svg.querySelectorAll("g"))
    }

    @Test
    fun `scope in a document where elements moved`() {
        val document = document(
            element(
                "bar",
                element("bar", element("child-bars"), id = "theBar"),
                element("child-bars", id = "theChildBar")
            )
        )
        val theBar = document.byId("theBar")
        val childBar = document.byId("theChildBar")
        for (bar in document.querySelectorAll("bar")) {
            val parent = bar.parent
            if (parent == null || parent === document) continue
            assertNotNull(parent.querySelector(":scope > child-bars")).appendChild(bar)
        }
        assertSame(childBar, theBar.parent)
    }

    // ParentNode-querySelector-multiple-attributes-xml.xhtml

    @Test
    fun `multiple attribute selectors`() {
        fun filter(service: String, track: String, id: String? = null): TreeNode {
            val filter = html("filter")
            filter.setAttribute("mlt_service", service)
            filter.setAttribute("track", track)
            if (id != null) filter.setAttribute("id", id)
            return filter
        }
        val document = htmlDocument(
            html(
                "mlt",
                html(
                    "tractor",
                    filter("greyscale", "0", id = "targetFilter"),
                    filter("greyscale", "1"),
                    filter("other", "0"),
                    id = "tractor0"
                ),
                html("tractor", filter("greyscale", "0"), id = "tractor1")
            )
        )
        val selector = "mlt > tractor[id=\"tractor0\"] > filter[mlt_service=\"greyscale\"][track=\"0\"]"
        assertSame(document.byId("targetFilter"), document.querySelector(selector))
    }

    // ParentNode-querySelector-scope-numeric-id.xhtml

    @Test
    fun `scope with a numeric ID`() {
        val document = htmlDocument(html("div", html("b", id = "target_b"), id = "9a"))
        assertEquals("target_b", assertNotNull(document.byId("9a").querySelector(":scope > b")).id)
    }

    // ParentNode-querySelector-underscore-local-name.xhtml

    @Test
    fun `local name with an underscore`() {
        val document = htmlDocument(html("data", html("_g", html("b", text("hey")))))
        assertEquals("hey", document.querySelector("data > _g > b")?.textContent)
    }

    // ParentNode-querySelector-namespace-tagname-attribute.html

    private val target = element(
        "cp:coreProperties",
        element("dc:title", namespace = "http://purl.org/dc/elements/1.1/"),
        id = "target",
        namespace = "http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
    ).also {
        it.setAttributeNS(
            Namespaces.XMLNS, "xmlns:cp", "http://schemas.openxmlformats.org/package/2006/metadata/core-properties"
        )
        it.setAttributeNS(Namespaces.XMLNS, "xmlns:dc", "http://purl.org/dc/elements/1.1/")
        it.setAttributeNS(Namespaces.XML, "xml:lang", "en")
    }
    private val coreProperties = document(target)

    @Test
    fun `type selector without prefix`() {
        assertSame(target, coreProperties.querySelector("coreProperties"))
    }

    @Test
    fun `type selector with universal prefix`() {
        assertSame(target, coreProperties.querySelector("*|coreProperties"))
    }

    @Test
    fun `type selector with an undeclared prefix`() {
        assertFailsWith<SelectorSyntaxException> { coreProperties.querySelector("cp|coreProperties") }
    }

    @Test
    fun `type selector with an undeclared prefix in a forgiving list`() {
        assertNull(coreProperties.querySelector(":is(cp|coreProperties)"))
    }

    @Test
    fun `attribute selector without prefix`() {
        assertNull(coreProperties.querySelector("[lang]"))
    }

    @Test
    fun `attribute selector with universal prefix`() {
        assertSame(target, coreProperties.querySelector("[*|lang]"))
    }

    @Test
    fun `attribute selector with an undeclared prefix`() {
        assertFailsWith<SelectorSyntaxException> { coreProperties.querySelector("[xml|lang]") }
    }

    @Test
    fun `attribute selector with an undeclared prefix in a forgiving list`() {
        assertNull(coreProperties.querySelector(":is([xml|lang])"))
    }

    // ParentNode-querySelector-xml-capitalization.window.js

    @Test
    fun `descendant combinator with capitalized names`() {
        val bar = element("bar", text("baz"))
        val foo = element("Foo", bar)
        val document = document(foo)
        assertSame(foo, document.querySelector("Foo"))
        assertSame(bar, document.querySelector("bar"))
        assertSame(bar, document.querySelector("Foo bar"))
    }

    @Test
    fun `descendant combinator with the universal selector`() {
        val document = document(element("root", element("aB", element("c")), element("cd", element("e"))))
        assertSame(assertNotNull(document.querySelector("c")), document.querySelector("aB *"))
        assertSame(assertNotNull(document.querySelector("e")), document.querySelector("cd *"))
    }

    @Test
    fun `child combinator with capitalized names`() {
        val document = document(element("elem", element("Test", text("content"), element("my-tag", text("abc")))))
        assertNotNull(document.querySelector("Test"))
        assertNull(document.querySelector("test"))
        assertNotNull(document.querySelector("my-tag"))
        assertNotNull(document.querySelector("Test>my-tag"))
    }

    // ParentNode-querySelectorAll-namespace.html

    @Test
    fun `elements with a namespace prefix`() {
        val soap = "http://schemas.xmlsoap.org/soap/envelope/"
        val cm = "https://adwords.google.com/api/adwords/cm/v201509"
        val mcm = "https://adwords.google.com/api/adwords/mcm/v201509"
        fun entries(name: String, customerId: String) = element(
            "ns2:entries",
            element("ns2:name", text(name), namespace = mcm),
            element("ns2:customerId", text(customerId), namespace = mcm),
            namespace = mcm
        )
        val header = element(
            "ns2:ResponseHeader",
            element("requestId", text("1234554321"), namespace = cm),
            element("serviceName", text("ManagedCustomerService"), namespace = cm),
            element("methodName", text("get"), namespace = cm),
            element("operations", text("1"), namespace = cm),
            element("responseTime", text("115"), namespace = cm),
            namespace = mcm
        )
        val rval = element(
            "ns2:rval",
            element("totalNumEntries", text("2"), namespace = cm),
            element("Page.Type", text("ManagedCustomerPage"), namespace = cm),
            entries("Test1", "1234566789"),
            entries("Test2", "987654321"),
            namespace = mcm
        )
        val document = document(
            element(
                "soap:Envelope",
                element("soap:Header", header, namespace = soap),
                element("soap:Body", element("ns2:getResponse", rval, namespace = mcm), namespace = soap),
                namespace = soap
            )
        )
        assertEquals(2, document.querySelectorAll("rval > entries").size)
    }

    // ParentNode-querySelectorAll-scope-change.html

    @Test
    fun `changing the scope`() {
        val document = document(
            element(
                "plist",
                element(
                    "dict",
                    element("key", text("PayloadType"), id = "target1"),
                    element("string", text("Configuration")),
                    element("key", text("PayloadContent")),
                    element(
                        "array",
                        element("dict", element("key", text("FullScreen"), id = "target2"), element("true"))
                    )
                )
            )
        )
        val rootCollection = assertNotNull(document.querySelector(":root > dict"))
        val keysInRootCollection = rootCollection.querySelectorAll(":scope > key")
        assertSame(document.byId("target1"), keysInRootCollection[0])
        val subCollection = rootCollection.childElements[3].childElements[0]
        val keysInSubCollection = subCollection.querySelectorAll(":scope > key")
        val clonedSubCollection = subCollection.deepCopy()
        val keysInClonedSubCollection = clonedSubCollection.querySelectorAll(":scope > key")
        assertEquals(subCollection.outerHtml(), clonedSubCollection.outerHtml())
        assertEquals(keysInSubCollection.size, keysInClonedSubCollection.size)
        assertSame(document.byId("target2"), keysInSubCollection[0])
    }
}
