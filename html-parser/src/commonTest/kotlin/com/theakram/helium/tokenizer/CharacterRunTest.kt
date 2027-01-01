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
import com.theakram.helium.treebuilder.TokenizerStateType
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tokenizer consumes a run of ordinary characters at once. These tests check what ends a run, and that tokens and
 * errors are the same, and at the same positions, as if each character had been consumed on its own.
 */
internal class CharacterRunTest {

    /** Each token and parse error with the position it was reported at, a character token as its character. */
    private fun trace(
        input: String,
        state: TokenizerStateType = TokenizerStateType.DATA,
        lastStartTag: String = "",
        isForeign: Boolean = false,
        onCharacterRun: (String, Int, Int) -> Boolean = { _, _, _ -> false }
    ): List<String> {
        val trace = mutableListOf<String>()
        lateinit var tokenizer: Tokenizer
        tokenizer = Tokenizer(
            onTokenEmitted = { token ->
                val text = when (token) {
                    is Token.Character -> if (token.codePoint in 0x21..0x7E) {
                        token.codePoint.toChar().toString()
                    } else {
                        "U+" + token.codePoint.toString(16).uppercase()
                    }
                    else -> token.toString()
                }
                trace += "$text@${tokenizer.currentPosition}"
            },
            onParseError = { code, position -> trace += "$code@$position" },
            hasForeignAdjustedCurrentNode = { isForeign },
            onCharacterRun = onCharacterRun
        )
        tokenizer.switchState(state)
        tokenizer.lastStartTagName = lastStartTag
        tokenizer.tokenize(input)
        return trace
    }

    private fun attributesOf(tag: String): Map<String, String> {
        val tokens = mutableListOf<Token>()
        Tokenizer(onTokenEmitted = tokens::add, onParseError = { _, _ -> }).tokenize(tag)
        return (tokens.first() as Token.StartTag).attributes
    }

    @Test
    fun `each character of a run is emitted at its own position`() {
        assertEquals(listOf("a@0", "b@1", "U+20@2", "c@3", "U+A@4", "d@5", "EOF@6"), trace("ab c\r\nd"))
    }

    @Test
    fun `characters that are errors in the input stream are reported inside a run`() {
        val loneSurrogate = charArrayOf('\uDC00').concatToString()
        assertEquals(
            listOf(
                "a@0", "b@1", "control-character-in-input-stream@2", "U+1@2",
                "c@3", "d@4", "control-character-in-input-stream@5", "U+7F@5",
                "e@6", "control-character-in-input-stream@7", "U+9F@7",
                "U+A0@8", "noncharacter-in-input-stream@9", "U+FDD0@9",
                "f@10", "g@11", "noncharacter-in-input-stream@12", "U+FFFF@12",
                "h@13", "surrogate-in-input-stream@14", "U+DC00@14",
                "i@15", "j@16", "EOF@17"
            ),
            trace("ab\u0001cd\u007Fe\u009F\u00A0\uFDD0fg\uFFFFh${loneSurrogate}ij")
        )
    }

    @Test
    fun `a supplementary character inside a run takes two positions`() {
        assertEquals(
            listOf("a@0", "b@1", "U+1F600@2", "c@4", "d@5", "noncharacter-in-input-stream@6", "U+1FFFE@6", "e@8", "EOF@9"),
            trace("ab\uD83D\uDE00cd\uD83F\uDFFEe")
        )
    }

    @Test
    fun `a supplementary character right before a run in a tag or comment takes two positions`() {
        assertEquals(
            listOf(
                "StartTag(name=x\uD83D\uDE00bc, selfClosing=false, attributes={a\uD83D\uDE00de=\uD83D\uDE00fg, " +
                        "h=\uD83D\uDE00ij, k=\uD83D\uDE00lm})@35",
                "Comment(data=\uD83D\uDE00no)@46", "p@47", "EOF@48"
            ),
            trace(
                "<x\uD83D\uDE00bc a\uD83D\uDE00de='\uD83D\uDE00fg' h=\"\uD83D\uDE00ij\" k=\uD83D\uDE00lm>" +
                        "<!--\uD83D\uDE00no-->p"
            )
        )
    }

    @Test
    fun `characters from U+E000 that are not noncharacters are not errors`() {
        assertEquals(listOf("a@0", "U+D7FF@1", "U+E000@2", "U+FFFD@3", "b@4", "EOF@5"), trace("a\uD7FF\uE000\uFFFDb"))
    }

    @Test
    fun `NULL ends a run in every text state`() {
        fun expected(replacement: String) =
            listOf("a@0", "b@1", "unexpected-null-character@2", "$replacement@2", "c@3", "d@4", "EOF@5")

        assertEquals(expected("U+0"), trace("ab\u0000cd"))
        for (state in TokenizerStateType.entries - TokenizerStateType.DATA) {
            assertEquals(expected("U+FFFD"), trace("ab\u0000cd", state), "$state")
        }
    }

    @Test
    fun `NULL ends a run in escaped script data and in a quoted attribute value`() {
        val nullErrors = { trace: List<String> -> trace.filter { it.startsWith("unexpected-null-character") } }

        val escaped = trace("<!--ab\u0000cd<script>ef\u0000gh", TokenizerStateType.SCRIPT_DATA)
        assertEquals(listOf("unexpected-null-character@6", "unexpected-null-character@19"), nullErrors(escaped))
        assertEquals(listOf("U+FFFD@6", "U+FFFD@19"), escaped.filter { it.startsWith("U+") })

        val tag = "<p a='bc\u0000de' f=\"gh\u0000ij\">"
        assertEquals(listOf("unexpected-null-character@8", "unexpected-null-character@18"), nullErrors(trace(tag)))
        assertEquals(mapOf("a" to "bc\uFFFDde", "f" to "gh\uFFFDij"), attributesOf(tag))
    }

    @Test
    fun `an ampersand ends a run only where character references are recognized`() {
        val reference = listOf("a@0", "b@1", "<@6", "c@6", "d@7", "EOF@8")
        val text = "ab&lt;cd".mapIndexed { index, char -> "$char@$index" } + "EOF@8"

        assertEquals(reference, trace("ab&lt;cd"))
        assertEquals(reference, trace("ab&lt;cd", TokenizerStateType.RCDATA))
        assertEquals(text, trace("ab&lt;cd", TokenizerStateType.RAWTEXT))
        assertEquals(text, trace("ab&lt;cd", TokenizerStateType.SCRIPT_DATA))
        assertEquals(text, trace("ab&lt;cd", TokenizerStateType.PLAINTEXT))
    }

    @Test
    fun `a less-than sign ends a run and a new one follows its text`() {
        val text = "ab<1cd".mapIndexed { index, char -> "$char@$index" } + "EOF@6"

        assertEquals(text, trace("ab<1cd", TokenizerStateType.PLAINTEXT))
        // The state after the less-than sign emits it when it reaches the next character
        val emittedLate = listOf("a@0", "b@1", "<@3", "1@3", "c@4", "d@5", "EOF@6")
        assertEquals(emittedLate, trace("ab<1cd", TokenizerStateType.RCDATA))
        assertEquals(emittedLate, trace("ab<1cd", TokenizerStateType.RAWTEXT))
        assertEquals(emittedLate, trace("ab<1cd", TokenizerStateType.SCRIPT_DATA))
        assertEquals(
            listOf("a@0", "b@1", "invalid-first-character-of-tag-name@3") + emittedLate.drop(2),
            trace("ab<1cd")
        )
    }

    @Test
    fun `a dash ends a run in escaped script data`() {
        val script = "<!--ab-cd--ef<script>gh-ij</script>kl-->mn"
        val tokens = trace(script, TokenizerStateType.SCRIPT_DATA, lastStartTag = "script")

        assertEquals(script.map { it.toString() }, tokens.dropLast(1).map { it.substringBeforeLast('@') })
        assertEquals("EOF@${script.length}", tokens.last())
    }

    @Test
    fun `a closing square bracket ends a run in a CDATA section`() {
        assertEquals(
            listOf("a@9", "b@10", "]@12", "c@12", "U+0@13", "d@14", "&@15", "<@16", "e@20", "EOF@21"),
            trace("<![CDATA[ab]c\u0000d&<]]>e", isForeign = true)
        )
    }

    @Test
    fun `names are lowercased and NULL is replaced inside a run`() {
        assertEquals(
            listOf(
                "unexpected-null-character@4", "unexpected-null-character@11", "unexpected-character-in-attribute-name@15",
                "StartTag(name=div\uFFFDx, selfClosing=false, attributes={data\uFFFDabc\"d=})@17", "EOF@18"
            ),
            trace("<dIv\u0000X datA\u0000aBc\"d>")
        )
    }

    @Test
    fun `what ends an attribute value depends on its quotes`() {
        assertEquals(
            mapOf("a" to "x'y>z & <=`", "b" to "x\"y>z & <=`", "c" to "xy&z/"),
            attributesOf("<p a=\"x'y>z &amp; <=`\" b='x\"y>z &amp; <=`' c=xy&amp;z/>")
        )
    }

    @Test
    fun `errors inside attribute values are reported where they are`() {
        assertEquals(
            listOf(
                "unexpected-null-character@8", "control-character-in-input-stream@11",
                "unexpected-character-in-unquoted-attribute-value@19",
                "StartTag(name=p, selfClosing=false, attributes={a=xy\uFFFDzw\u0001v, b=st=u})@21", "EOF@22"
            ),
            trace("<p a=\"xy\u0000zw\u0001v\" b=st=u>")
        )
    }

    @Test
    fun `dashes and less-than signs inside a comment stay in its data`() {
        assertEquals(
            listOf("unexpected-null-character@16", "Comment(data=ab-cd<!ef--g\uFFFDh)@20", "x@21", "EOF@22"),
            trace("<!--ab-cd<!ef--g\u0000h-->x")
        )
    }

    @Test
    fun `tree construction reports an error for a character of a run at its own position`() {
        // In a formatting element in a table, each character is foster parented with a parse error of its own
        val parser = HTMLParser()
        parser.parse("<!DOCTYPE html><table><b>xyz</b></table>")

        assertEquals(listOf(24, 25, 26, 27), parser.errors.take(4).map { it.position })
    }

    @Test
    fun `only the first line feed after a pre start tag is ignored`() {
        assertEquals(
            "\n\nab",
            HTMLParser().parse("<pre>\r\n\n\r\nab").findChildElement("html")!!.findChildElement("body")!!
                .findChildElement("pre")!!.children.single().data
        )
    }

    @Test
    fun `a run includes its first character`() {
        val runs = mutableListOf<String>()
        val tokens = trace("ab\u0001cd&amp;e\uD83D\uDE00f\u0000g", onCharacterRun = { input, start, end ->
            runs += input.substring(start, end)
            true
        })

        assertEquals(listOf("ab", "cd", "e", "f", "g"), runs)
        assertEquals(
            listOf(
                "control-character-in-input-stream@2", "U+1@2", "&@10", "U+1F600@11",
                "unexpected-null-character@14", "U+0@14", "EOF@16"
            ),
            tokens
        )
    }

    @Test
    fun `the rest of a run can be taken at any of its characters`() {
        for (taken in 0..4) {
            var rest = ""
            val tokens = trace("abcd\r\n<", onCharacterRun = { input, start, end ->
                (start == taken).also { if (it) rest = input.substring(start, end) }
            })
            val emitted = listOf("a@0", "b@1", "c@2", "d@3", "U+A@4").take(taken)

            assertEquals("abcd\n".drop(taken), rest)
            assertEquals(emitted + listOf("eof-before-tag-name@6", "<@6", "EOF@6"), tokens)
        }
    }

    @Test
    fun `the end of the input ends a run in every text state`() {
        for (state in TokenizerStateType.entries) {
            assertEquals(listOf("EOF@0"), trace("", state), "$state")
            assertEquals(listOf("a@0", "EOF@1"), trace("a", state), "$state")
            assertEquals(listOf("a@0", "U+A@1", "U+A@2", "EOF@3"), trace("a\r\n\r", state), "$state")
        }
        for (script in listOf("<!--a", "<!--<script>a")) {
            assertEquals(
                listOf("a@${script.length - 1}", "eof-in-script-html-comment-like-text@${script.length}", "EOF@${script.length}"),
                trace(script, TokenizerStateType.SCRIPT_DATA).takeLast(3)
            )
        }
        assertEquals(listOf("a@9", "eof-in-cdata@10", "EOF@10"), trace("<![CDATA[a", isForeign = true))
    }
}
