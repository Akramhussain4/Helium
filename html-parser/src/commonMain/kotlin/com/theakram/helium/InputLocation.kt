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
 * A place in the string passed to [HTMLParser.parse] or [HTMLParser.parseFragment], as it was passed. Everything
 * is counted in UTF-16 units, as [String.length] does, so an emoji usually counts as two.
 *
 * @property offset The index in the string. A byte order mark at the start counts, and so do both characters of `\r\n`
 * @property line The number of the line, starting at 1. Each `\n`, `\r\n` and `\r` ends a line
 * @property column The place in the line, starting at 1. A tab counts as one, and so does a byte order mark at the
 * start of the string
 */
@ConsistentCopyVisibility
public data class InputLocation internal constructor(
    val offset: Int,
    val line: Int,
    val column: Int
) {
    override fun toString(): String = "line $line, column $column"
}
