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

/*
 * The tables of web-platform-tests dom/nodes/selectors.js
 * at commit dba3b9d1682d330b2843515602966e70614b38ef
 */

internal const val TEST_QSA = 0x01
internal const val TEST_FIND = 0x04
internal const val TEST_MATCH = 0x10

/** [exclude] names the contexts the selector isn't tested in, and [expect] the IDs of the matches in tree order. */
internal class WptSelector(
    val name: String,
    val selector: String,
    val expect: List<String> = emptyList(),
    val exclude: List<String> = emptyList(),
    val unexpected: List<String> = emptyList(),
    val ctx: String? = null,
    val testType: Int = TEST_QSA
)

internal val invalidSelectors: List<WptSelector> = listOf(
    WptSelector("Empty String", ""),
    WptSelector("Invalid character", "["),
    WptSelector("Invalid character", "]"),
    WptSelector("Invalid character", "("),
    WptSelector("Invalid character", ")"),
    WptSelector("Invalid character", "{"),
    WptSelector("Invalid character", "}"),
    WptSelector("Invalid character", "<"),
    WptSelector("Invalid character", ">"),
    WptSelector("Invalid ID", "#"),
    WptSelector("Invalid group of selectors", "div,"),
    WptSelector("Invalid class", "."),
    WptSelector("Invalid class", ".5cm"),
    WptSelector("Invalid class", "..test"),
    WptSelector("Invalid class", ".foo..quux"),
    WptSelector("Invalid class", ".bar."),
    WptSelector("Invalid combinator", "div % address, p"),
    WptSelector("Invalid combinator", "div ++ address, p"),
    WptSelector("Invalid combinator", "div ~~ address, p"),
    WptSelector("Invalid [att=value] selector", "[*=test]"),
    WptSelector("Invalid [att=value] selector", "[*|*=test]"),
    WptSelector("Invalid [att=value] selector", "[class= space unquoted ]"),
    WptSelector("Unknown pseudo-class", "div:example"),
    WptSelector("Unknown pseudo-class", ":example"),
    WptSelector("Unknown pseudo-class", "div:linkexample"),
    WptSelector("Unknown pseudo-element", "div::example"),
    WptSelector("Unknown pseudo-element", "::example"),
    WptSelector("Invalid pseudo-element", ":::before"),
    WptSelector("Invalid pseudo-element", ":: before"),
    WptSelector("Undeclared namespace", "ns|div"),
    WptSelector("Undeclared namespace", ":not(ns|div)"),
    WptSelector("Invalid namespace", "^|div"),
    WptSelector("Invalid namespace", "\$|div"),
    WptSelector("Relative selector", ">*")
)

internal val validSelectors: List<WptSelector> = listOf(
    WptSelector(
        "Type selector, matching html element",
        "html",
        listOf("html"),
        exclude = listOf("element", "fragment", "detached"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Type selector, matching html element",
        "html",
        emptyList(),
        exclude = listOf("document"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Type selector, matching body element",
        "body",
        listOf("body"),
        exclude = listOf("element", "fragment", "detached"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Type selector, matching body element",
        "body",
        emptyList(),
        exclude = listOf("document"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Universal selector, matching all elements",
        "*",
        listOf(
            "universal", "universal-p1", "universal-code1", "universal-hr1", "universal-pre1", "universal-span1",
            "universal-p2", "universal-a1", "universal-address1", "universal-code2", "universal-a2"
        ),
        testType = TEST_MATCH
    ),
    WptSelector(
        "Universal selector, matching all children of element with specified ID",
        "#universal>*",
        listOf("universal-p1", "universal-hr1", "universal-pre1", "universal-p2", "universal-address1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Universal selector, matching all grandchildren of element with specified ID",
        "#universal>*>*",
        listOf("universal-code1", "universal-span1", "universal-a1", "universal-code2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Universal selector, matching all children of empty element with specified ID",
        "#empty>*",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Universal selector, matching all descendants of element with specified ID",
        "#universal *",
        listOf(
            "universal-p1", "universal-code1", "universal-hr1", "universal-pre1", "universal-span1", "universal-p2",
            "universal-a1", "universal-address1", "universal-code2", "universal-a2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching align attribute with value",
        ".attr-presence-div1[align]",
        listOf("attr-presence-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching align attribute with empty value",
        ".attr-presence-div2[align]",
        listOf("attr-presence-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching title attribute, case insensitivity",
        "#attr-presence [*|TiTlE]",
        listOf("attr-presence-a1", "attr-presence-span1", "attr-presence-i1"),
        exclude = listOf("xhtml"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, not matching title attribute, case sensitivity",
        "#attr-presence [*|TiTlE]",
        emptyList(),
        exclude = listOf("html"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching custom data-* attribute",
        "[data-attr-presence]",
        listOf("attr-presence-pre1", "attr-presence-blockquote1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, not matching attribute with similar name",
        ".attr-presence-div3[align], .attr-presence-div4[align]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute presence selector, matching attribute with non-ASCII characters",
        "ul[data-中文]",
        listOf("attr-presence-ul1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, not matching default option without selected attribute",
        "#attr-presence-select1 option[selected]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute presence selector, matching option with selected attribute",
        "#attr-presence-select2 option[selected]",
        listOf("attr-presence-select2-option4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching multiple options with selected attributes",
        "#attr-presence-select3 option[selected]",
        listOf("attr-presence-select3-option2", "attr-presence-select3-option3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching align attribute with value",
        "#attr-value [align=\"center\"]",
        listOf("attr-value-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching align attribute with value, unclosed bracket",
        "#attr-value [align=\"center\"",
        listOf("attr-value-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching align attribute with empty value",
        "#attr-value [align=\"\"]",
        listOf("attr-value-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, not matching align attribute with partial value",
        "#attr-value [align=\"c\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute value selector, not matching align attribute with incorrect value",
        "#attr-value [align=\"centera\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute value selector, matching custom data-* attribute with unicode escaped value",
        "[data-attr-value=\"\\e9\"]",
        listOf("attr-value-div3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching custom data-* attribute with escaped character",
        "[data-attr-value_foo=\"\\e9\"]",
        listOf("attr-value-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with single-quoted value, matching multiple inputs with type attributes",
        "#attr-value input[type='hidden'],#attr-value input[type='radio']",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with double-quoted value, matching multiple inputs with type attributes",
        "#attr-value input[type=\"hidden\"],#attr-value input[type='radio']",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with unquoted value, matching multiple inputs with type attributes",
        "#attr-value input[type=hidden],#attr-value input[type=radio]",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching attribute with value using non-ASCII characters",
        "[data-attr-value=中文]",
        listOf("attr-value-div5"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching class attribute with value",
        "#attr-whitespace [class~=\"div1\"]",
        listOf("attr-whitespace-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, not matching class attribute with empty value",
        "#attr-whitespace [class~=\"\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, not matching class attribute with partial value",
        "[data-attr-whitespace~=\"div\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching custom data-* attribute with unicode escaped value",
        "[data-attr-whitespace~=\"\\0000e9\"]",
        listOf("attr-whitespace-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching custom data-* attribute with escaped character",
        "[data-attr-whitespace_foo~=\"\\e9\"]",
        listOf("attr-whitespace-div5"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with single-quoted value, matching multiple links with rel attributes",
        "#attr-whitespace a[rel~='bookmark'],  #attr-whitespace a[rel~='nofollow']",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with double-quoted value, matching multiple links with rel attributes",
        "#attr-whitespace a[rel~=\"bookmark\"],#attr-whitespace a[rel~='nofollow']",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with unquoted value, matching multiple links with rel attributes",
        "#attr-whitespace a[rel~=bookmark],    #attr-whitespace a[rel~=nofollow]",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with double-quoted value, not matching value with space",
        "#attr-whitespace a[rel~=\"book mark\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching title attribute with value using non-ASCII characters",
        "#attr-whitespace [title~=中文]",
        listOf("attr-whitespace-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, not matching unspecified lang attribute",
        "#attr-hyphen-div1[lang|=\"en\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, matching lang attribute with exact value",
        "#attr-hyphen-div2[lang|=\"fr\"]",
        listOf("attr-hyphen-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, matching lang attribute with partial value",
        "#attr-hyphen-div3[lang|=\"en\"]",
        listOf("attr-hyphen-div3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, not matching incorrect value",
        "#attr-hyphen-div4[lang|=\"es-AR\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute begins with selector, matching href attributes beginning with specified substring",
        "#attr-begins a[href^=\"http://www\"]",
        listOf("attr-begins-a1", "attr-begins-a3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector, matching lang attributes beginning with specified substring, ",
        "#attr-begins [lang^=\"en-\"]",
        listOf("attr-begins-div2", "attr-begins-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector, not matching class attribute with empty value",
        "#attr-begins [class^=\"\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute begins with selector, not matching class attribute not beginning with specified substring",
        "#attr-begins [class^=apple]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute begins with selector with single-quoted value, matching class attribute beginning with specified substring",
        "#attr-begins [class^=' apple']",
        listOf("attr-begins-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector with double-quoted value, matching class attribute beginning with specified substring",
        "#attr-begins [class^=\" apple\"]",
        listOf("attr-begins-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector with unquoted value, not matching class attribute not beginning with specified substring",
        "#attr-begins [class^= apple]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute ends with selector, matching href attributes ending with specified substring",
        "#attr-ends a[href\$=\".org\"]",
        listOf("attr-ends-a1", "attr-ends-a3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector, matching lang attributes ending with specified substring, ",
        "#attr-ends [lang\$=\"-CH\"]",
        listOf("attr-ends-div2", "attr-ends-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector, not matching class attribute with empty value",
        "#attr-ends [class\$=\"\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute ends with selector, not matching class attribute not ending with specified substring",
        "#attr-ends [class\$=apple]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute ends with selector with single-quoted value, matching class attribute ending with specified substring",
        "#attr-ends [class\$='apple ']",
        listOf("attr-ends-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector with double-quoted value, matching class attribute ending with specified substring",
        "#attr-ends [class\$=\"apple \"]",
        listOf("attr-ends-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector with unquoted value, not matching class attribute not ending with specified substring",
        "#attr-ends [class\$=apple ]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes beginning with specified substring",
        "#attr-contains a[href*=\"http://www\"]",
        listOf("attr-contains-a1", "attr-contains-a3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes ending with specified substring",
        "#attr-contains a[href*=\".org\"]",
        listOf("attr-contains-a1", "attr-contains-a2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes containing specified substring",
        "#attr-contains a[href*=\".example.\"]",
        listOf("attr-contains-a1", "attr-contains-a3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching lang attributes beginning with specified substring, ",
        "#attr-contains [lang*=\"en-\"]",
        listOf("attr-contains-div2", "attr-contains-div6"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching lang attributes ending with specified substring, ",
        "#attr-contains [lang*=\"-CH\"]",
        listOf("attr-contains-div3", "attr-contains-div5"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, not matching class attribute with empty value",
        "#attr-contains [class*=\"\"]",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute beginning with specified substring",
        "#attr-contains [class*=' apple']",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute ending with specified substring",
        "#attr-contains [class*='orange ']",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute containing specified substring",
        "#attr-contains [class*='ple banana ora']",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute beginning with specified substring",
        "#attr-contains [class*=\" apple\"]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute ending with specified substring",
        "#attr-contains [class*=\"orange \"]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute containing specified substring",
        "#attr-contains [class*=\"ple banana ora\"]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute beginning with specified substring",
        "#attr-contains [class*= apple]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute ending with specified substring",
        "#attr-contains [class*=orange ]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute containing specified substring",
        "#attr-contains [class*= banana ]",
        listOf("attr-contains-p1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":root pseudo-class selector, matching document root element",
        ":root",
        listOf("html"),
        exclude = listOf("element", "fragment", "detached"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":root pseudo-class selector, not matching document root element",
        ":root",
        emptyList(),
        exclude = listOf("document"),
        testType = TEST_QSA
    ),
    WptSelector(
        ":nth-child selector, matching the third child element",
        "#pseudo-nth-table1 :nth-child(3)",
        listOf("pseudo-nth-td3", "pseudo-nth-td9", "pseudo-nth-tr3", "pseudo-nth-td15"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every third child element",
        "#pseudo-nth li:nth-child(3n)",
        listOf("pseudo-nth-li3", "pseudo-nth-li6", "pseudo-nth-li9", "pseudo-nth-li12"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every second child element, starting from the fourth",
        "#pseudo-nth li:nth-child(2n+4)",
        listOf("pseudo-nth-li4", "pseudo-nth-li6", "pseudo-nth-li8", "pseudo-nth-li10", "pseudo-nth-li12"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every fourth child element, starting from the third",
        "#pseudo-nth-p1 :nth-child(4n-1)",
        listOf("pseudo-nth-em2", "pseudo-nth-span3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching the third last child element",
        "#pseudo-nth-table1 :nth-last-child(3)",
        listOf("pseudo-nth-tr1", "pseudo-nth-td4", "pseudo-nth-td10", "pseudo-nth-td16"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every third child element from the end",
        "#pseudo-nth li:nth-last-child(3n)",
        listOf("pseudo-nth-li1", "pseudo-nth-li4", "pseudo-nth-li7", "pseudo-nth-li10"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every second child element from the end, starting from the fourth last",
        "#pseudo-nth li:nth-last-child(2n+4)",
        listOf("pseudo-nth-li1", "pseudo-nth-li3", "pseudo-nth-li5", "pseudo-nth-li7", "pseudo-nth-li9"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every fourth element from the end, starting from the third last",
        "#pseudo-nth-p1 :nth-last-child(4n-1)",
        listOf("pseudo-nth-span2", "pseudo-nth-span4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching the third em element",
        "#pseudo-nth-p1 em:nth-of-type(3)",
        listOf("pseudo-nth-em3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching every second element of their type",
        "#pseudo-nth-p1 :nth-of-type(2n)",
        listOf("pseudo-nth-em2", "pseudo-nth-span2", "pseudo-nth-span4", "pseudo-nth-strong2", "pseudo-nth-em4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching every second elemetn of their type, starting from the first",
        "#pseudo-nth-p1 span:nth-of-type(2n-1)",
        listOf("pseudo-nth-span1", "pseudo-nth-span3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching the third last em element",
        "#pseudo-nth-p1 em:nth-last-of-type(3)",
        listOf("pseudo-nth-em2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching every second last element of their type",
        "#pseudo-nth-p1 :nth-last-of-type(2n)",
        listOf("pseudo-nth-span1", "pseudo-nth-em1", "pseudo-nth-strong1", "pseudo-nth-em3", "pseudo-nth-span3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching every second last element of their type, starting from the last",
        "#pseudo-nth-p1 span:nth-last-of-type(2n-1)",
        listOf("pseudo-nth-span2", "pseudo-nth-span4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first em element",
        "#pseudo-nth-p1 em:first-of-type",
        listOf("pseudo-nth-em1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first of every type of element",
        "#pseudo-nth-p1 :first-of-type",
        listOf("pseudo-nth-span1", "pseudo-nth-em1", "pseudo-nth-strong1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first td element in each table row",
        "#pseudo-nth-table1 tr :first-of-type",
        listOf("pseudo-nth-td1", "pseudo-nth-td7", "pseudo-nth-td13"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last em elemnet",
        "#pseudo-nth-p1 em:last-of-type",
        listOf("pseudo-nth-em4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last of every type of element",
        "#pseudo-nth-p1 :last-of-type",
        listOf("pseudo-nth-span4", "pseudo-nth-strong2", "pseudo-nth-em4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last td element in each table row",
        "#pseudo-nth-table1 tr :last-of-type",
        listOf("pseudo-nth-td6", "pseudo-nth-td12", "pseudo-nth-td18"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-child pseudo-class selector, matching first child div element",
        "#pseudo-first-child div:first-child",
        listOf("pseudo-first-child-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-child pseudo-class selector, doesn't match non-first-child elements",
        ".pseudo-first-child-div2:first-child, .pseudo-first-child-div3:first-child",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":first-child pseudo-class selector, matching first-child of multiple elements",
        "#pseudo-first-child span:first-child",
        listOf("pseudo-first-child-span1", "pseudo-first-child-span3", "pseudo-first-child-span5"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":last-child pseudo-class selector, matching last child div element",
        "#pseudo-last-child div:last-child",
        listOf("pseudo-last-child-div3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":last-child pseudo-class selector, doesn't match non-last-child elements",
        ".pseudo-last-child-div1:last-child, .pseudo-last-child-div2:first-child",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":last-child pseudo-class selector, matching first-child of multiple elements",
        "#pseudo-last-child span:last-child",
        listOf("pseudo-last-child-span2", "pseudo-last-child-span4", "pseudo-last-child-span6"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-child pseudo-class selector, matching all only-child elements",
        "#pseudo-only :only-child",
        listOf("pseudo-only-span1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-child pseudo-class selector, matching only-child em elements",
        "#pseudo-only em:only-child",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":pseudo-only-of-type pseudo-class selector, matching all elements with no siblings of the same type",
        "#pseudo-only :only-of-type",
        listOf("pseudo-only-span1", "pseudo-only-em1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-of-type pseudo-class selector, matching em elements with no siblings of the same type",
        "#pseudo-only em:only-of-type",
        listOf("pseudo-only-em1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":empty pseudo-class selector, matching empty p elements",
        "#pseudo-empty p:empty",
        listOf("pseudo-empty-p1", "pseudo-empty-p2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":empty pseudo-class selector, matching all empty elements",
        "#pseudo-empty :empty",
        listOf("pseudo-empty-p1", "pseudo-empty-p2", "pseudo-empty-span1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, matching a and area elements with href attributes",
        "#pseudo-link :link, #pseudo-link :visited",
        listOf("pseudo-link-a1", "pseudo-link-a2", "pseudo-link-area1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, matching no elements",
        "#head :link, #head :visited",
        emptyList(),
        exclude = listOf("element", "fragment", "detached"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, not matching link elements with href attributes",
        "#head :link, #head :visited",
        emptyList(),
        exclude = listOf("document"),
        testType = TEST_QSA
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, chained, mutually exclusive pseudo-classes match nothing",
        ":link:visited",
        emptyList(),
        exclude = listOf("document"),
        testType = TEST_QSA
    ),
    WptSelector(
        ":target pseudo-class selector, matching the element referenced by the URL fragment identifier",
        ":target",
        emptyList(),
        exclude = listOf("document", "element"),
        testType = TEST_QSA
    ),
    WptSelector(
        ":target pseudo-class selector, matching the element referenced by the URL fragment identifier",
        ":target",
        listOf("target"),
        exclude = listOf("fragment", "detached"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, matching inherited language",
        "#pseudo-lang-div1:lang(en)",
        listOf("pseudo-lang-div1"),
        exclude = listOf("detached", "fragment"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, not matching element with no inherited language",
        "#pseudo-lang-div1:lang(en)",
        emptyList(),
        exclude = listOf("document", "element"),
        testType = TEST_QSA
    ),
    WptSelector(
        ":lang pseudo-class selector, matching specified language with exact value",
        "#pseudo-lang-div2:lang(fr)",
        listOf("pseudo-lang-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, matching specified language with partial value",
        "#pseudo-lang-div3:lang(en)",
        listOf("pseudo-lang-div3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, not matching incorrect language",
        "#pseudo-lang-div4:lang(es-AR)",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":enabled pseudo-class selector, matching all enabled form controls",
        "#pseudo-ui :enabled",
        listOf(
            "pseudo-ui-input1", "pseudo-ui-input2", "pseudo-ui-input3", "pseudo-ui-input4", "pseudo-ui-input5",
            "pseudo-ui-input6", "pseudo-ui-input7", "pseudo-ui-input8", "pseudo-ui-input9", "pseudo-ui-textarea1",
            "pseudo-ui-button1"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":enabled pseudo-class selector, not matching link elements",
        "#pseudo-link :enabled",
        emptyList(),
        unexpected = listOf(
            "pseudo-link-a1", "pseudo-link-a2", "pseudo-link-a3", "pseudo-link-map1", "pseudo-link-area1",
            "pseudo-link-area2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":disabled pseudo-class selector, matching all disabled form controls",
        "#pseudo-ui :disabled",
        listOf(
            "pseudo-ui-input10", "pseudo-ui-input11", "pseudo-ui-input12", "pseudo-ui-input13", "pseudo-ui-input14",
            "pseudo-ui-input15", "pseudo-ui-input16", "pseudo-ui-input17", "pseudo-ui-input18", "pseudo-ui-textarea2",
            "pseudo-ui-button2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":disabled pseudo-class selector, not matching link elements",
        "#pseudo-link :disabled",
        emptyList(),
        unexpected = listOf(
            "pseudo-link-a1", "pseudo-link-a2", "pseudo-link-a3", "pseudo-link-map1", "pseudo-link-area1",
            "pseudo-link-area2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":checked pseudo-class selector, matching checked radio buttons and checkboxes",
        "#pseudo-ui :checked",
        listOf("pseudo-ui-input4", "pseudo-ui-input6", "pseudo-ui-input13", "pseudo-ui-input15"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":not pseudo-class selector, matching ",
        "#not>:not(div)",
        listOf("not-p1", "not-p2", "not-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":not pseudo-class selector, matching ",
        "#not * :not(:first-child)",
        listOf("not-em1", "not-em2", "not-em3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(":not pseudo-class selector, matching nothing", ":not(*)", emptyList(), testType = TEST_QSA),
    WptSelector(":not pseudo-class selector, matching nothing", ":not(*|*)", emptyList(), testType = TEST_QSA),
    WptSelector(
        ":not pseudo-class selector argument surrounded by spaces, matching ",
        "#not>:not( div )",
        listOf("not-p1", "not-p2", "not-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":first-line pseudo-element (one-colon syntax) selector, not matching any elements",
        "#pseudo-element:first-line",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "::first-line pseudo-element (two-colon syntax) selector, not matching any elements",
        "#pseudo-element::first-line",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":first-letter pseudo-element (one-colon syntax) selector, not matching any elements",
        "#pseudo-element:first-letter",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "::first-letter pseudo-element (two-colon syntax) selector, not matching any elements",
        "#pseudo-element::first-letter",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":before pseudo-element (one-colon syntax) selector, not matching any elements",
        "#pseudo-element:before",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "::before pseudo-element (two-colon syntax) selector, not matching any elements",
        "#pseudo-element::before",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        ":after pseudo-element (one-colon syntax) selector, not matching any elements",
        "#pseudo-element:after",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "::after pseudo-element (two-colon syntax) selector, not matching any elements",
        "#pseudo-element::after",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Class selector, matching element with specified class",
        ".class-p",
        listOf("class-p1", "class-p2", "class-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, chained, matching only elements with all specified classes",
        "#class .apple.orange.banana",
        listOf("class-div1", "class-div2", "class-p4", "class-div3", "class-p6", "class-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class Selector, chained, with type selector",
        "div.apple.banana.orange",
        listOf("class-div1", "class-div2", "class-div3", "class-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class value using non-ASCII characters (1)",
        ".台北Ta\u0301ibe\u030Ci",
        listOf("class-span1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching multiple elements with class value using non-ASCII characters",
        ".台北",
        listOf("class-span1", "class-span2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, chained, matching element with multiple class values using non-ASCII characters (1)",
        ".台北Ta\u0301ibe\u030Ci.台北",
        listOf("class-span1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class with escaped character",
        ".foo\\:bar",
        listOf("class-span3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class with escaped character",
        ".test\\.foo\\[5\\]bar",
        listOf("class-span4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching element with specified id",
        "#id #id-div1",
        listOf("id-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, chained, matching element with specified id",
        "#id-div1, #id-div1",
        listOf("id-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, chained, matching element with specified id",
        "#id-div1, #id-div2",
        listOf("id-div1", "id-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID Selector, chained, with type selector",
        "div#id-div1, div#id-div2",
        listOf("id-div1", "id-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector("ID selector, not matching non-existent descendant", "#id #none", emptyList(), testType = TEST_QSA),
    WptSelector("ID selector, not matching non-existent ancestor", "#none #id-div1", emptyList(), testType = TEST_QSA),
    WptSelector(
        "ID selector, matching multiple elements with duplicate id",
        "#id-li-duplicate",
        listOf("id-li-duplicate", "id-li-duplicate", "id-li-duplicate", "id-li-duplicate"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id value using non-ASCII characters (1)",
        "#台北Ta\u0301ibe\u030Ci",
        listOf("台北Ta\u0301ibe\u030Ci"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id value using non-ASCII characters (2)",
        "#台北",
        listOf("台北"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id values using non-ASCII characters (1)",
        "#台北Ta\u0301ibe\u030Ci, #台北",
        listOf("台北Ta\u0301ibe\u030Ci", "台北"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching element with id with escaped character",
        "#\\#foo\\:bar",
        listOf("#foo:bar"),
        testType = TEST_QSA
    ),
    WptSelector(
        "ID selector, matching element with id with escaped character",
        "#test\\.foo\\[5\\]bar",
        listOf("test.foo[5]bar"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Namespace selector, matching element with any namespace",
        "#any-namespace *|div",
        listOf("any-namespace-div1", "any-namespace-div2", "any-namespace-div3", "any-namespace-div4"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Namespace selector, matching div elements in no namespace only",
        "#no-namespace |div",
        listOf("no-namespace-div3"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Namespace selector, matching any elements in no namespace only",
        "#no-namespace |*",
        listOf("no-namespace-div3"),
        testType = TEST_QSA
    ),
    WptSelector(
        "Descendant combinator, matching element that is a descendant of an element with id",
        "#descendant div",
        listOf("descendant-div1", "descendant-div2", "descendant-div3", "descendant-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element",
        "body #descendant-div1",
        listOf("descendant-div1"),
        exclude = listOf("detached", "fragment"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element",
        "div #descendant-div1",
        listOf("descendant-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element with id",
        "#descendant #descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with class that is a descendant of an element with id",
        "#descendant .descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with class that is a descendant of an element with class",
        ".descendant-div1 .descendant-div3",
        listOf("descendant-div3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, not matching element with id that is not a descendant of an element with id",
        "#descendant-div1 #descendant-div4",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Descendant combinator, whitespace characters",
        "#descendant\t\r\n#descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element that is a child of an element with id",
        "#child>div",
        listOf("child-div1", "child-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element",
        "div>#child-div1",
        listOf("child-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element with id",
        "#child>#child-div1",
        listOf("child-div1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element with class",
        "#child-div1>.child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with class that is a child of an element with class",
        ".child-div1>.child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, not matching element with id that is not a child of an element with id",
        "#child>#child-div3",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Child combinator, not matching element with id that is not a child of an element with class",
        "#child-div1>.child-div3",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Child combinator, not matching element with class that is not a child of an element with class",
        ".child-div1>.child-div3",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Child combinator, surrounded by whitespace",
        "#child-div1\t\r\n>\t\r\n#child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, whitespace after",
        "#child-div1>\t\r\n#child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, whitespace before",
        "#child-div1\t\r\n>#child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, no whitespace",
        "#child-div1>#child-div2",
        listOf("child-div2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element that is an adjacent sibling of an element with id",
        "#adjacent-div2+div",
        listOf("adjacent-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with id that is an adjacent sibling of an element",
        "div+#adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with id that is an adjacent sibling of an element with id",
        "#adjacent-div2+#adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with class that is an adjacent sibling of an element with id",
        "#adjacent-div2+.adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with class that is an adjacent sibling of an element with class",
        ".adjacent-div2+.adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching p element that is an adjacent sibling of a div element",
        "#adjacent div+p",
        listOf("adjacent-p2"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, not matching element with id that is not an adjacent sibling of an element with id",
        "#adjacent-div2+#adjacent-p2, #adjacent-div2+#adjacent-div1",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "Adjacent sibling combinator, surrounded by whitespace",
        "#adjacent-p2\t\r\n+\t\r\n#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, whitespace after",
        "#adjacent-p2+\t\r\n#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, whitespace before",
        "#adjacent-p2\t\r\n+#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, no whitespace",
        "#adjacent-p2+#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element that is a sibling of an element with id",
        "#sibling-div2~div",
        listOf("sibling-div4", "sibling-div6"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with id that is a sibling of an element",
        "div~#sibling-div4",
        listOf("sibling-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with id that is a sibling of an element with id",
        "#sibling-div2~#sibling-div4",
        listOf("sibling-div4"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with class that is a sibling of an element with id",
        "#sibling-div2~.sibling-div",
        listOf("sibling-div4", "sibling-div6"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching p element that is a sibling of a div element",
        "#sibling div~p",
        listOf("sibling-p2", "sibling-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, not matching element with id that is not a sibling after a p element",
        "#sibling>p~div",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "General sibling combinator, not matching element with id that is not a sibling after an element with id",
        "#sibling-div2~#sibling-div3, #sibling-div2~#sibling-div1",
        emptyList(),
        testType = TEST_QSA
    ),
    WptSelector(
        "General sibling combinator, surrounded by whitespace",
        "#sibling-p2\t\r\n~\t\r\n#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, whitespace after",
        "#sibling-p2~\t\r\n#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, whitespace before",
        "#sibling-p2\t\r\n~#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, no whitespace",
        "#sibling-p2~#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, surrounded by whitespace",
        "#group em\t\r \n,\t\r \n#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, whitespace after",
        "#group em,\t\r\n#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, whitespace before",
        "#group em\t\r\n,#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, no whitespace",
        "#group em,#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector("Slotted selector", "::slotted(foo)", emptyList(), testType = TEST_QSA),
    WptSelector("Slotted selector (no matching closing paren)", "::slotted(foo", emptyList(), testType = TEST_QSA)
)

/** Without the ones that are only for find() and findAll(), which were never standardized. */
internal val scopedSelectors: List<WptSelector> = listOf(
    WptSelector(
        "Attribute presence selector, matching align attribute with value",
        ".attr-presence-div1[align]",
        listOf("attr-presence-div1"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching align attribute with empty value",
        ".attr-presence-div2[align]",
        listOf("attr-presence-div2"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching title attribute, case insensitivity",
        "[TiTlE]",
        listOf("attr-presence-a1", "attr-presence-span1"),
        exclude = listOf("xhtml"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, not matching title attribute, case sensitivity",
        "[TiTlE]",
        emptyList(),
        exclude = listOf("html"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching custom data-* attribute",
        "[data-attr-presence]",
        listOf("attr-presence-pre1", "attr-presence-blockquote1"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching attribute with non-ASCII characters",
        "ul[data-中文]",
        listOf("attr-presence-ul1"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching option with selected attribute",
        "#attr-presence-select2 option[selected]",
        listOf("attr-presence-select2-option4"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute presence selector, matching multiple options with selected attributes",
        "#attr-presence-select3 option[selected]",
        listOf("attr-presence-select3-option2", "attr-presence-select3-option3"),
        ctx = "#attr-presence",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching align attribute with value",
        "[align=\"center\"]",
        listOf("attr-value-div1"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching align attribute with empty value",
        "[align=\"\"]",
        listOf("attr-value-div2"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching custom data-* attribute with unicode escaped value",
        "[data-attr-value=\"\\e9\"]",
        listOf("attr-value-div3"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching custom data-* attribute with escaped character",
        "[data-attr-value_foo=\"\\e9\"]",
        listOf("attr-value-div4"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with single-quoted value, matching multiple inputs with type attributes",
        "input[type='hidden'],#attr-value input[type='radio']",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with double-quoted value, matching multiple inputs with type attributes",
        "input[type=\"hidden\"],#attr-value input[type='radio']",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector with unquoted value, matching multiple inputs with type attributes",
        "input[type=hidden],#attr-value input[type=radio]",
        listOf("attr-value-input3", "attr-value-input4", "attr-value-input6", "attr-value-input8", "attr-value-input9"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute value selector, matching attribute with value using non-ASCII characters",
        "[data-attr-value=中文]",
        listOf("attr-value-div5"),
        ctx = "#attr-value",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching class attribute with value",
        "[class~=\"div1\"]",
        listOf("attr-whitespace-div1"),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching custom data-* attribute with unicode escaped value",
        "[data-attr-whitespace~=\"\\0000e9\"]",
        listOf("attr-whitespace-div4"),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching custom data-* attribute with escaped character",
        "[data-attr-whitespace_foo~=\"\\e9\"]",
        listOf("attr-whitespace-div5"),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with single-quoted value, matching multiple links with rel attributes",
        "a[rel~='bookmark'],  #attr-whitespace a[rel~='nofollow']",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with double-quoted value, matching multiple links with rel attributes",
        "a[rel~=\"bookmark\"],#attr-whitespace a[rel~='nofollow']",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector with unquoted value, matching multiple links with rel attributes",
        "a[rel~=bookmark],    #attr-whitespace a[rel~=nofollow]",
        listOf(
            "attr-whitespace-a1", "attr-whitespace-a2", "attr-whitespace-a3", "attr-whitespace-a5",
            "attr-whitespace-a7"
        ),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute whitespace-separated list selector, matching title attribute with value using non-ASCII characters",
        "[title~=中文]",
        listOf("attr-whitespace-p1"),
        ctx = "#attr-whitespace",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, matching lang attribute with exact value",
        "#attr-hyphen-div2[lang|=\"fr\"]",
        listOf("attr-hyphen-div2"),
        ctx = "#attr-hyphen",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute hyphen-separated list selector, matching lang attribute with partial value",
        "#attr-hyphen-div3[lang|=\"en\"]",
        listOf("attr-hyphen-div3"),
        ctx = "#attr-hyphen",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector, matching href attributes beginning with specified substring",
        "a[href^=\"http://www\"]",
        listOf("attr-begins-a1", "attr-begins-a3"),
        ctx = "#attr-begins",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector, matching lang attributes beginning with specified substring, ",
        "[lang^=\"en-\"]",
        listOf("attr-begins-div2", "attr-begins-div4"),
        ctx = "#attr-begins",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector with single-quoted value, matching class attribute beginning with specified substring",
        "[class^=' apple']",
        listOf("attr-begins-p1"),
        ctx = "#attr-begins",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute begins with selector with double-quoted value, matching class attribute beginning with specified substring",
        "[class^=\" apple\"]",
        listOf("attr-begins-p1"),
        ctx = "#attr-begins",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector, matching href attributes ending with specified substring",
        "a[href\$=\".org\"]",
        listOf("attr-ends-a1", "attr-ends-a3"),
        ctx = "#attr-ends",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector, matching lang attributes ending with specified substring, ",
        "[lang\$=\"-CH\"]",
        listOf("attr-ends-div2", "attr-ends-div4"),
        ctx = "#attr-ends",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector with single-quoted value, matching class attribute ending with specified substring",
        "[class\$='apple ']",
        listOf("attr-ends-p1"),
        ctx = "#attr-ends",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute ends with selector with double-quoted value, matching class attribute ending with specified substring",
        "[class\$=\"apple \"]",
        listOf("attr-ends-p1"),
        ctx = "#attr-ends",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes beginning with specified substring",
        "a[href*=\"http://www\"]",
        listOf("attr-contains-a1", "attr-contains-a3"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes ending with specified substring",
        "a[href*=\".org\"]",
        listOf("attr-contains-a1", "attr-contains-a2"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching href attributes containing specified substring",
        "a[href*=\".example.\"]",
        listOf("attr-contains-a1", "attr-contains-a3"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching lang attributes beginning with specified substring, ",
        "[lang*=\"en-\"]",
        listOf("attr-contains-div2", "attr-contains-div6"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector, matching lang attributes ending with specified substring, ",
        "[lang*=\"-CH\"]",
        listOf("attr-contains-div3", "attr-contains-div5"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute beginning with specified substring",
        "[class*=' apple']",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute ending with specified substring",
        "[class*='orange ']",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with single-quoted value, matching class attribute containing specified substring",
        "[class*='ple banana ora']",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute beginning with specified substring",
        "[class*=\" apple\"]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute ending with specified substring",
        "[class*=\"orange \"]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with double-quoted value, matching class attribute containing specified substring",
        "[class*=\"ple banana ora\"]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute beginning with specified substring",
        "[class*= apple]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute ending with specified substring",
        "[class*=orange ]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Attribute contains selector with unquoted value, matching class attribute containing specified substring",
        "[class*= banana ]",
        listOf("attr-contains-p1"),
        ctx = "#attr-contains",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching the third child element",
        ":nth-child(3)",
        listOf("pseudo-nth-td3", "pseudo-nth-td9", "pseudo-nth-tr3", "pseudo-nth-td15"),
        ctx = "#pseudo-nth-table1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every third child element",
        "li:nth-child(3n)",
        listOf("pseudo-nth-li3", "pseudo-nth-li6", "pseudo-nth-li9", "pseudo-nth-li12"),
        ctx = "#pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every second child element, starting from the fourth",
        "li:nth-child(2n+4)",
        listOf("pseudo-nth-li4", "pseudo-nth-li6", "pseudo-nth-li8", "pseudo-nth-li10", "pseudo-nth-li12"),
        ctx = "#pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every second child element, starting from the fourth, with whitespace",
        "li:nth-child(2n \t\r\n+ \t\r\n4)",
        listOf("pseudo-nth-li4", "pseudo-nth-li6", "pseudo-nth-li8", "pseudo-nth-li10", "pseudo-nth-li12"),
        ctx = "#pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every fourth child element, starting from the third",
        ":nth-child(4n-1)",
        listOf("pseudo-nth-em2", "pseudo-nth-span3"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector, matching every fourth child element, starting from the third, with whitespace",
        ":nth-child(4n \t\r\n- \t\r\n1)",
        listOf("pseudo-nth-em2", "pseudo-nth-span3"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-child selector used twice, matching ",
        ":nth-child(1) :nth-child(1)",
        listOf("pseudo-nth-table1", "pseudo-nth-tr1"),
        ctx = "#pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching the third last child element",
        ":nth-last-child(3)",
        listOf("pseudo-nth-tr1", "pseudo-nth-td4", "pseudo-nth-td10", "pseudo-nth-td16"),
        ctx = "#pseudo-nth-table1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every third child element from the end",
        "li:nth-last-child(3n)",
        listOf("pseudo-nth-li1", "pseudo-nth-li4", "pseudo-nth-li7", "pseudo-nth-li10"),
        ctx = "pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every second child element from the end, starting from the fourth last",
        "li:nth-last-child(2n+4)",
        listOf("pseudo-nth-li1", "pseudo-nth-li3", "pseudo-nth-li5", "pseudo-nth-li7", "pseudo-nth-li9"),
        ctx = "pseudo-nth",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-child selector, matching every fourth element from the end, starting from the third last",
        ":nth-last-child(4n-1)",
        listOf("pseudo-nth-span2", "pseudo-nth-span4"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching the third em element",
        "em:nth-of-type(3)",
        listOf("pseudo-nth-em3"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching every second element of their type",
        ":nth-of-type(2n)",
        listOf("pseudo-nth-em2", "pseudo-nth-span2", "pseudo-nth-span4", "pseudo-nth-strong2", "pseudo-nth-em4"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-of-type selector, matching every second elemetn of their type, starting from the first",
        "span:nth-of-type(2n-1)",
        listOf("pseudo-nth-span1", "pseudo-nth-span3"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching the third last em element",
        "em:nth-last-of-type(3)",
        listOf("pseudo-nth-em2"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching every second last element of their type",
        ":nth-last-of-type(2n)",
        listOf("pseudo-nth-span1", "pseudo-nth-em1", "pseudo-nth-strong1", "pseudo-nth-em3", "pseudo-nth-span3"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":nth-last-of-type selector, matching every second last element of their type, starting from the last",
        "span:nth-last-of-type(2n-1)",
        listOf("pseudo-nth-span2", "pseudo-nth-span4"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first em element",
        "em:first-of-type",
        listOf("pseudo-nth-em1"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first of every type of element",
        ":first-of-type",
        listOf("pseudo-nth-span1", "pseudo-nth-em1", "pseudo-nth-strong1"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":first-of-type selector, matching the first td element in each table row",
        "tr :first-of-type",
        listOf("pseudo-nth-td1", "pseudo-nth-td7", "pseudo-nth-td13"),
        ctx = "#pseudo-nth-table1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last em elemnet",
        "em:last-of-type",
        listOf("pseudo-nth-em4"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last of every type of element",
        ":last-of-type",
        listOf("pseudo-nth-span4", "pseudo-nth-strong2", "pseudo-nth-em4"),
        ctx = "#pseudo-nth-p1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":last-of-type selector, matching the last td element in each table row",
        "tr :last-of-type",
        listOf("pseudo-nth-td6", "pseudo-nth-td12", "pseudo-nth-td18"),
        ctx = "#pseudo-nth-table1",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":first-child pseudo-class selector, matching first child div element",
        "div:first-child",
        listOf("pseudo-first-child-div1"),
        ctx = "#pseudo-first-child",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":first-child pseudo-class selector, matching first-child of multiple elements",
        "span:first-child",
        listOf("pseudo-first-child-span1", "pseudo-first-child-span3", "pseudo-first-child-span5"),
        ctx = "#pseudo-first-child",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":last-child pseudo-class selector, matching last child div element",
        "div:last-child",
        listOf("pseudo-last-child-div3"),
        ctx = "#pseudo-last-child",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":last-child pseudo-class selector, matching first-child of multiple elements",
        "span:last-child",
        listOf("pseudo-last-child-span2", "pseudo-last-child-span4", "pseudo-last-child-span6"),
        ctx = "#pseudo-last-child",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-child pseudo-class selector, matching all only-child elements",
        ":only-child",
        listOf("pseudo-only-span1"),
        ctx = "#pseudo-only",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-of-type pseudo-class selector, matching all elements with no siblings of the same type",
        " :only-of-type",
        listOf("pseudo-only-span1", "pseudo-only-em1"),
        ctx = "#pseudo-only",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":pseudo-only-of-type pseudo-class selector, matching em elements with no siblings of the same type",
        " em:only-of-type",
        listOf("pseudo-only-em1"),
        ctx = "#pseudo-only",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":empty pseudo-class selector, matching empty p elements",
        "p:empty",
        listOf("pseudo-empty-p1", "pseudo-empty-p2"),
        ctx = "#pseudo-empty",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":empty pseudo-class selector, matching all empty elements",
        ":empty",
        listOf("pseudo-empty-p1", "pseudo-empty-p2", "pseudo-empty-span1"),
        ctx = "#pseudo-empty",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, matching a and area elements with href attributes",
        " :link, #pseudo-link :visited",
        listOf("pseudo-link-a1", "pseudo-link-a2", "pseudo-link-area1"),
        ctx = "#pseudo-link",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":link and :visited pseudo-class selectors, matching no elements",
        " :link, #head :visited",
        emptyList(),
        exclude = listOf("element", "fragment", "detached"),
        ctx = "#head",
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, matching inherited language (1)",
        "#pseudo-lang-div1:lang(en)",
        listOf("pseudo-lang-div1"),
        exclude = listOf("detached", "fragment"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, matching specified language with exact value (1)",
        "#pseudo-lang-div2:lang(fr)",
        listOf("pseudo-lang-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":lang pseudo-class selector, matching specified language with partial value (1)",
        "#pseudo-lang-div3:lang(en)",
        listOf("pseudo-lang-div3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":enabled pseudo-class selector, matching all enabled form controls (1)",
        "#pseudo-ui :enabled",
        listOf(
            "pseudo-ui-input1", "pseudo-ui-input2", "pseudo-ui-input3", "pseudo-ui-input4", "pseudo-ui-input5",
            "pseudo-ui-input6", "pseudo-ui-input7", "pseudo-ui-input8", "pseudo-ui-input9", "pseudo-ui-textarea1",
            "pseudo-ui-button1"
        ),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":enabled pseudo-class selector, not matching link elements (1)",
        "#pseudo-link :enabled",
        emptyList(),
        unexpected = listOf(
            "pseudo-link-a1", "pseudo-link-a2", "pseudo-link-a3", "pseudo-link-map1", "pseudo-link-area1",
            "pseudo-link-area2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":disabled pseudo-class selector, matching all disabled form controls (1)",
        "#pseudo-ui :disabled",
        listOf(
            "pseudo-ui-input10", "pseudo-ui-input11", "pseudo-ui-input12", "pseudo-ui-input13", "pseudo-ui-input14",
            "pseudo-ui-input15", "pseudo-ui-input16", "pseudo-ui-input17", "pseudo-ui-input18", "pseudo-ui-textarea2",
            "pseudo-ui-button2"
        ),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":disabled pseudo-class selector, not matching link elements (1)",
        "#pseudo-link :disabled",
        emptyList(),
        unexpected = listOf(
            "pseudo-link-a1", "pseudo-link-a2", "pseudo-link-a3", "pseudo-link-map1", "pseudo-link-area1",
            "pseudo-link-area2"
        ),
        testType = TEST_QSA or TEST_MATCH
    ),
    WptSelector(
        ":checked pseudo-class selector, matching checked radio buttons and checkboxes (1)",
        "#pseudo-ui :checked",
        listOf("pseudo-ui-input4", "pseudo-ui-input6", "pseudo-ui-input13", "pseudo-ui-input15"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":not pseudo-class selector, matching (1)",
        "#not>:not(div)",
        listOf("not-p1", "not-p2", "not-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        ":not pseudo-class selector, matching (1)",
        "#not * :not(:first-child)",
        listOf("not-em1", "not-em2", "not-em3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with specified class (1)",
        ".class-p",
        listOf("class-p1", "class-p2", "class-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, chained, matching only elements with all specified classes (1)",
        "#class .apple.orange.banana",
        listOf("class-div1", "class-div2", "class-p4", "class-div3", "class-p6", "class-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class Selector, chained, with type selector (1)",
        "div.apple.banana.orange",
        listOf("class-div1", "class-div2", "class-div3", "class-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class value using non-ASCII characters (2)",
        ".台北Ta\u0301ibe\u030Ci",
        listOf("class-span1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching multiple elements with class value using non-ASCII characters (1)",
        ".台北",
        listOf("class-span1", "class-span2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, chained, matching element with multiple class values using non-ASCII characters (2)",
        ".台北Ta\u0301ibe\u030Ci.台北",
        listOf("class-span1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class with escaped character (1)",
        ".foo\\:bar",
        listOf("class-span3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Class selector, matching element with class with escaped character (1)",
        ".test\\.foo\\[5\\]bar",
        listOf("class-span4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching element with specified id (1)",
        "#id #id-div1",
        listOf("id-div1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, chained, matching element with specified id (1)",
        "#id-div1, #id-div1",
        listOf("id-div1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, chained, matching element with specified id (1)",
        "#id-div1, #id-div2",
        listOf("id-div1", "id-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID Selector, chained, with type selector (1)",
        "div#id-div1, div#id-div2",
        listOf("id-div1", "id-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching multiple elements with duplicate id (1)",
        "#id-li-duplicate",
        listOf("id-li-duplicate", "id-li-duplicate", "id-li-duplicate", "id-li-duplicate"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id value using non-ASCII characters (3)",
        "#台北Ta\u0301ibe\u030Ci",
        listOf("台北Ta\u0301ibe\u030Ci"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id value using non-ASCII characters (4)",
        "#台北",
        listOf("台北"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "ID selector, matching id values using non-ASCII characters (2)",
        "#台北Ta\u0301ibe\u030Ci, #台北",
        listOf("台北Ta\u0301ibe\u030Ci", "台北"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element that is a descendant of an element with id (1)",
        "#descendant div",
        listOf("descendant-div1", "descendant-div2", "descendant-div3", "descendant-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element (1)",
        "body #descendant-div1",
        listOf("descendant-div1"),
        exclude = listOf("detached", "fragment"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element (1)",
        "div #descendant-div1",
        listOf("descendant-div1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with id that is a descendant of an element with id (1)",
        "#descendant #descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with class that is a descendant of an element with id (1)",
        "#descendant .descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, matching element with class that is a descendant of an element with class (1)",
        ".descendant-div1 .descendant-div3",
        listOf("descendant-div3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Descendant combinator, whitespace characters (1)",
        "#descendant\t\r\n#descendant-div2",
        listOf("descendant-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element that is a child of an element with id (1)",
        "#child>div",
        listOf("child-div1", "child-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element (1)",
        "div>#child-div1",
        listOf("child-div1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element with id (1)",
        "#child>#child-div1",
        listOf("child-div1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with id that is a child of an element with class (1)",
        "#child-div1>.child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, matching element with class that is a child of an element with class (1)",
        ".child-div1>.child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, surrounded by whitespace (1)",
        "#child-div1\t\r\n>\t\r\n#child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, whitespace after (1)",
        "#child-div1>\t\r\n#child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, whitespace before (1)",
        "#child-div1\t\r\n>#child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Child combinator, no whitespace (1)",
        "#child-div1>#child-div2",
        listOf("child-div2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element that is an adjacent sibling of an element with id (1)",
        "#adjacent-div2+div",
        listOf("adjacent-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with id that is an adjacent sibling of an element (1)",
        "div+#adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with id that is an adjacent sibling of an element with id (1)",
        "#adjacent-div2+#adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with class that is an adjacent sibling of an element with id (1)",
        "#adjacent-div2+.adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching element with class that is an adjacent sibling of an element with class (1)",
        ".adjacent-div2+.adjacent-div4",
        listOf("adjacent-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, matching p element that is an adjacent sibling of a div element (1)",
        "#adjacent div+p",
        listOf("adjacent-p2"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, surrounded by whitespace (1)",
        "#adjacent-p2\t\r\n+\t\r\n#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, whitespace after (1)",
        "#adjacent-p2+\t\r\n#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, whitespace before (1)",
        "#adjacent-p2\t\r\n+#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Adjacent sibling combinator, no whitespace (1)",
        "#adjacent-p2+#adjacent-p3",
        listOf("adjacent-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element that is a sibling of an element with id (1)",
        "#sibling-div2~div",
        listOf("sibling-div4", "sibling-div6"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with id that is a sibling of an element (1)",
        "div~#sibling-div4",
        listOf("sibling-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with id that is a sibling of an element with id (1)",
        "#sibling-div2~#sibling-div4",
        listOf("sibling-div4"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching element with class that is a sibling of an element with id (1)",
        "#sibling-div2~.sibling-div",
        listOf("sibling-div4", "sibling-div6"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, matching p element that is a sibling of a div element (1)",
        "#sibling div~p",
        listOf("sibling-p2", "sibling-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, surrounded by whitespace (1)",
        "#sibling-p2\t\r\n~\t\r\n#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, whitespace after (1)",
        "#sibling-p2~\t\r\n#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, whitespace before (1)",
        "#sibling-p2\t\r\n~#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "General sibling combinator, no whitespace (1)",
        "#sibling-p2~#sibling-p3",
        listOf("sibling-p3"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, surrounded by whitespace (1)",
        "#group em\t\r \n,\t\r \n#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, whitespace after (1)",
        "#group em,\t\r\n#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, whitespace before (1)",
        "#group em\t\r\n,#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_FIND or TEST_MATCH
    ),
    WptSelector(
        "Syntax, group of selectors separator, no whitespace (1)",
        "#group em,#group strong",
        listOf("group-em1", "group-strong1"),
        testType = TEST_FIND or TEST_MATCH
    )
)
