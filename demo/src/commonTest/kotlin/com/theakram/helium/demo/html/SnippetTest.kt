package com.theakram.helium.demo.html

import com.theakram.helium.demo.data.Sample
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

class SnippetTest {
    private fun run(code: String, document: TreeNode): TreeNode? {
        val finder = code.substringBefore("\n")
        val name = Regex("it\\.name == \"([^\"]*)\"").find(finder)?.groupValues?.get(1)
        val found = when {
            finder == "document" -> document
            "getElementById" in finder ->
                document.getElementById(finder.substringAfter("(\"").substringBefore("\")"))
            "elementAt" in finder -> {
                val index = finder.substringAfter("elementAt(").substringBefore(")").toInt()
                document.descendants().filter { it.name == name }.elementAt(index)
            }
            else -> document.descendants().first { it.name == name }
        }
        val child = Regex("children\\[(\\d+)]").find(code)?.groupValues?.get(1)?.toInt()
        return if (child == null) found else found?.children?.get(child)
    }

    @Test
    fun showsCodeThatFindsTheNode() {
        val html = Sample.entries.map { it.html } + "<!--a--><svg><a id=x>b</a></svg><p id=x>c<p id=y>d"
        for (document in html.map { parsePage(it).document }) {
            for (node in document.descendants()) {
                assertSame(node, run(assertNotNull(snippetFor(node, document)).code, document))
            }
        }
    }

    @Test
    fun showsWhatANodeReturns() {
        val document = parsePage("<a href='/x' title='\$y'>Hi</a>").document
        val link = document.descendants().first { it.name == "a" }
        assertEquals(
            listOf(
                "outerHtml()" to "<a href=\"/x\" title=\"\$y\">Hi</a>",
                "textContent" to "Hi",
                "getAttribute(\"href\")" to "/x",
                "getAttribute(\"title\")" to "\$y",
            ),
            snippetFor(link, document)?.results,
        )
        assertEquals(listOf("data" to "Hi"), snippetFor(link.children.single(), document)?.results)
    }

    @Test
    fun hasNoCodeForTheContentOfATemplate() {
        val document = parsePage("<template><b>c</b></template>").document
        val inTemplate = treeRows(document, emptySet(), showWhitespace = false).first { it.node.name == "b" }.node
        assertNull(snippetFor(inTemplate, document))
    }
}
