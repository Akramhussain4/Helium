package com.theakram.helium.demo.ui.page

import androidx.compose.ui.text.TextRange
import com.theakram.helium.demo.html.Paragraph
import com.theakram.helium.demo.html.parsePage
import kotlin.test.Test
import kotlin.test.assertEquals

class RichTextTest {
    @Test
    fun findsTheTextOfANode() {
        val page = parsePage("<p>a <b>b <i>c</i></b> d <i>e</i>")
        val spans = (page.blocks.single() as Paragraph).text
        fun rangesOf(name: String) = spans.rangesIn(page.document.descendants().first { it.name == name })
        assertEquals(listOf(TextRange(2, 5)), rangesOf("b"))
        assertEquals(listOf(TextRange(4, 5)), rangesOf("i"))
        assertEquals(listOf(TextRange(0, 9)), rangesOf("p"))
        assertEquals(emptyList(), rangesOf("head"))
    }
}
