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

internal enum class TokenType {
    IDENT, FUNCTION, AT_KEYWORD, HASH, STRING, URL, DELIM, NUMBER, PERCENTAGE, DIMENSION, WHITESPACE, CDO, CDC,
    COLON, SEMICOLON, COMMA, OPEN_SQUARE, CLOSE_SQUARE, OPEN_PAREN, CLOSE_PAREN, OPEN_CURLY, CLOSE_CURLY, EOF
}

/**
 * [text] is a name, a string's value, a dimension's unit or the character of a delim. [number] holds the digits of an
 * integer with their sign, and is null for other numbers.
 */
internal class Token(
    val type: TokenType,
    val text: String = "",
    val isId: Boolean = false,
    val number: String? = null
) {
    val hasSign: Boolean get() = number != null && (number[0] == '+' || number[0] == '-')

    /** For a function or an opening bracket, the index of the token that closes it. */
    var end: Int = -1

    fun isDelim(char: Char): Boolean = type == TokenType.DELIM && text.length == 1 && text[0] == char
}

/**
 * Spec: https://drafts.csswg.org/css-syntax-3/#tokenization
 */
internal class Tokenizer(input: String) {
    private val codePoints = preprocess(input)
    private var position = 0
    private val tokens = ArrayList<Token>()

    /**
     * Fails on a bad string, a bad URL and a closing bracket that closes nothing, since no selector can contain them,
     * not even the forgiving ones: https://drafts.csswg.org/css-syntax-3/#typedef-any-value
     */
    fun tokenize(): List<Token> {
        val open = ArrayList<Int>()
        while (true) {
            skipComments()
            if (position >= codePoints.size) break
            val token = nextToken()
            when (token.type) {
                TokenType.FUNCTION, TokenType.OPEN_PAREN, TokenType.OPEN_SQUARE, TokenType.OPEN_CURLY -> {
                    open.add(tokens.size)
                    if (open.size > MAX_NESTING) fail("The selector is nested more than $MAX_NESTING levels deep")
                }
                TokenType.CLOSE_PAREN, TokenType.CLOSE_SQUARE, TokenType.CLOSE_CURLY -> {
                    val start = open.lastOrNull()?.let { tokens[it] }
                    if (start == null || closing(start.type) != token.type) fail("Unmatched '${token.text}'")
                    start.end = tokens.size
                    open.removeAt(open.lastIndex)
                }
                else -> {}
            }
            tokens.add(token)
        }
        for (index in open) tokens[index].end = tokens.size
        tokens.add(Token(TokenType.EOF))
        return tokens
    }

    private fun closing(type: TokenType) = when (type) {
        TokenType.OPEN_SQUARE -> TokenType.CLOSE_SQUARE
        TokenType.OPEN_CURLY -> TokenType.CLOSE_CURLY
        else -> TokenType.CLOSE_PAREN
    }

    private fun peek(offset: Int = 0): Int = codePoints.getOrElse(position + offset) { EOF }

    private fun skipComments() {
        while (peek() == '/'.code && peek(1) == '*'.code) {
            position += 2
            while (position < codePoints.size && !(peek() == '*'.code && peek(1) == '/'.code)) position++
            position = minOf(position + 2, codePoints.size)
        }
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-token
    private fun nextToken(): Token {
        val c = peek()
        return when {
            isWhitespace(c) -> {
                while (isWhitespace(peek())) position++
                Token(TokenType.WHITESPACE)
            }
            isDigit(c) || (c == '+'.code || c == '.'.code || c == '-'.code) && startsNumber() -> numeric()
            c == '"'.code || c == '\''.code -> string()
            c == '#'.code && (isIdent(peek(1)) || isEscape(1)) -> {
                position++
                val isId = startsIdent()
                Token(TokenType.HASH, name(), isId = isId)
            }
            c == '-'.code && peek(1) == '-'.code && peek(2) == '>'.code -> {
                position += 3
                Token(TokenType.CDC)
            }
            startsIdent() -> identLike()
            c == '<'.code && peek(1) == '!'.code && peek(2) == '-'.code && peek(3) == '-'.code -> {
                position += 4
                Token(TokenType.CDO)
            }
            c == '@'.code && startsIdent(1) -> {
                position++
                Token(TokenType.AT_KEYWORD, name())
            }
            else -> {
                position++
                Token(punctuation[c] ?: TokenType.DELIM, buildString { appendCodePoint(c) })
            }
        }
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-numeric-token
    private fun numeric(): Token {
        val start = position
        var isInteger = true
        if (!isDigit(peek()) && peek() != '.'.code) position++
        while (isDigit(peek())) position++
        if (peek() == '.'.code && isDigit(peek(1))) {
            isInteger = false
            position++
            while (isDigit(peek())) position++
        }
        if (peek() == 'e'.code || peek() == 'E'.code) {
            val sign = if (peek(1) == '+'.code || peek(1) == '-'.code) 1 else 0
            if (isDigit(peek(1 + sign))) {
                isInteger = false
                position += 1 + sign
                while (isDigit(peek())) position++
            }
        }
        val number = if (isInteger) text(start, position) else null
        if (startsIdent()) return Token(TokenType.DIMENSION, name(), number = number)
        if (peek() == '%'.code) {
            position++
            return Token(TokenType.PERCENTAGE)
        }
        return Token(TokenType.NUMBER, number = number)
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-ident-like-token
    private fun identLike(): Token {
        val name = name()
        if (peek() != '('.code) return Token(TokenType.IDENT, name)
        position++
        if (name.asciiLowercase() == "url") {
            var next = 0
            while (isWhitespace(peek(next))) next++
            if (peek(next) != '"'.code && peek(next) != '\''.code) {
                position += next
                return url()
            }
        }
        return Token(TokenType.FUNCTION, name)
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-url-token
    private fun url(): Token {
        while (true) {
            val c = peek()
            when {
                c == EOF -> return Token(TokenType.URL)
                c == ')'.code -> {
                    position++
                    return Token(TokenType.URL)
                }
                isWhitespace(c) -> {
                    while (isWhitespace(peek())) position++
                    if (peek() != EOF && peek() != ')'.code) fail("Invalid URL")
                }
                c == '"'.code || c == '\''.code || c == '('.code || isNonPrintable(c) -> fail("Invalid URL")
                isEscape() -> {
                    position++
                    escape()
                }
                c == '\\'.code -> fail("Invalid URL")
                else -> position++
            }
        }
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-string-token
    private fun string(): Token {
        val quote = peek()
        position++
        val value = StringBuilder()
        while (true) {
            val c = peek()
            position++
            when {
                c == quote || c == EOF -> return Token(TokenType.STRING, value.toString())
                c == '\n'.code -> fail("A string can't contain a newline")
                c == '\\'.code -> when (peek()) {
                    EOF -> {}
                    '\n'.code -> position++
                    else -> value.appendCodePoint(escape())
                }
                else -> value.appendCodePoint(c)
            }
        }
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-name
    private fun name(): String = buildString {
        while (true) {
            if (isIdent(peek())) {
                appendCodePoint(peek())
                position++
            } else if (isEscape()) {
                position++
                appendCodePoint(escape())
            } else {
                break
            }
        }
    }

    // https://drafts.csswg.org/css-syntax-3/#consume-escaped-code-point
    private fun escape(): Int {
        val c = peek()
        if (c == EOF) return REPLACEMENT
        if (hexValue(c) < 0) {
            position++
            return c
        }
        var value = 0
        var digits = 0
        while (digits < 6 && hexValue(peek()) >= 0) {
            value = value * 16 + hexValue(peek())
            position++
            digits++
        }
        if (isWhitespace(peek())) position++
        return if (value == 0 || value in 0xD800..0xDFFF || value > 0x10FFFF) REPLACEMENT else value
    }

    private fun isEscape(offset: Int = 0) = peek(offset) == '\\'.code && peek(offset + 1) != '\n'.code

    // https://drafts.csswg.org/css-syntax-3/#would-start-an-identifier
    private fun startsIdent(offset: Int = 0): Boolean {
        if (peek(offset) != '-'.code) return isIdentStart(peek(offset)) || isEscape(offset)
        return isIdentStart(peek(offset + 1)) || peek(offset + 1) == '-'.code || isEscape(offset + 1)
    }

    // https://drafts.csswg.org/css-syntax-3/#starts-with-a-number
    private fun startsNumber(): Boolean {
        val next = if (peek() == '.'.code) 0 else 1
        return isDigit(peek(next)) || peek(next) == '.'.code && isDigit(peek(next + 1))
    }

    private fun text(start: Int, end: Int) = buildString { for (i in start until end) append(codePoints[i].toChar()) }

    private fun fail(message: String): Nothing = throw SelectorSyntaxException(message)

    private companion object {
        const val EOF = -1
        const val REPLACEMENT = 0xFFFD

        /** Parsing and matching recurse once per level, so the nesting is limited. */
        const val MAX_NESTING = 200

        val punctuation = mapOf(
            ':'.code to TokenType.COLON, ';'.code to TokenType.SEMICOLON, ','.code to TokenType.COMMA,
            '['.code to TokenType.OPEN_SQUARE, ']'.code to TokenType.CLOSE_SQUARE,
            '('.code to TokenType.OPEN_PAREN, ')'.code to TokenType.CLOSE_PAREN,
            '{'.code to TokenType.OPEN_CURLY, '}'.code to TokenType.CLOSE_CURLY
        )

        // https://drafts.csswg.org/css-syntax-3/#input-preprocessing
        fun preprocess(input: String): IntArray {
            val result = IntArray(input.length)
            var size = 0
            var i = 0
            while (i < input.length) {
                val c = input[i++]
                result[size++] = when {
                    c == '\r' -> {
                        if (i < input.length && input[i] == '\n') i++
                        '\n'.code
                    }
                    c == '\u000C' -> '\n'.code
                    c == '\u0000' -> REPLACEMENT
                    c.isHighSurrogate() && i < input.length && input[i].isLowSurrogate() ->
                        0x10000 + ((c.code - 0xD800) shl 10) + (input[i++].code - 0xDC00)
                    c.isSurrogate() -> REPLACEMENT
                    else -> c.code
                }
            }
            return result.copyOf(size)
        }

        fun isWhitespace(c: Int) = c == '\n'.code || c == '\t'.code || c == ' '.code

        fun isDigit(c: Int) = c in '0'.code..'9'.code

        fun isNonPrintable(c: Int) = c in 0..8 || c == 0xB || c in 0xE..0x1F || c == 0x7F

        fun hexValue(c: Int) = when (c) {
            in '0'.code..'9'.code -> c - '0'.code
            in 'a'.code..'f'.code -> c - 'a'.code + 10
            in 'A'.code..'F'.code -> c - 'A'.code + 10
            else -> -1
        }

        fun isIdent(c: Int) = isIdentStart(c) || isDigit(c) || c == '-'.code

        // https://drafts.csswg.org/css-syntax-3/#ident-start-code-point
        fun isIdentStart(c: Int) = when {
            c < 0x80 -> c in 'a'.code..'z'.code || c in 'A'.code..'Z'.code || c == '_'.code
            c >= 0x10000 -> true
            else -> c == 0xB7 || c in 0xC0..0xD6 || c in 0xD8..0xF6 || c in 0xF8..0x37D || c in 0x37F..0x1FFF ||
                c == 0x200C || c == 0x200D || c == 0x203F || c == 0x2040 || c in 0x2070..0x218F ||
                c in 0x2C00..0x2FEF || c in 0x3001..0xD7FF || c in 0xF900..0xFDCF || c in 0xFDF0..0xFFFD
        }
    }
}

private fun StringBuilder.appendCodePoint(c: Int) {
    if (c >= 0x10000) {
        append((0xD800 + ((c - 0x10000) shr 10)).toChar())
        append((0xDC00 + ((c - 0x10000) and 0x3FF)).toChar())
    } else {
        append(c.toChar())
    }
}

/** Unlike [lowercase], leaves non-ASCII letters alone: the Kelvin sign must not become a `k`. */
internal fun String.asciiLowercase(): String {
    if (none { it in 'A'..'Z' }) return this
    return buildString(length) { for (c in this@asciiLowercase) append(if (c in 'A'..'Z') c + 32 else c) }
}
