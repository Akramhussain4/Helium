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

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LanguageRangesTest {

    private fun assertMatches(range: String, vararg languages: String) {
        for (language in languages) assertTrue(languageMatches(range, language), ":lang($range) with $language")
    }

    private fun assertNoMatch(range: String, vararg languages: String) {
        for (language in languages) assertFalse(languageMatches(range, language), ":lang($range) with $language")
    }

    @Test
    fun `examples of the Selectors spec`() {
        assertMatches("de-DE", "de-DE", "de-DE-1996", "de-Latn-DE", "de-Latf-DE", "de-Latn-DE-1996")
        assertMatches("*-CH", "de-CH", "it-CH", "fr-CH", "rm-CH")
        assertMatches("*-Latn", "sr-Latn", "sr-Latn-RS")
        assertMatches("fr", "fr", "fr-be")
        assertMatches("qq", "qq", "qq-DE")
        assertNoMatch("fr-be", "fr", "fr-FR")
        assertNoMatch("*-CH", "de", "de-DE", "ch")
        assertNoMatch("åå", "åå", "aa")
    }

    @Test
    fun `examples of extended filtering in RFC 4647`() {
        assertMatches("de-DE", "de-de", "de-DE-x-goethe", "de-Latn-DE-1996", "de-Deva-DE")
        assertNoMatch("de-DE", "de", "de-x-DE", "de-Deva")
    }

    @Test
    fun `an untagged element only matches the empty range`() {
        assertMatches("", "")
        assertNoMatch("", "und", "en", "*", " ")
        assertNoMatch("*", "")
        assertNoMatch("en", "")
        assertNoMatch("und", "")
    }

    @Test
    fun `a wildcard matches every tagged language`() {
        assertMatches("*", "und", "en", "de-Latn-DE", "x-foo", "i-default", "hak", "qq")
        assertNoMatch("*", "*", "e", "åå", "en_US")
        assertMatches("und", "und", "UND-Latn")
        assertNoMatch("und", "en")
    }

    @Test
    fun `case is ignored for ASCII letters only`() {
        assertMatches("EN-gb", "en-GB", "EN-GB", "en-latn-gb")
        assertMatches("I-NAVAJO", "nv")
        // U+212A lowercases to k and U+0130 to an i with a dot
        assertNoMatch("ko", "\u212Ao")
        assertNoMatch("\u212Ao", "ko")
        assertNoMatch("it", "\u0130t")
    }

    @Test
    fun `a wildcard is only allowed as the first subtag`() {
        assertNoMatch("de-*-DE", "de-DE", "de-Latn-DE")
        assertNoMatch("de-*", "de", "de-DE")
        assertNoMatch("*-*", "de-DE")
        assertNoMatch("*de", "de")
        assertNoMatch("**", "de")
        assertNoMatch("*-", "de")
        assertNoMatch("en", "*-en", "en-*")
    }

    @Test
    fun `ranges and tags that are not well-formed match nothing`() {
        val illFormed = listOf(
            "e", "e1", "12", "-", "-en", "en-", "en--US", "en_US", " en", "en ", "ninechars", "en-ninechars",
            "en-US-GB", "en-Latn-Cyrl", "en-US-Latn", "en-1996-US", "en-abc-def-ghi-jkl", "abcd-abc", "en-12",
            "en-a", "en-a-b-foo", "en-a-ninechars", "en-x", "en-x-", "en-x-ninechars", "x", "x-", "i-foo",
            "i-default-x",
        )
        for (tag in illFormed) {
            assertNoMatch(tag, tag, "en")
            assertNoMatch("*", tag)
            assertNoMatch("en", tag)
        }
        assertNoMatch("*-a", "en-a-foo", "x-a")
        assertNoMatch("*-x", "en-x-foo")
    }

    @Test
    fun `a repeated variant or singleton makes a tag invalid`() {
        assertNoMatch("de", "de-1996-1996", "de-rozaj-1996-ROZAJ", "de-a-foo-A-bar")
        assertNoMatch("de-1996-1996", "de-1996-1996")
        assertMatches("de", "de-1901-1996", "de-a-foo-foo", "de-x-1996-1996", "de-a-foo-x-a-bar")
    }

    @Test
    fun `singletons are matched but not skipped`() {
        assertMatches("en-a-foo", "en-a-foo", "en-US-a-foo", "en-a-bar-foo")
        assertMatches("en-x-foo", "en-x-foo", "en-x-foo-bar", "en-US-x-foo")
        assertNoMatch("en-US", "en-a-us", "en-x-us")
        assertNoMatch("en-x-foo", "en-a-bar-x-foo")
        assertNoMatch("fr-standard", "fr-x-standard")
        assertMatches("fr-standard", "fr-standard")
    }

    @Test
    fun `extensions are put in order`() {
        assertMatches("en-b-ccc-bbb-a-aaa-x-xyz", "en-a-aaa-b-ccc-bbb-x-xyz")
        assertMatches("en-a-aaa-b-ccc-bbb-X-xyz", "en-b-ccc-bbb-a-aaa-x-xyz")
        assertMatches("en-a-aaa", "en-b-ccc-a-aaa")
        assertNoMatch("en-b-ccc", "en-b-ccc-a-aaa")
        assertNoMatch("en-b-bbb-ccc", "en-b-ccc-bbb")
    }

    @Test
    fun `private use tags`() {
        assertMatches("x-foo", "x-foo", "X-FOO-bar")
        assertMatches("x-foo-1", "x-foo-1")
        assertNoMatch("x-foo", "x-bar", "en-x-foo")
        assertNoMatch("foo", "x-foo")
        assertMatches("art", "art-x-lojban")
    }

    @Test
    fun `languages with an extlang match with and without the prefix`() {
        for (range in listOf("hak-CN", "zh-hak-CN")) {
            assertMatches(range, "hak-CN", "zh-hak-CN", "hak-Hans-CN", "zh-hak-Hans-CN")
            assertNoMatch(range, "zh-CN", "hak", "yue-CN")
        }
        assertMatches("zh", "hak", "zh-hak", "cmn-Hans", "zh-TW")
        assertMatches("zh-CN", "hak-CN")
        assertMatches("*-hak", "hak", "zh-hak")
        assertMatches("zh-cmn-Hans", "cmn-Hans-CN")
        assertMatches("sgn", "ase", "sgn-ase")
        assertNoMatch("hak", "zh", "zh-CN", "zh-yue")
        assertMatches("zh-hak-foo", "zh-hak-foo", "hak-foo")
    }

    @Test
    fun `an extlang after another prefix stays as it is`() {
        assertMatches("iw", "iw-ase-jpan-basiceng")
        assertNoMatch("ase", "iw-ase")
        assertNoMatch("sgn", "iw-ase")
    }

    @Test
    fun `grandfathered tags are replaced`() {
        assertMatches("i-navajo", "i-navajo", "nv", "nv-US")
        assertMatches("nv", "i-navajo")
        assertMatches("tlh", "i-klingon")
        assertMatches("*-gb", "en-GB-oed")
        assertMatches("en-GB-oed", "en-GB-oxendict")
        assertMatches("zh-min-nan", "nan-TW", "zh-nan")
        assertMatches("zh-hakka", "hak-CN")
        assertMatches("jbo", "art-lojban")
        assertNoMatch("art", "art-lojban")
    }

    @Test
    fun `grandfathered tags without a replacement match themselves`() {
        for (tag in listOf("i-default", "i-enochian", "i-mingo", "cel-gaulish", "zh-min")) {
            assertMatches(tag, tag, tag.uppercase())
            assertMatches("*", tag)
        }
        assertMatches("cel", "cel-gaulish")
        assertNoMatch("i", "i-default")
    }

    @Test
    fun `redundant sign language tags are replaced as a whole`() {
        assertMatches("sgn-US", "ase", "sgn-ase", "ase-US")
        assertMatches("ase", "sgn-US")
        assertMatches("sgn-BE-FR", "sfb")
        assertNoMatch("ase", "sgn-US-x-foo")
    }

    @Test
    fun `deprecated subtags are replaced`() {
        assertMatches("he", "iw", "iw-IL")
        assertMatches("iw", "he")
        assertMatches("en-BU", "en-MM")
        assertMatches("*-MM", "en-BU")
        assertMatches("*-DD", "de-DE")
        assertMatches("ja-alalc97", "ja-Latn-hepburn-heploc")
        // Both an extlang and a deprecated language
        assertMatches("apc", "ajp", "ar-ajp", "ar-apc")
    }

    @Test
    fun `subtags in extensions and private use are not replaced`() {
        assertMatches("en-a-bu", "en-a-bu")
        assertNoMatch("en-a-bu", "en-a-mm")
        assertNoMatch("en-x-iw", "en-x-he")
    }

    @Test
    fun `long tags`() {
        val extension = "-foo".repeat(200_000)
        assertMatches("en-a-bar", "en-a$extension-bar")
        assertNoMatch("en-a-bar", "en-a$extension")
        assertNoMatch("en", "en" + "-".repeat(200_000), "e".repeat(200_000))
        val variants = (0 until 50_000).joinToString("") { "-v" + it.toString().padStart(5, '0') }
        assertMatches("en-v49999", "en$variants")
        assertMatches("en$variants", "en$variants")
    }
}
