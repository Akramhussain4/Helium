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

import com.theakram.helium.tree.TreeNode

private val INPUT_TYPES = setOf(
    "hidden", "text", "search", "tel", "url", "email", "password", "date", "month", "week", "time", "datetime-local",
    "number", "range", "color", "checkbox", "radio", "file", "submit", "image", "reset", "button"
)

/** The keyword for the state of an input element's type attribute. */
internal fun TreeNode.inputType(): String =
    attribute("type")?.asciiLowercase()?.takeIf { it in INPUT_TYPES } ?: "text"

/**
 * An input element's value after value sanitization, except for range and color, which always have some value.
 *
 * Spec: https://html.spec.whatwg.org/multipage/input.html#value-sanitization-algorithm
 */
internal fun TreeNode.inputValue(): String {
    val value = attribute("value") ?: return ""
    return when (val type = inputType()) {
        "text", "search", "tel", "password" -> value.withoutNewlines()
        "url" -> value.withoutNewlines().trim(::isAsciiWhitespace)
        "email" ->
            if (has("multiple")) value.split(',').joinToString(",") { it.trim(::isAsciiWhitespace) }
            else value.withoutNewlines().trim(::isAsciiWhitespace)
        "number" -> if (isValidNumber(value)) value else ""
        "date", "month", "week", "time", "datetime-local" -> if (isValidDateTime(value, type)) value else ""
        else -> value
    }
}

private fun String.withoutNewlines(): String = filter { it != '\n' && it != '\r' }

/** A textarea's text, joined because it can have more than one text node. */
internal fun TreeNode.textareaValue(): String =
    children.filter { it.isText }.joinToString("") { it.data.orEmpty() }

/**
 * Whether an email input is empty or has a valid address, or with the multiple attribute a list of them.
 *
 * Spec: https://html.spec.whatwg.org/multipage/input.html#valid-e-mail-address
 */
internal fun TreeNode.hasValidEmail(): Boolean {
    val value = inputValue()
    if (value.isEmpty()) return true
    return if (has("multiple")) value.split(',').all(::isValidEmail) else isValidEmail(value)
}

private fun isValidEmail(address: String): Boolean {
    val at = address.indexOf('@')
    if (at < 1) return false
    if (!address.substring(0, at).all { it.isAsciiLetterOrDigit() || it in ".!#$%&'*+/=?^_`{|}~-" }) return false
    return address.substring(at + 1).split('.').all { label ->
        label.length in 1..63 && label.all { it.isAsciiLetterOrDigit() || it == '-' } &&
            label.first() != '-' && label.last() != '-'
    }
}

private fun Char.isAsciiLetterOrDigit(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9'

/**
 * Whether an input element's value is between its min and max, or null if it has no range limitations. An empty value
 * is not out of range.
 *
 * Spec: https://html.spec.whatwg.org/multipage/input.html#the-min-and-max-attributes
 */
internal fun TreeNode.isWithinLimits(): Boolean? {
    if (htmlName != "input") return null
    val type = inputType()
    val min = attribute("min")?.let { convertToNumber(it, type) }
    val max = attribute("max")?.let { convertToNumber(it, type) }
    return when (type) {
        // Numbers are compared as the doubles that the spec parses them to
        "number" -> isWithin(convertToNumber(inputValue(), type)?.double, min?.double, max?.double)
        "date", "month", "week", "datetime-local" -> isWithin(convertToNumber(inputValue(), type), min, max)
        "time" -> isWithin(convertToNumber(inputValue(), type), min, max, isPeriodic = true)

        // Sanitization moves the value between the limits, unless there is nothing between them. It can't move a
        // valid number that is too large for a double.
        "range" -> {
            val value = attribute("value").orEmpty()
            (min?.double ?: 0.0) <= (max?.double ?: 100.0) || (isValidNumber(value) && parseNumber(value) == null)
        }

        else -> null
    }
}

private fun <T : Comparable<T>> isWithin(value: T?, min: T?, max: T?, isPeriodic: Boolean = false): Boolean? = when {
    min == null && max == null -> null
    value == null -> true
    // A reversed range, such as 22:00 to 06:00
    isPeriodic && min != null && max != null && max < min -> value >= min || value <= max
    else -> (min == null || value >= min) && (max == null || value <= max)
}

/**
 * Whether an input element's value is between two steps, or null if the step has too many digits to tell. Decimals are
 * taken as written, so that 0.3 is a multiple of 0.1.
 *
 * Spec: https://html.spec.whatwg.org/multipage/input.html#the-step-attribute
 */
internal fun TreeNode.hasStepMismatch(): Boolean? {
    val type = inputType()
    val scale = when (type) {
        "date" -> 86_400_000L
        "week" -> 604_800_000L
        "time", "datetime-local" -> 1000L
        "month", "number", "range" -> 1L
        else -> return false
    }
    // Without a min the steps start at the value itself
    val min = attribute("min")?.let { convertToNumber(it, type) }
    if (min == null && type != "range") return false

    val stepAttribute = attribute("step")
    if (stepAttribute?.asciiLowercase() == "any") return false
    val defaultStep = if (type == "time" || type == "datetime-local") "60" else "1"
    val step = (stepAttribute?.let(::parseNumber)?.takeIf { it.double > 0 } ?: Decimal(defaultStep)) * scale

    if (type == "range") {
        // Sanitization moves the value to a step, which fails only if there is none between 0 and max
        if (min != null || isWithinLimits() == false) return false
        val base = attribute("value")?.let(::parseNumber) ?: return false
        val max = attribute("max")?.let(::parseNumber) ?: Decimal("100")
        return base.mod(step)?.let { it > max }
    }
    val value = convertToNumber(inputValue(), type) ?: return false
    return (value - min!!).mod(step)?.let { !it.isZero }
}

private fun convertToNumber(input: String, type: String): Decimal? = when (type) {
    "number", "range" -> parseNumber(input)
    "date", "month", "week", "time", "datetime-local" -> DateTimeParser(input).parse(type)
    else -> null
}
