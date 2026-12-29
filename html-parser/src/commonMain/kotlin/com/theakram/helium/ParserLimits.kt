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
 * The most an [HTMLParser] parses before it throws a [ParserLimitExceededException], for HTML from sources you don't
 * trust. There are no limits by default, as in the HTML spec. A limit never changes a tree: parsing either gives the
 * same tree as without it, or fails.
 *
 * Set [maxNodes] to keep a parse from running out of memory. The spec's algorithm can copy what it has parsed many
 * times, so neither of the other limits does: 1,200 characters of `<select>` elements nested in templates in each
 * other's options can fill a 1 GB heap at a depth of less than 100. [maxDepth] stops trees too deep for code that goes
 * through them recursively, and parsing work that grows with the depth.
 *
 * Pass the limits by name, since more may be added.
 *
 * @property maxInputLength the most UTF-16 code units the input can have, which is what [String.length] counts: a line
 * break written as `\r\n` counts as two, and so does a character outside the Basic Multilingual Plane, such as an
 * emoji. It is checked before parsing starts. The default, [Int.MAX_VALUE], is no limit.
 * @property maxDepth the most elements that can be nested in each other. An element's depth is the number of elements
 * on the path to it, itself included, so a document's html element has depth 1, its body 2 and a `<p>` in that 3.
 * Elements the parser adds, SVG and MathML elements, and elements without content, such as `<br>`, count like any
 * other. An element in a template's contents is one deeper than the template. Text, comments and other nodes don't
 * count. For [HTMLParser.parseFragment], the depth starts at 1 for the elements in the fragment it returns, wherever
 * the target is. Elements are checked where the input's tags first put them, even if the parser moves or removes them
 * later, and all elements where they end up. The default, [Int.MAX_VALUE], is no limit.
 * @property maxNodes the most nodes that a parse can create. Elements, text, comments, processing instructions and the
 * doctype each count as one, and so does each attribute of an element. A run of text counts once, however long it is,
 * but a copy of it counts one more for every 100 UTF-16 code units. Nodes the parser adds itself count, and so do nodes
 * it creates and then replaces or drops, including every copy it makes of a formatting element, of an option of a
 * `<select multiple>` or of a selected option's contents, so the tree can have fewer nodes than were counted.
 * Documents and document fragments, such as a template's contents, don't count, and neither does the html element that
 * [HTMLParser.parseFragment] parses in, although attributes that `<html>` tags add to it do. Parsing stops before
 * creating a node too many. Changes made to the tree after it was parsed don't count. The default, [Int.MAX_VALUE], is
 * no limit.
 * @throws IllegalArgumentException if a limit is less than 1
 */
// To add a limit, add a parameter with a default value at the end, and keep the constructor without it, and with its
// default values, as a secondary one that is @Deprecated with DeprecationLevel.HIDDEN, for code compiled against it.
public class ParserLimits(
    public val maxInputLength: Int = Int.MAX_VALUE,
    public val maxDepth: Int = Int.MAX_VALUE,
    public val maxNodes: Int = Int.MAX_VALUE
) {
    init {
        require(maxInputLength >= 1) { "maxInputLength must be at least 1, but is $maxInputLength" }
        require(maxDepth >= 1) { "maxDepth must be at least 1, but is $maxDepth" }
        require(maxNodes >= 1) { "maxNodes must be at least 1, but is $maxNodes" }
    }
}
