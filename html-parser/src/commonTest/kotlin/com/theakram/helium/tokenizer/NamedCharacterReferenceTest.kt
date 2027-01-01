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

import com.theakram.helium.TEST_RESOURCES_DIR
import com.theakram.helium.tokenization.Token
import com.theakram.helium.tokenization.Tokenizer
import com.theakram.helium.tokenization.util.appendNamedCharacterReference
import com.theakram.helium.tokenization.util.findNamedCharacterReference
import com.theakram.helium.tokenization.util.namedCharacterReferenceLength
import com.theakram.helium.tokenizer.helpers.Json
import com.theakram.helium.util.appendUnicode
import com.theakram.helium.util.isAsciiAlphaNumeric
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * entities.json is https://html.spec.whatwg.org/entities.json as of 1 January 2027.
 */
internal class NamedCharacterReferenceTest {

    private val entities = loadEntities()
    private val followers = listOf("", "x", "=", ";", "\u0000")

    private fun loadEntities(): Map<String, String> {
        val text = SystemFileSystem.source(Path(TEST_RESOURCES_DIR, "entities.json")).buffered().use { it.readString() }
        return (Json.parse(text) as Map<*, *>).entries.associate { (name, value) ->
            (name as String).removePrefix("&") to (value as Map<*, *>)["characters"] as String
        }
    }

    // Every prefix of every name with and without a semicolon, and each name with every follower
    private fun inputs(): Set<String> = entities.keys.flatMapTo(mutableSetOf()) { name ->
        (1..name.length).flatMap { listOf(name.take(it), name.take(it) + ";") } + followers.map { name + it }
    }

    private fun longestName(input: String): String? =
        (input.length downTo 1).map { input.take(it) }.firstOrNull { it in entities }

    private class Result(val characters: String, val errors: List<Pair<String, Int>>)

    private fun tokenize(html: String, characters: (Tokenizer, List<Token>) -> String): Result {
        val tokens = mutableListOf<Token>()
        val errors = mutableListOf<Pair<String, Int>>()
        val tokenizer = Tokenizer(onTokenEmitted = tokens::add, onParseError = { code, position -> errors += code to position })
        tokenizer.tokenize(html)
        return Result(characters(tokenizer, tokens), errors)
    }

    /** What the spec gives for "&" and [input] at [position]. */
    private fun expected(input: String, position: Int, inAttribute: Boolean, unquoted: Boolean = false): Result {
        val name = longestName(input)
        val end = name?.length ?: input.takeWhile { it.code.isAsciiAlphaNumeric() }.length
        val rest = input.drop(end)
        val errors = mutableListOf<Pair<String, Int>>()
        val keepsName = name == null || inAttribute && !name.endsWith(';') &&
                rest.isNotEmpty() && (rest[0] == '=' || rest[0].code.isAsciiAlphaNumeric())
        if (name == null) {
            if (rest.startsWith(';')) errors += "unknown-named-character-reference" to position + 1 + end
        } else if (!keepsName && !name.endsWith(';')) {
            errors += "missing-semicolon-after-character-reference" to position + 1 + end
        }
        rest.forEachIndexed { index, char ->
            val at = position + 1 + end + index
            if (char == '\u0000') errors += "unexpected-null-character" to at
            if (char == '=' && unquoted) errors += "unexpected-character-in-unquoted-attribute-value" to at
        }
        val characters = if (keepsName) "&" + input.take(end) else entities.getValue(name)
        return Result(characters + if (inAttribute) rest.replace('\u0000', '\uFFFD') else rest, errors)
    }

    private fun assertInAttribute(before: String, after: String, unquoted: Boolean = false) {
        for (input in inputs()) {
            val expected = expected(input, before.length, inAttribute = true, unquoted)

            val html = "$before&$input$after"
            val closed = tokenize(html) { _, tokens -> (tokens.first() as Token.StartTag).attributes.getValue("b") }
            assertEquals(expected.characters, closed.characters, html)
            assertEquals(expected.errors, closed.errors, html)

            val unclosed = tokenize("$before&$input") { tokenizer, _ -> tokenizer.currentAttributeValue.toString() }
            assertEquals(expected.characters, unclosed.characters, "$before&$input")
            assertEquals(expected.errors + ("eof-in-tag" to before.length + 1 + input.length), unclosed.errors, "$before&$input")
        }
    }

    @Test
    fun `every name in the table gives its characters`() {
        assertEquals(2231, entities.size)
        for ((name, characters) in entities) {
            val match = findNamedCharacterReference("&$name", 1)
            assertEquals(name.length, namedCharacterReferenceLength(match), name)
            assertEquals(characters, buildString { appendNamedCharacterReference(match) }, name)
        }
    }

    @Test
    fun `the longest name is found after every prefix of a name`() {
        for (input in inputs()) {
            // A tilde and a space separate the entries of the table
            for (end in listOf("", " ", "~", "\u007F", "\uFFFF")) {
                val match = findNamedCharacterReference(input + end, 0)
                val length = if (match == -1) null else namedCharacterReferenceLength(match)
                assertEquals(longestName(input)?.length, length, input + end)
            }
        }
    }

    @Test
    fun `references in text`() {
        for (input in inputs()) {
            val expected = expected(input, position = 2, inAttribute = false)
            val actual = tokenize("a &$input") { _, tokens ->
                buildString { tokens.forEach { if (it is Token.Character) appendUnicode(it.codePoint) } }
            }
            assertEquals("a " + expected.characters, actual.characters, input)
            assertEquals(expected.errors, actual.errors, input)
        }
    }

    @Test
    fun `references in a double-quoted attribute value`() = assertInAttribute("<a b=\"", "\">")

    @Test
    fun `references in a single-quoted attribute value`() = assertInAttribute("<a b='", "'>")

    @Test
    fun `references in an unquoted attribute value`() = assertInAttribute("<a b=", ">", unquoted = true)
}
