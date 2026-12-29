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
package com.theakram.helium.treebuilder

import com.theakram.helium.HTMLParser
import com.theakram.helium.ParseError
import com.theakram.helium.ParserLimitExceededException
import com.theakram.helium.ParserLimits
import com.theakram.helium.tokenization.Tokenizer
import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.measureTime

/** Processing a run of characters at once gives the same result as a token for each character. */
internal class TextRunTest {

    private fun describe(errors: List<ParseError>, parse: () -> TreeNode): String {
        val tree = try {
            parse().toTreeString()
        } catch (e: ParserLimitExceededException) {
            "${e.limit}: ${e.message}"
        }
        return "$tree\n${errors.joinToString("\n")}"
    }

    private fun parse(html: String, limits: ParserLimits = ParserLimits()): String {
        val errors = mutableListOf<ParseError>()
        return describe(errors) {
            val parser = HTMLParser(limits)
            try {
                parser.parse(html)
            } finally {
                errors += parser.errors
            }
        }
    }

    /** Parses [html] like [parse], but with a token for each character. */
    private fun parseByCharacter(html: String, limits: ParserLimits = ParserLimits()): String {
        val errors = mutableListOf<ParseError>()
        lateinit var tokenizer: Tokenizer
        val treeBuilder = TreeBuilder(
            onSwitchTokenizerState = { tokenizer.switchState(it) },
            onParseError = { errors += ParseError(it, tokenizer.currentPosition) },
            limits = limits
        )
        tokenizer = Tokenizer(
            onTokenEmitted = treeBuilder::process,
            onParseError = { code, position -> errors += ParseError(code, position) },
            hasForeignAdjustedCurrentNode = treeBuilder::hasForeignAdjustedCurrentNode
        )
        return describe(errors) {
            tokenizer.tokenize(html)
            treeBuilder.finishParsing(treeBuilder.document)
            treeBuilder.document
        }
    }

    private val inputs = listOf(
        // In body, with formatting elements to reconstruct
        "one two<p><b><i>three four</p>five six<p>seven</b> eight",
        "a<b>bc<!--d-->ef</b>gh&amp;ij&nope;kl\u0000mn\r\nop\uD83D\uDE00qr\uD800st",
        // Text that starts the body element, after whitespace that is ignored or goes elsewhere
        " ab cd",
        "<!doctype html> \n ab cd",
        "<head></head>  ab cd",
        // Elements that formatting elements are not reconstructed in
        "<p><b>x</p><title>ab cd</title>ef gh",
        "<p><title>ab cd</title><frameset>",
        // A line feed that is ignored, and one that isn't
        "<p><b>x</p><pre>\nab cd",
        "<pre>\n\nab</pre><pre>\r\ncd</pre><pre>ef\n</pre><listing>\n</listing><textarea>\n\ngh</textarea>",
        // Whitespace does not clear the frameset-ok flag
        "<!doctype html> \n <html> \n <head> \n <title> ab </title> \n </head> \n <body> \n\t <frameset> \n ab </frameset> cd",
        "<p> \n\t <frameset>ab \n cd",
        "<p> \n\t a <frameset>ab \n cd",
        // Text that is foster parented, and whitespace that isn't
        "<table> \n <tr> \n <td>ab cd</td> ef gh <td> ij",
        "<table>ab cd<b>ef gh<tr>ij kl</b>mn<td>op qr</table>st uv",
        "<b><table>ab<i>cd</table>ef gh",
        "<table>  \u0000 \u0000<tr>\uD800\u0000\uDC00ab&#0;cd<caption>ef gh<col> ij",
        // Insertion modes that use the rules for in body, and those that don't
        "<template>ab cd<tr>ef gh<td>ij kl</template>mn<template><col> op",
        "ab</body> cd ef</html> gh ij",
        "<select>ab<option>cd ef<optgroup>gh ij</select>kl",
        "<select><button><selectedcontent></button><option>ab cd<option selected>ef gh</select>",
        "<select multiple><selectedcontent>ab</selectedcontent><option>cd ef<option><b>gh</option>ij kl</select>",
        "<select multiple><selectedcontent></selectedcontent><option>ab<?marker name='a'></select>" +
            "<template for='a'>cd ef</template>gh",
        "<select multiple><selectedcontent></selectedcontent><?marker name='a'></select>" +
            "<template for='a'><option>ab cd</option></template>ef",
        // Template contents that go before an end marker
        "<div><?start name='a'?>x<?end?>y</div><template for='a'>ab cd</template>ef",
        // Template contents that are parsed as SVG, where the open b element is not reconstructed
        "<svg><?marker name='a'></svg><p><b></p><template for='a'>ab cd<g>ef gh</g>ij kl<p>mn op</template>qr st",
        "<svg><?marker name='a'></svg><p><b></p><template for='a'><desc>ab cd</desc>ef\u0000gh</template>ij kl",
        // Foreign content, and HTML in it
        "<svg>ab cd<desc>ef gh<p>ij</p></desc>kl<![CDATA[mn op]]></svg>qr<math>st<mi>uv wx</mi><mo>\u0000y z",
        "<script>ab<!--<script>cd</script>ef--></script><style>gh ij</style><xmp>kl\u0000mn</xmp><plaintext>op\u0000qr"
    )

    @Test
    fun `runs give the same tree and errors as single characters`() {
        for (html in inputs) {
            assertEquals(parseByCharacter(html), parse(html), html)
        }
    }

    @Test
    fun `runs exceed the depth and node limits where single characters do`() {
        for (html in inputs) {
            for (limit in 1..60) {
                val nodes = ParserLimits(maxNodes = limit)
                assertEquals(parseByCharacter(html, nodes), parse(html, nodes), "maxNodes = $limit: $html")
                val depth = ParserLimits(maxDepth = limit)
                assertEquals(parseByCharacter(html, depth), parse(html, depth), "maxDepth = $limit: $html")
            }
            // The highest limit is enough for all of it
            assertTrue(parse(html) == parse(html, ParserLimits(maxNodes = 60, maxDepth = 60)), html)
        }
    }

    private fun body(html: String): String =
        HTMLParser().parse(html).findChildElement("html")!!.findChildElement("body")!!.innerHtml()

    @Test
    fun `a run goes where its first character goes`() {
        assertEquals("<p><b>one</b></p><b>two three</b>", body("<p><b>one</p>two three"))
        assertEquals("<p><b>one</b></p><pre><b>two three</b></pre>", body("<p><b>one</p><pre>\ntwo three"))
        assertEquals("a<!--b-->cd ef", body("a<!--b-->cd ef"))
    }

    @Test
    fun `the time for a run does not grow with the length of the input`() {
        fun parseTime(runs: Int): Duration {
            val html = "<p>ab cd".repeat(runs)
            return measureTime { HTMLParser().parse(html) }
        }
        // 8 times the runs take about 8 times as long, but up to 64 times if each run goes through the whole input, as it
        // does with toCharArray on Wasm. A busy computer can make one try slow, but not all of them.
        val tries = generateSequence { parseTime(10_000) to parseTime(80_000) }.take(5)
        assertTrue(tries.any { (short, long) -> long < short * 24 }, "80,000 runs take over 24 times as long as 10,000")
    }

    @Test
    fun `whitespace in a table stays where it is`() {
        assertEquals("<table> \n <tbody><tr> \t <td>x</td></tr></tbody></table>", body("<table> \n <tr> \t <td>x"))
        // Template contents that go before the end marker
        assertEquals(
            "<div><tr></tr> \n y</div>",
            body("<div><?start name='a'?>x<?end?>y</div><template for='a'><tr></tr> \n </template>")
        )
        // NULL characters alone don't make a text node
        assertEquals("<table><tbody><tr></tr></tbody></table>", body("<table>\u0000\u0000<tr>"))
        assertTrue(HTMLParser(ParserLimits(maxNodes = 6)).parse("<table>\u0000<tr>").hasChildren())
    }

    @Test
    fun `only the line feed right after a pre start tag is ignored`() {
        assertEquals("<pre>ab</pre>", body("<pre>\nab"))
        assertEquals("<pre>\nab</pre>", body("<pre>\n\nab"))
        assertEquals("<pre>ab\ncd</pre>", body("<pre>ab\ncd"))
    }

    @Test
    fun `any character of a run that is not whitespace clears the frameset-ok flag`() {
        fun hasFrameset(html: String) = HTMLParser().parse(html).findChildElement("html")!!
            .findChildElement("frameset") != null
        assertTrue(hasFrameset("<p> \n\t <frameset>"))
        assertTrue(!hasFrameset("<p> \n\t a<frameset>"))
        assertTrue(!hasFrameset("<p>a \n\t <frameset>"))
    }

    @Test
    fun `runs in fragments follow the rules of the context element`() {
        fun parse(html: String, context: String, namespace: String = Namespaces.HTML) =
            HTMLParser().run {
                parseFragment(html, TreeNode.createElement(context, namespace)).innerHtml() to errors.map { it.position }
            }
        assertEquals("ab cd" to emptyList(), parse("ab cd", "td"))
        assertEquals("ab cd" to emptyList(), parse("ab cd", "template"))
        assertEquals("&lt;b&gt; cd" to emptyList(), parse("<b> cd", "textarea"))
        // The tokenizer and tree construction both report the NULL
        assertEquals("ab\uFFFDcd" to listOf(2, 2), parse("ab\u0000cd", "g", Namespaces.SVG))
        // The text is foreign content again after the div element, so the b element is not reconstructed for it
        assertEquals("<div><b>x</b></div>ab cd" to listOf(4, 14), parse("<div><b>x</div>ab cd", "svg", Namespaces.SVG))
    }

    @Test
    fun `text after whitespace in a head noscript element starts the body element`() {
        assertEquals(
            "<html><head><noscript>  </noscript></head><body>ab cd</body></html>",
            HTMLParser(scriptingEnabled = false).parse("<head><noscript>  ab cd").outerHtml(scriptingEnabled = false)
        )
    }
}
