package com.theakram.helium.demo.html

import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals

class TreeRowTest {
    @Test
    fun listsTheTree() {
        val document = parsePage("<ul>\n<li>a</ul><template><b>c</b></template>").document
        fun lines(collapsed: Set<TreeNode> = emptySet(), showWhitespace: Boolean = false) =
            treeRows(document, collapsed, showWhitespace).map { "${it.depth} ${it.node.name ?: it.node.data}" }
        assertEquals(listOf("0 html", "1 head", "1 body", "2 ul", "3 li", "4 a", "2 template", "3 b", "4 c"), lines())
        assertEquals(10, lines(showWhitespace = true).size)
        val list = document.descendants().first { it.name == "ul" }
        assertEquals(listOf("0 html", "1 head", "1 body", "2 ul", "2 template", "3 b", "4 c"), lines(setOf(list)))
    }

    @Test
    fun readsDeeplyNestedHtml() {
        val page = parsePage("<!doctype html>" + "<div>".repeat(20_000) + "x")
        // With the doctype, html, head, body and the text
        assertEquals(20_005, treeRows(page.document, emptySet(), false).size)
    }

    @Test
    fun keepsTheIdOfALineWhenOthersAreHidden() {
        val document = parsePage("<ul>\n<li>a</ul><p>b").document
        val list = document.descendants().first { it.name == "ul" }
        fun idOfParagraph(collapsed: Set<TreeNode>, showWhitespace: Boolean) =
            treeRows(document, collapsed, showWhitespace).single { it.node.name == "p" }.id
        val id = idOfParagraph(emptySet(), showWhitespace = true)
        assertEquals(id, idOfParagraph(emptySet(), showWhitespace = false))
        assertEquals(id, idOfParagraph(setOf(list), showWhitespace = false))
        val ids = treeRows(document, emptySet(), showWhitespace = true).map { it.id }
        assertEquals(ids.distinct(), ids)
    }
}
