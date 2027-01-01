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
import com.theakram.helium.util.isAsciiAlphaNumeric

/**
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#processing-instruction-target-state
 */
internal data object ProcessingInstructionTarget : TokenizationState() {
    override fun consume(codePoint: Int, tokenizer: Tokenizer): StateTransition {
        return when {
            codePoint.IS(Chars.Tab) ||
            codePoint.IS(Chars.LineFeed) ||
            codePoint.IS(Chars.FormFeed) ||
            codePoint.IS(Chars.Space) ||
            codePoint.IS(Chars.QuestionMark) ||
            codePoint.IS(Chars.GreaterThan) -> {
                val target = tokenizer.tempBuffer.toString()
                if (target.equalsAsciiCaseInsensitive("xml") || target.equalsAsciiCaseInsensitive("xml-stylesheet")) {
                    tokenizer.logParseError("disallowed-processing-instruction-target")
                    tokenizer.convertTemporaryBufferToComment()
                    reconsumeIn(BogusComment)
                } else {
                    tokenizer.createProcessingInstruction(target)
                    reconsumeIn(AfterProcessingInstructionTarget)
                }
            }

            codePoint.isAsciiAlphaNumeric() ||
            codePoint.IS(Chars.HyphenMinus) ||
            codePoint.IS(Chars.LowLine) -> {
                tokenizer.tempBuffer.appendUnicode(codePoint)
                continueInCurrentState()
            }

            codePoint == -1 -> {
                tokenizer.logParseError("eof-in-processing-instruction")
                tokenizer.emitToken(Token.EOF)
                continueInCurrentState()
            }

            else -> {
                tokenizer.logParseError("invalid-processing-instruction-target")
                tokenizer.convertTemporaryBufferToComment()
                reconsumeIn(BogusComment)
            }
        }
    }
}
