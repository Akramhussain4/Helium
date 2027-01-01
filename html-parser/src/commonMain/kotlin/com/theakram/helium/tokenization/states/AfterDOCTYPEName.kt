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

package com.theakram.helium.tokenization.states

import com.theakram.helium.util.appendUnicode
import com.theakram.helium.tokenization.Token
import com.theakram.helium.tokenization.Tokenizer
import com.theakram.helium.tokenization.util.IS
import com.theakram.helium.util.Chars
import com.theakram.helium.util.equalsAsciiCaseInsensitive

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#after-doctype-name-state
 */
internal data object AfterDOCTYPEName : TokenizationState() {

    override fun consume(codePoint: Int, tokenizer: Tokenizer): StateTransition {
        val builder = tokenizer.docTypeBuilder

        return when {
            codePoint.IS(Chars.Tab) || codePoint.IS(Chars.LineFeed) ||
            codePoint.IS(Chars.FormFeed) || codePoint.IS(Chars.Space) -> {
                continueInCurrentState()
            }

            codePoint.IS(Chars.GreaterThan) -> {
                tokenizer.emitDocType()
                switchTo(Data)
            }

            codePoint == -1 -> {
                tokenizer.logParseError("eof-in-doctype")
                builder.forceQuirks = true
                tokenizer.emitDocType()
                tokenizer.emitToken(Token.EOF)
                continueInCurrentState()
            }

            else -> {
                val next6 = tokenizer.peekNextChars(5)
                val keyword = StringBuilder(2).appendUnicode(codePoint).append(next6).toString()

                when {
                    keyword.equalsAsciiCaseInsensitive("PUBLIC") -> {
                        tokenizer.currentPosition += 5
                        switchTo(AfterDOCTYPEPublicKeyword)
                    }
                    keyword.equalsAsciiCaseInsensitive("SYSTEM") -> {
                        tokenizer.currentPosition += 5
                        switchTo(AfterDOCTYPESystemKeyword)
                    }
                    else -> {
                        tokenizer.logParseError("invalid-character-sequence-after-doctype-name")
                        builder.forceQuirks = true
                        reconsumeIn(BogusDOCTYPE)
                    }
                }
            }
        }
    }
}
