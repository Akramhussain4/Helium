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
package com.theakram.helium.tokenizer

import com.theakram.helium.HTMLParser
import com.theakram.helium.tokenization.Token
import com.theakram.helium.tokenization.Tokenizer
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TagTokenTest {

    private fun tokenize(html: String): Pair<List<Token>, List<String>> {
        val tokens = mutableListOf<Token>()
        val errors = mutableListOf<String>()
        Tokenizer(onTokenEmitted = tokens::add, onParseError = { code, _ -> errors += code }).tokenize(html)
        return tokens.filterNot { it is Token.EOF } to errors
    }

    private fun tags(html: String): List<Pair<String, Map<String, String>>> = tokenize(html).first.map { token ->
        if (token is Token.StartTag) token.name to token.attributes else (token as Token.EndTag).let { it.name to it.attributes }
    }

    @Test
    fun `a duplicate attribute is removed with its value and later attributes are kept`() {
        val (tokens, errors) = tokenize("<a x=1 x=2 y=3>")

        assertEquals(listOf(Token.StartTag("a", attributes = mapOf("x" to "1", "y" to "3"))), tokens)
        assertEquals(listOf("duplicate-attribute"), errors)
    }

    @Test
    fun `end tags keep their attributes and self-closing flag and report them`() {
        val (tokens, errors) = tokenize("</a x=1 x=\"2\"/>")

        assertEquals(listOf(Token.EndTag("a", selfClosing = true, attributes = mapOf("x" to "1"))), tokens)
        assertEquals(listOf("duplicate-attribute", "end-tag-with-attributes", "end-tag-with-trailing-solidus"), errors)
    }

    @Test
    fun `a tag does not get attributes of the tag before it`() {
        val (tokens, errors) = tokenize("<a x=1 x=2></a><b><c x>")

        assertEquals(
            listOf(
                Token.StartTag("a", attributes = mapOf("x" to "1")),
                Token.EndTag("a"),
                Token.StartTag("b"),
                Token.StartTag("c", attributes = mapOf("x" to ""))
            ),
            tokens
        )
        assertEquals(listOf("duplicate-attribute"), errors)
    }

    @Test
    fun `the errors of an end tag are reported before the tag is emitted`() {
        val events = mutableListOf<String>()
        Tokenizer(
            onTokenEmitted = { events += if (it is Token.EndTag) "end tag" else "other token" },
            onParseError = { code, _ -> events += code }
        ).tokenize("</a x/>")

        assertEquals(listOf("end-tag-with-attributes", "end-tag-with-trailing-solidus", "end tag", "other token"), events)
    }

    @Test
    fun `an appropriate end tag in RCDATA can have attributes`() {
        val (tokens, errors) = tokenize("<title>x</title a=b>")

        assertEquals(Token.EndTag("title", attributes = mapOf("a" to "b")), tokens.last())
        assertEquals(listOf("end-tag-with-attributes"), errors)
    }

    @Test
    fun `tree construction switches the tokenizer after the tag token is emitted`() {
        // The tokenizer switches to the data state before emitting <textarea>, so the tree builder's switch to
        // RCDATA is the one that holds
        val textarea = HTMLParser().parse("<textarea><b>x</b></textarea>")
            .findChildElement("html")!!.findChildElement("body")!!.children.single()

        assertEquals("<b>x</b>", textarea.children.single().data)
    }

    @Test
    fun `names with the same hash stay apart`() {
        // "ap" and "c2" have the same hash, as do all combinations of them
        val names = listOf("apap", "apc2", "c2ap", "c2c2", "ap", "c2", "a", "a".repeat(32), "a".repeat(33), "a\uD83D\uDE00")
            .flatMap { name -> listOf(name, "x$name") } + (0 until 2000).map { "n$it" }
        val input = (names + names).joinToString("") { "<t-$it $it=1></t-$it>" }

        val expected = (names + names).flatMap { listOf("t-$it" to listOf(it), "t-$it" to emptyList()) }
        assertEquals(expected, tags(input).map { (name, attributes) -> name to attributes.keys.toList() })
    }

    @Test
    fun `a duplicate is found among any number of attributes`() {
        for (count in 1..20) {
            for (repeated in 0 until count) {
                val input = "<p " + (0 until count).joinToString(" ") { "a$it=$it" } + " a$repeated=x a$repeated b=y>"
                val (tokens, errors) = tokenize(input)

                assertEquals(listOf("duplicate-attribute", "duplicate-attribute"), errors)
                assertEquals(
                    (0 until count).map { "a$it" to "$it" } + ("b" to "y"),
                    (tokens.first() as Token.StartTag).attributes.toList()
                )
            }
        }
    }

    @Test
    fun `two tags can have the same attributes`() {
        val attributes = (0 until 20).joinToString(" ") { "a$it=$it" }
        val (tokens, errors) = tokenize("<a $attributes><b $attributes>")

        assertEquals(emptyList(), errors)
        assertEquals(List(2) { (0 until 20).associate { "a$it" to "$it" } }, tokens.map { (it as Token.StartTag).attributes })
    }

    @Test
    fun `nothing of an earlier tag is left in a later one`() {
        val long = "v".repeat(3000)
        val input = "<a x=1 y='2' y=3 $long=$long>" + "<b x y=''><c z=$long z=4 w>" +
                "<d " + (0 until 40).joinToString(" ") { "k$it=$it" } + "></d q=5><e x r>"

        assertEquals(
            listOf(
                "a" to mapOf("x" to "1", "y" to "2", long to long),
                "b" to mapOf("x" to "", "y" to ""),
                "c" to mapOf("z" to long, "w" to ""),
                "d" to (0 until 40).associate { "k$it" to "$it" },
                "d" to mapOf("q" to "5"),
                "e" to mapOf("x" to "", "r" to "")
            ),
            tags(input)
        )
    }
}
