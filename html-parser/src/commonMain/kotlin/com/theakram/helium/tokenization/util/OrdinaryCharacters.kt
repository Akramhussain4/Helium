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

package com.theakram.helium.tokenization.util

import com.theakram.helium.util.isAsciiWhitespace
import com.theakram.helium.util.isControl

/**
 * The characters that a state's "Anything else" entry handles and that are not parse errors in the input stream. A
 * state can process a run of them at once, since it would do the same for each one and stay in the state.
 *
 * Characters can be left out without changing the result, since the state then processes them one at a time. That is
 * done for NULL, and for everything from the surrogates up, so that a run has one UTF-16 unit per code point.
 *
 * @param otherEntries the ASCII characters that the state has other entries for
 */
internal class OrdinaryCharacters(otherEntries: String) {

    private val isOrdinaryAscii = BooleanArray(0x80) { codePoint ->
        codePoint.toChar() !in otherEntries && (!codePoint.isControl() || codePoint.isAsciiWhitespace())
    }

    /** The end of the run of ordinary characters that starts at [start] in [input], which is [start] if there is none. */
    fun endOfRun(input: String, start: Int): Int {
        var index = start
        while (index < input.length && isOrdinary(input[index].code)) index++
        return index
    }

    // U+0080 to U+009F are controls
    private fun isOrdinary(codeUnit: Int): Boolean =
        if (codeUnit < 0x80) isOrdinaryAscii[codeUnit] else codeUnit in 0xA0..0xD7FF

    companion object {
        const val ASCII_UPPER_ALPHAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        const val WHITESPACE = "\t\n\u000C "
    }
}
