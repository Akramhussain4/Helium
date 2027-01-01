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
 * Whether an element whose content language is [language], or "" if it is unknown, matches `:lang([range])`.
 *
 * https://drafts.csswg.org/selectors-4/#the-lang-pseudo
 */
internal fun languageMatches(range: String, language: String): Boolean {
    if (range.isEmpty() || language.isEmpty()) return range.isEmpty() && language.isEmpty()
    val rangeSubtags = extlangForm(range, isRange = true) ?: return false
    val languageSubtags = extlangForm(language, isRange = false) ?: return false
    return extendedFilter(rangeSubtags, languageSubtags)
}

/** https://www.rfc-editor.org/rfc/rfc4647#section-3.3.2 */
private fun extendedFilter(range: List<String>, tag: List<String>): Boolean {
    if (range[0] != "*" && range[0] != tag[0]) return false
    var next = 1
    // Step 3.A is not needed, as a range with a wildcard after the first subtag is not well-formed
    for (i in 1 until range.size) {
        while (true) {
            if (next == tag.size) return false
            val subtag = tag[next++]
            if (subtag == range[i]) break
            if (subtag.length == 1) return false
        }
    }
    return true
}

/**
 * The lowercase subtags of the extlang form of [tag], or null if it is not well-formed or repeats a variant or a
 * singleton. Unregistered subtags are fine: the spec says that `:lang(qq)` could match. A range may start with `*`.
 *
 * https://www.rfc-editor.org/rfc/rfc5646#section-4.5
 */
private fun extlangForm(tag: String, isRange: Boolean): List<String>? {
    val isWildcard = isRange && (tag == "*" || tag.startsWith("*-"))
    // Before lowercasing, which turns the Kelvin sign into a k
    for (i in (if (isWildcard) 1 else 0) until tag.length) {
        val char = tag[i]
        if (char !in 'a'..'z' && char !in 'A'..'Z' && char !in '0'..'9' && char != '-') return null
    }

    val lowercaseTag = tag.lowercase()
    if (lowercaseTag in LanguageSubtags.irregularTags) return lowercaseTag.split('-')
    val subtags = (LanguageSubtags.preferredTags[lowercaseTag] ?: lowercaseTag).split('-')
    if (subtags[0] == "x") return subtags.takeIf { isPrivateUse(it, 0) }

    var language = subtags[0]
    if (!isWildcard && (language.length !in 2..8 || !language.isLetters())) return null
    var position = 1
    val form = ArrayList<String>(subtags.size + 1)

    if (isWildcard || language.length <= 3) {
        while (position <= 3 && position < subtags.size && subtags[position].let { it.length == 3 && it.isLetters() }) {
            form += subtags[position++]
        }
    }
    // An extlang is only registered for use after its prefix, so the "ase" of "he-ase" is not replaced
    if (form.isNotEmpty() && LanguageSubtags.extlangPrefixes[form[0]] == language) language = form.removeAt(0)
    language = LanguageSubtags.preferredLanguages[language] ?: language
    form.add(0, language)
    LanguageSubtags.extlangPrefixes[language]?.let { form.add(0, it) }

    if (position < subtags.size && subtags[position].let { it.length == 4 && it.isLetters() }) {
        form += subtags[position++]
    }
    if (position < subtags.size && isRegion(subtags[position])) {
        val region = subtags[position++]
        form += LanguageSubtags.preferredRegions[region] ?: region
    }

    val variants = HashSet<String>()
    while (position < subtags.size && isVariant(subtags[position])) {
        val variant = subtags[position++]
        if (!variants.add(variant)) return null
        form += LanguageSubtags.preferredVariants[variant] ?: variant
    }

    val extensions = ArrayList<List<String>>()
    while (position < subtags.size && subtags[position].length == 1 && subtags[position] != "x") {
        val start = position++
        while (position < subtags.size && subtags[position].length in 2..8) position++
        if (position == start + 1 || extensions.any { it[0] == subtags[start] }) return null
        extensions += subtags.subList(start, position)
    }
    extensions.sortBy { it[0] }
    extensions.forEach { form += it }

    if (position < subtags.size) {
        if (!isPrivateUse(subtags, position)) return null
        form += subtags.subList(position, subtags.size)
    }
    return form
}

private fun isRegion(subtag: String): Boolean =
    subtag.length == 2 && subtag.isLetters() || subtag.length == 3 && subtag.all { it in '0'..'9' }

private fun isVariant(subtag: String): Boolean =
    subtag.length in 5..8 || subtag.length == 4 && subtag[0] in '0'..'9'

private fun isPrivateUse(subtags: List<String>, start: Int): Boolean {
    if (subtags[start] != "x" || start == subtags.lastIndex) return false
    return (start + 1..subtags.lastIndex).all { subtags[it].length in 1..8 }
}

private fun String.isLetters(): Boolean = all { it in 'a'..'z' }
