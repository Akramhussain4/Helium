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

package com.theakram.helium

/**
 * Finds where positions of the parser are in [input]. A position is an index into the input the tokenizer reads:
 * [input] from [start], with its newlines normalized.
 *
 * It goes through [input] once for each kind of newline, however many positions it locates, and not before the first
 * one. Positions may go back, but not to a line before that of an earlier one.
 */
internal class InputLocator(private val input: String, start: Int) {

    /** What to add to a position on the current line to get its offset: [start] and one for each `\r\n` before it. */
    private var shift = start
    private var line = 1
    private var lineStart = 0

    // The first ones from lineStart on, or Int.MAX_VALUE if there are none, once locate has searched for them
    private var nextLineFeed = -1
    private var nextCarriageReturn = -1

    fun locate(position: Int): InputLocation {
        while (true) {
            if (nextLineFeed < lineStart) nextLineFeed = indexFromLineStart('\n')
            if (nextCarriageReturn < lineStart) nextCarriageReturn = indexFromLineStart('\r')
            val lineEnd = minOf(nextLineFeed, nextCarriageReturn)
            val offset = position + shift
            // A newline is part of the line that it ends
            if (offset <= lineEnd) return InputLocation(offset, line, column = offset - lineStart + 1)

            if (nextLineFeed == nextCarriageReturn + 1) {
                shift++
                lineStart = lineEnd + 2
            } else {
                lineStart = lineEnd + 1
            }
            line++
        }
    }

    private fun indexFromLineStart(char: Char): Int {
        val index = input.indexOf(char, lineStart)
        return if (index == -1) Int.MAX_VALUE else index
    }
}
