package com.theakram.helium.demo.html

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageReaderTest {
    private fun List<Span>.line() = joinToString("") { span ->
        val style = span.style
        val marks = listOfNotNull(
            "b".takeIf { style.bold },
            "i".takeIf { style.italic },
            "s".takeIf { style.strikethrough },
            "c".takeIf { style.code },
            "^".takeIf { style.shift == 1 },
            "_".takeIf { style.shift == -1 },
            style.link,
        )
        if (marks.isEmpty()) span.text else "[${marks.joinToString(" ")}|${span.text}]"
    }

    private fun Block.show(): String = when (this) {
        is Heading -> "h$level ${text.line()}"
        is Paragraph -> text.line()
        is ListBlock -> (if (ordered) "$start" else "") + items.joinToString("", "{", "}") { "<" + it.show() + ">" }
        is Quote -> "quote(${blocks.show()})"
        is Code -> "code(${text.line()})"
        is Rule -> "rule"
        is Picture -> "$url ${width}x$height $alt (${caption.show()})"
        is Table -> rows.joinToString(" / ") { row -> row.joinToString(" | ") { it.show() } }
    }

    private fun Cell.show() = blocks.show() + if (columns > 1) "*$columns" else ""

    private fun List<Block>.show() = joinToString("; ") { it.show() }

    private fun read(html: String) = parsePage(html).blocks.show()

    private fun readArticle(html: String) = read("<base href='//en.wikipedia.org/wiki/'>$html")

    @Test
    fun readsText() {
        assertEquals(
            "a [b|b ][i|c][s|d][c|e]10[^|3][_|2]",
            read("<p> a <b>b </b> <i>c</i><s>d</s><code>e</code>10<sup>3</sup><sub>2</sub> "),
        )
        assertEquals("a; b; c", read("<div>a<p>b</p>c</div>"))
        assertEquals("a\nb", read("a<br> b<br>"))
        assertEquals("", read("<script>a</script><style>b</style><p hidden>c"))
    }

    @Test
    fun readsBlocks() {
        assertEquals(
            "h1 a; h2 b; c; rule; quote(d; e); code([c|f\n g])",
            read("<h1>a</h1><h2>b</h2>c<hr><blockquote>d<p>e</blockquote><pre>\nf\n g</pre>"),
        )
        assertEquals("{<a><b; {<c>}>}; 3{<d>}", read("<ul><li>a<li>b<ul><li>c</ul></ul><ol start=3><li>d</ol>"))
        assertEquals("{<a; {<b>}>}", read("<ul><li>a</li><ul><li>b</ul></ul>"))
    }

    @Test
    fun readsTables() {
        assertEquals(
            "[b|c]; [b|a] | [b|b] / 1 | 2",
            read("<table><caption>c</caption><tr><th>a<th>b<tr><td>1<td>2</table>"),
        )
        assertEquals("a*2 | b / c | d | ", read("<table><tr><td colspan=2>a<td rowspan=2>b<tr><td>c<td>d</table>"))
        assertEquals("a | b / c | ", read("<table><tr><td>a<td>b<tr><td>c</table>"))
        assertEquals("a / b", read("<table><tr><td>a<tr><td>b</table>"))
    }

    @Test
    fun readsImages() {
        assertEquals(
            "https://upload.example/a.jpg 250x100 A cat (Its caption)",
            readArticle(
                "<figure><a href='./File:A'><img src='//upload.example/a.jpg' width=250 height=100 alt='A  cat'></a>" +
                    "<figcaption>Its caption</figure>",
            ),
        )
        assertEquals("a", readArticle("a<img src='/icon.png' width=16 height=16>"))
    }

    @Test
    fun readsFormulas() {
        val formula = "<msup><mi>x</mi><mn>2</mn></msup><mo>+</mo><msub><mi>a</mi><mn>1</mn></msub>" +
            "<annotation>x^2</annotation>"
        assertEquals("of x[^|2]+a[_|1] here", read("<p>of <math>$formula</math> here"))
        assertTrue("deep" in read("<math>" + "<msup>".repeat(5_000) + "<mi>deep"))
    }

    @Test
    fun readsLinks() = assertEquals(
        "[https://en.wikipedia.org/wiki/Dog|dog] [#Life|life]",
        readArticle("<a href='./Dog'>dog</a> <a href='#Life'>life</a>"),
    )

    @Test
    fun drawsWikipediaLikeAnyOtherPage() = assertEquals(
        "[b|a] | b; intro[^|[1]]; h2 Notes; h2 References; x",
        readArticle(
            "<title>Cat</title><table class=infobox><tr><th>a<td>b</table><p>intro<sup class=reference>[1]</sup>" +
                "<h2>Notes</h2><h2>References</h2><div class=reflist style='display:none'>x</div>",
        ),
    )

    @Test
    fun knowsTheNodeOfEveryPart() {
        val page = parsePage("<p>a <b>b <i>c</i></b>")
        val paragraph = page.blocks.single() as Paragraph
        assertEquals("p", paragraph.node.name)
        assertEquals(listOf("p", "b", "i"), paragraph.text.map { it.node.name })
        val bold = paragraph.text[1].node
        assertTrue(paragraph.text[2].node in bold && bold in paragraph.node && paragraph.node !in bold)
    }

    @Test
    fun survivesHostileHtml() {
        assertTrue("deep" in read("<div>".repeat(20_000) + "deep"))
        assertTrue("deep" in read("<ul><li>".repeat(5_000) + "deep"))
        assertTrue("deep" in read("<blockquote>".repeat(5_000) + "deep"))
        read("<table>" + ("<tr>" + "<td colspan=50 rowspan=50>a".repeat(100)).repeat(100) + "</table>")
        read("a<br> <b> </b>".repeat(40_000))
    }
}
