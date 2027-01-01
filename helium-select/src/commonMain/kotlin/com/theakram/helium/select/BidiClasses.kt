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

package com.theakram.helium.select

/**
 * The Bidi_Class of every code point as runs of a length in base 36 and a class: L for L, R for R and AL, and N for all
 * others. Generated from Unicode 18.0.0's DerivedBidiClass.txt, with the classes it gives unassigned code points.
 *
 * Source: https://www.unicode.org/Public/18.0.0/ucd/extracted/DerivedBidiClass.txt
 * Copyright © 1991-2026 Unicode, Inc. Unicode License V3: https://www.unicode.org/license.txt
 */
private const val RUNS =
    "1tNqL6NqL1bN1LaN1L4N1L5NnL1NvL1NchL2N7LeN2LeN5L9N1L3lN4L2N8L1N5L2N1L1N32L1N3wL7N74L1N2L3N1R19N1R1N1R2N1R2N1R3N" +
    "1iR8N1R2N1R1N1RdN1cRyN3R1N2tRfN2R7N2RaNnR1NuRrN2jRbN1mR9N2R4N3R1NoR4N1R9N1R3N1R5N17R3N1gR2N5R9N16R1lN1jL1N1L1N" +
    "4L8N4L1N3L7NaL2NtL1N1mL1N4L4N8L1NkL2NeL2N7L1N2L1N2L2N1lL1N4L2N4L2N2L3N3L1NuL2N3L1NbL2N1lL1N4L5N1L2N4L1NkL2NdL1" +
    "N8L6N1L1N1mL1N2L1N1L4N8L1N5L4NbL2NuL1N1pL1NcL1N11L8N5L1N3L1N1jL1N1L3N5L3N1L4N7L2NbL2NkL7N2L1N1mL1NfL2NkL2NsL2N" +
    "1lL2N4L4N8L1NkL2NtL1N20L1N7L3N1L1N2iL1N2L7N4L1N7L8N2qL1N2L9NbL7N21L2NrL1N1L1N1L5N1fLeN1L5N1L2N5LbN1L10N9L1N2uL" +
    "4N1L6N1L2N2L2NpL2N4L3NgL4NdL1N2L2N6L1NfL1NjjL3N1cLaN2uL1NhrL1NqL2N39L3NtL2NuL2NuL2N1sL2N1L7N8L1N2LbN7L1N1L1NiL" +
    "aN6LgN39L2NyL1N3aL3N4L2N9L1N6L3N4L1N3L2N48LyNnL2N2L1N1mL1N1L7N1L1N1L1N2L8N6LaN2L1N1cL1tNfL4N1cL1N1L4N1dL9NcL2N" +
    "wL4N2L2N1L3N1kL1N1L2N3L1N1L3N1mL8N2L2N48L3N1LdN1L7N4L1N6L1N3L2N5iL1sNcdL1N1L3NbL3NdL3NdL3NdL2N1LeN1L1R2pN3LbN1" +
    "LgNgL29NfL2N1L4N1L2NaL1N1L3N5L6N1L1N1L1N1L1N4L1NbL2N4L5N5L4N2LgN15L3N4LbqN1xLqN1L44NmLbNlL1oN26LciN1L9fN74LhgN" +
    "2L3uN6dL6N4L3N7L7N3jL1N2oL3iN2L4NsLqN1L2hNcL5yNqLlN3LpN9L4N2L1N5L2N5L3N2hL4N3L1N2iL1N5gL12N9L1N19L2N1dLgNsL3N1" +
    "eLfNcL4N4nL4N2rL2NvL1N534L1sNh3kL1jN92L3N2nLhNuL2N28L2NeLyN2uL1N3dL1N3L1N4L1NpL2N1L5NbL2N1mL4N24L2NqLiNdL1N12L" +
    "8NpLbN1aL3N1cL1N2L4N2L2N13L1N1vL6N2L2N2L2NcL1N8L1N1bL1N1fL1N1L3N2L2N5L2N1L1N16L2N8L1N37L2N3dL1N2L1N4L1Nfn3L1R1" +
    "NaR1N49RgNa3RiN1sR2N1iR14NdRtN6L1fN1LjN1L4N4L3zR1N1LwNqL6NqLbN3eL7N1L7N1LgN75L1N1qL25N3LdN3L1N2kL1N6aLsN3eL5Nw" +
    "5L7zR1N69R3N1R2N5R4N14R3N4R1N4lR2N2aR7NdgR4N8RaN6RaNvR6N6pRvN18R2NuReNnRgN1yRbN1dR4N3eR1L1N1iLfNbLkNaL1N2L2NaL" +
    "3N1dL4N2L2N7L1N1pL3N10L5N1L8N1qL1NcL2N1gL9NaL4N2L1N2nL3N2L1N1L2N6L1N2L1N4dL1N3L8NlL2N1lL2N3L1N11L7N3L5N1yL6NdL" +
    "1N1L1N1L1NeL2N2dL8N2L3N1L1NnL1N2cL6N1L1N4L2N1L2N6mL4N6L2N1L2NrL2N2dL8N2L1N1L2NvLdN1qL1N1L1N2L6N1L1N2tL1N1L1N2L" +
    "4N1L5N77L9N1L2N74L2N1L1N4L1N40L4N2L2N4L1NwL6N2L2N14L6N2L4N8L1N9L6N2L3N1aLdN1L2N5iL1N1L3N1L1N5lL7N1L6N2cLmN2L7N" +
    "1L2N1L2N3eL6N3L1N1L2N1L7N1L1N20L2N3L1N1L1N2gL1N76L2NbL2N1gL5N5L1N1L1NnL1N3eLtN40eL1N6LfN8ugLcN3L3N1xcL5N1nL7Nt" +
    "4L1N1rL4N27L1N1L1Nf5kL2N1L4N318L5yNqLdN3Lc4N6LnN1L3N8LxN2L1aN2LnNdcL2N1qL3N9LgN2L7NuL4N1nL2NlL1yNlL2N4jL2fNoaL" +
    "1NpL1NvL1NpL1NvL1NpL1NvL1NpL1NvL1NpL1NaL1eNe8L1jN4L1eN8L1NeL1NmL5N1LfN28LtNyrL7N1LhN2L7N1L2N1L5N2sL1N4gL7NafL1" +
    "N1pL4NfL1NdoL4N72L2N6rL1N2L1N7L2N5L1N7eL5sR7N31R7N145R2N7iR18N4L2sNcLfN2LfN1LfN1L11NaLgNvL1N1mL6N1pL1N4yL6N4aL" +
    "reN2LhN3LdN3L62N1L1N4LcN4LsN4L1kN8LaN6L14N8LuN2LcN4L2NeL9N13L9kN8LeN2LdN3L1zN1L1N3LiN1LdN3LcN5L43N1L2vNsjL2N1e" +
    "keL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL2N1ekeL35uN1bemL2N1ekeL2N1ekeL2N"

private object BidiClasses {
    private val classes: String = RUNS.filter { it in 'A'..'Z' }
    private val starts = IntArray(classes.length)

    init {
        var run = 0
        var start = 0
        var length = 0
        for (c in RUNS) {
            if (c in 'A'..'Z') {
                starts[run++] = start
                start += length
                length = 0
            } else {
                length = length * 36 + c.digitToInt(36)
            }
        }
    }

    operator fun get(codePoint: Int): Char {
        var low = 0
        var high = starts.lastIndex
        while (low < high) {
            val middle = (low + high + 1) / 2
            if (starts[middle] <= codePoint) low = middle else high = middle - 1
        }
        return classes[low]
    }
}

/** Whether the first L, R or AL character of [text] is L, or null if it has none. */
internal fun isFirstStrongLeftToRight(text: String): Boolean? {
    var index = 0
    while (index < text.length) {
        var codePoint = text[index++].code
        if (codePoint in 0xD800..0xDBFF && index < text.length && text[index].isLowSurrogate()) {
            codePoint = 0x10000 + ((codePoint - 0xD800) shl 10) + (text[index++].code - 0xDC00)
        }
        when (BidiClasses[codePoint]) {
            'L' -> return true
            'R' -> return false
        }
    }
    return null
}
