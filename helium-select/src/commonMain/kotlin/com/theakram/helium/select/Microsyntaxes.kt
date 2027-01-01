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

internal fun isAsciiWhitespace(c: Char): Boolean = c == ' ' || c == '\t' || c == '\n' || c == '\u000C' || c == '\r'

/** Spec: https://html.spec.whatwg.org/multipage/common-microsyntaxes.html#valid-floating-point-number */
internal fun isValidNumber(input: String): Boolean {
    var position = if (input.startsWith('-')) 1 else 0
    val integerEnd = input.skipDigits(position)
    if (input.getOrNull(integerEnd) == '.') {
        position = input.skipDigits(integerEnd + 1)
        if (position == integerEnd + 1) return false
    } else {
        if (integerEnd == position) return false
        position = integerEnd
    }
    if (input.getOrNull(position) == 'e' || input.getOrNull(position) == 'E') {
        position++
        if (input.getOrNull(position) == '-' || input.getOrNull(position) == '+') position++
        val exponentEnd = input.skipDigits(position)
        if (exponentEnd == position) return false
        position = exponentEnd
    }
    return position == input.length
}

// More than any number of digits a string can have
private const val MAX_EXPONENT = 10_000_000_000L

/**
 * Parses the number [input] starts with. Returns null if there is none or it is too large for a double.
 *
 * Spec: https://html.spec.whatwg.org/multipage/common-microsyntaxes.html#rules-for-parsing-floating-point-number-values
 */
internal fun parseNumber(input: String): Decimal? {
    var position = input.skipWhitespace()
    val isNegative = input.getOrNull(position) == '-'
    if (isNegative || input.getOrNull(position) == '+') position++

    val integerEnd = input.skipDigits(position)
    val integer = input.substring(position, integerEnd)
    position = integerEnd
    var fraction = ""
    if (input.getOrNull(position) == '.') {
        position = input.skipDigits(integerEnd + 1)
        fraction = input.substring(integerEnd + 1, position)
    }
    if (integer.isEmpty() && fraction.isEmpty()) return null

    var exponent = 0L
    if (input.getOrNull(position) == 'e' || input.getOrNull(position) == 'E') {
        position++
        val isExponentNegative = input.getOrNull(position) == '-'
        if (isExponentNegative || input.getOrNull(position) == '+') position++
        for (i in position until input.skipDigits(position)) {
            exponent = minOf(exponent * 10 + (input[i] - '0'), MAX_EXPONENT)
        }
        if (isExponentNegative) exponent = -exponent
    }

    // Doubles go from about 1e-324 to 1e308
    val digits = (integer + fraction).trimStart('0')
    val magnitude = exponent - fraction.length + digits.length
    if (digits.isEmpty() || magnitude < -400) return Decimal("")
    if (magnitude > 400) return null
    val number = Decimal(digits, (exponent - fraction.length).toInt(), isNegative)
    return when {
        number.double.isInfinite() -> null
        number.double == 0.0 -> Decimal("")
        else -> number
    }
}

/**
 * Parses [input] as a non-negative integer, ignoring what follows it. One too large for an Int gives [Int.MAX_VALUE].
 *
 * Spec: https://html.spec.whatwg.org/multipage/common-microsyntaxes.html#rules-for-parsing-non-negative-integers
 */
internal fun parseNonNegativeInteger(input: String): Int? {
    var position = input.skipWhitespace()
    val isNegative = input.getOrNull(position) == '-'
    if (isNegative || input.getOrNull(position) == '+') position++
    val end = input.skipDigits(position)
    if (end == position) return null
    var value = 0L
    for (i in position until end) value = minOf(value * 10 + (input[i] - '0'), Int.MAX_VALUE.toLong())
    return if (isNegative && value != 0L) null else value.toInt()
}

private fun String.skipWhitespace(): Int {
    var position = 0
    while (position < length && isAsciiWhitespace(this[position])) position++
    return position
}

private fun String.skipDigits(start: Int): Int {
    var position = start
    while (position < length && this[position] in '0'..'9') position++
    return position
}

/** An exact decimal number, [digits] times ten to the power of [exponent]. Zero has no digits. */
internal class Decimal(digits: String, exponent: Int = 0, isNegative: Boolean = false) : Comparable<Decimal> {
    private val digits = digits.trimStart('0').trimEnd('0')
    private val exponent =
        if (this.digits.isEmpty()) 0 else exponent + digits.length - digits.trimEnd('0').length
    private val isNegative = isNegative && this.digits.isNotEmpty()

    val isZero: Boolean
        get() = digits.isEmpty()

    /** The nearest double. */
    val double: Double by lazy(LazyThreadSafetyMode.NONE) {
        // As 0.ddd with its own exponent, so that no platform has to deal with huge exponents
        if (isZero) 0.0 else "${if (isNegative) "-" else ""}0.${digits}e${exponent + digits.length}".toDouble()
    }

    override fun compareTo(other: Decimal): Int {
        if (isNegative != other.isNegative) return if (isNegative) -1 else 1
        val result = when {
            isZero || other.isZero -> digits.length.compareTo(other.digits.length)
            else -> compareValuesBy(this, other, { it.exponent + it.digits.length }, { it.digits })
        }
        return if (isNegative) -result else result
    }

    operator fun minus(other: Decimal): Decimal {
        val lowest = minOf(exponent, other.exponent)
        var first = digitsDownTo(lowest)
        var second = other.digitsDownTo(lowest)
        // One more digit than the longer one, for the carry
        val length = maxOf(first.length, second.length) + 1
        first = first.padStart(length, '0')
        second = second.padStart(length, '0')
        val isSwapped = first < second
        if (isSwapped) first = second.also { second = first }

        val sign = if (isNegative == other.isNegative) -1 else 1
        val result = CharArray(length)
        var carry = 0
        for (i in length - 1 downTo 0) {
            val sum = (first[i] - '0') + sign * (second[i] - '0') + carry
            result[i] = '0' + sum.mod(10)
            carry = sum.floorDiv(10)
        }
        return Decimal(result.concatToString(), lowest, if (isSwapped) !other.isNegative else isNegative)
    }

    operator fun times(factor: Long): Decimal = Decimal(multiplyAndAdd(digits, factor, 0), exponent, isNegative)

    /** What is left over after dividing by [divisor], never negative. Null if [divisor] has more than 17 digits. */
    fun mod(divisor: Decimal): Decimal? {
        if (divisor.digits.length > 17) return null
        val divisorDigits = divisor.digits.toLong()
        val lowest = minOf(exponent, divisor.exponent)
        // The digits below the divisor's last one are always left over
        val belowDivisor = divisor.exponent - lowest
        val all = digitsDownTo(lowest).padStart(belowDivisor, '0')
        var remainder = 0L
        for (i in 0 until all.length - belowDivisor) remainder = (remainder * 10 + (all[i] - '0')) % divisorDigits
        val result = Decimal(remainder.toString() + all.takeLast(belowDivisor), lowest)
        return if (isNegative && !result.isZero) divisor - result else result
    }

    private fun digitsDownTo(lowest: Int): String = if (isZero) "" else digits + "0".repeat(exponent - lowest)
}

private fun multiplyAndAdd(digits: String, factor: Long, addend: Long): String {
    val result = StringBuilder()
    var carry = addend
    for (digit in digits.reversed()) {
        carry += (digit - '0') * factor
        result.append('0' + (carry % 10).toInt())
        carry /= 10
    }
    return carry.toString() + result.reverse()
}

/** Whether [input] is a valid string for an input of [type]. Unlike min and max, a value can't be finer than 1 ms. */
internal fun isValidDateTime(input: String, type: String): Boolean =
    input.substringAfter('.', "").length <= 3 && DateTimeParser(input).parse(type) != null

// The Gregorian calendar repeats after 400 years
private const val SECONDS_IN_CYCLE = 146_097 * 86_400L

/** Spec: https://html.spec.whatwg.org/multipage/common-microsyntaxes.html#dates-and-times */
internal class DateTimeParser(private val input: String) {
    private var position = 0
    // A year can have any number of digits, so it is split into the 400 year cycle and the year in it
    private var cycle = ""
    private var year = 0
    private var month = 0
    private var days = 0
    private var seconds = 0
    private var fraction = ""

    /**
     * Parses the whole input as a string of the input element's [type], and returns the number the spec converts it to,
     * months for a month and milliseconds for the others. All but times count from year -400 instead of 1970.
     */
    fun parse(type: String): Decimal? {
        val isParsed = when (type) {
            "month" -> parseMonth()
            "date" -> parseDate()
            "week" -> parseWeek()
            "time" -> parseTime()
            else -> parseDate() && (skip('T') || skip(' ')) && parseTime()
        }
        if (!isParsed || position != input.length) return null
        if (type == "month") return Decimal(multiplyAndAdd(cycle, 400 * 12, year * 12L + month))
        val allSeconds = multiplyAndAdd(cycle, SECONDS_IN_CYCLE, days * 86_400L + seconds)
        return Decimal(allSeconds + fraction, 3 - fraction.length)
    }

    private fun parseYear(): Boolean {
        val digits = takeDigits()
        if (digits.length < 4 || digits.all { it == '0' }) return false
        val quotient = StringBuilder()
        var remainder = 0
        for (digit in digits) {
            remainder = remainder * 10 + (digit - '0')
            quotient.append('0' + remainder / 400)
            remainder %= 400
        }
        cycle = quotient.toString()
        year = remainder + 400
        return true
    }

    private fun parseMonth(): Boolean {
        if (!parseYear() || !skip('-')) return false
        month = parseTwoDigits(1..12) ?: return false
        return true
    }

    private fun parseDate(): Boolean {
        if (!parseMonth() || !skip('-')) return false
        val firstDay = dayNumber(year, month, 1)
        val day = parseTwoDigits(1..dayNumber(year, month + 1, 1) - firstDay) ?: return false
        days = firstDay + day - 1
        return true
    }

    private fun parseWeek(): Boolean {
        if (!parseYear() || !skip('-') || !skip('W')) return false
        val firstMonday = firstMonday(year)
        val week = parseTwoDigits(1..(firstMonday(year + 1) - firstMonday) / 7) ?: return false
        days = firstMonday + (week - 1) * 7
        return true
    }

    private fun parseTime(): Boolean {
        val hour = parseTwoDigits(0..23) ?: return false
        if (!skip(':')) return false
        val minute = parseTwoDigits(0..59) ?: return false
        seconds = (hour * 60 + minute) * 60
        if (!skip(':')) return true
        seconds += parseTwoDigits(0..59) ?: return false
        if (!skip('.')) return true
        fraction = takeDigits()
        return fraction.isNotEmpty()
    }

    private fun parseTwoDigits(range: IntRange): Int? {
        val digits = takeDigits()
        return if (digits.length == 2) digits.toInt().takeIf { it in range } else null
    }

    private fun takeDigits(): String {
        val start = position
        position = input.skipDigits(start)
        return input.substring(start, position)
    }

    private fun skip(char: Char): Boolean {
        if (input.getOrNull(position) != char) return false
        position++
        return true
    }

    /** The number of days before a date, for a [month] up to 13. Years start in March here, to end with a leap day. */
    private fun dayNumber(year: Int, month: Int, day: Int): Int {
        val marchYear = if (month > 2) year else year - 1
        val monthsSinceMarch = if (month > 2) month - 3 else month + 9
        return marchYear * 365 + marchYear / 4 - marchYear / 100 + marchYear / 400 +
            (153 * monthsSinceMarch + 2) / 5 + day - 1
    }

    /** The Monday that starts week 1 of [year], which is the week with January 4. */
    private fun firstMonday(year: Int): Int {
        val january4 = dayNumber(year, 1, 4)
        // Day 0 is March 1 of year 0, a Wednesday
        return january4 - (january4 + 2) % 7
    }
}
