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
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * web-platform-tests css/selectors/old-tests at commit dba3b9d1682d330b2843515602966e70614b38ef
 *
 * The originals are XML pages that set styles through the selectors. These check which elements the selectors match
 * for the page to look as expected.
 *
 * Left out are files with selectors that use a declared namespace prefix, most about user state, links, targets and
 * pseudo-elements, and "b" files that repeat another file's selectors. So are 27a, which child-indexed-no-parent.html
 * contradicts, and 181, which needs the case-sensitive element names of XML documents.
 */
internal class WptCssOldTestsTest {

    /**
     * [matched] and [unmatched] name elements, separated by spaces: by ID, or for those without one by local name, with
     * the position among the elements with that name if it isn't the first, as in "q:2".
     */
    private class Page(val number: String, val selector: String, val matched: String = "", val unmatched: String = "")

    private val pages = listOf(
        Page("1", "li,p", "t1 t2 t3"),
        Page("2", "address", "t1"),
        Page("3", "*", "t3"),
        Page("3", "*.t1", "t1 t2"),
        Page("3a", "*", "t1"),
        Page("3a", "*.t1", "t1 t2"),
        Page("4", "#foo", "foo"),
        Page("5", "p[title]", "t1"),
        Page("6", "address[title=\"foo\"]", "t1"),
        Page("7", "p[class~=\"b\"]", "t1"),
        Page("7", "address[title~=\"foo\"]", "t2"),
        Page("7b", "[title~=\"hello world\"]", unmatched = "p"),
        Page("8", "p[lang|=\"en\"]", "t1"),
        Page("8", "address[lang=\"fi\"]", "t2"),
        Page("8", "span[lang|=\"fr\"]", unmatched = "t3 t4"),
        Page("9", "p[title^=\"foo\"]", "t1"),
        Page("10", "p[title\$=\"bar\"]", "t1"),
        Page("11", "p[title*=\"bar\"]", "t1"),
        Page("13", ".t1", "t1"),
        Page("13", "li.t2", "t2 t3"),
        Page("13", ".t3", unmatched = "t3"),
        Page("14", "p.t1", "target1"),
        Page("14", "p.t2", "target1"),
        Page("14", "div.teST", unmatched = "target2"),
        Page("14", "div.te", unmatched = "target2"),
        Page("14", "div.st", unmatched = "target2"),
        Page("14", "div.te.st", unmatched = "target2"),
        Page("14b", ".t1.fail", unmatched = "p p:2"),
        Page("14b", ".fail.t1", unmatched = "p p:2"),
        Page("14b", ".t2.fail", unmatched = "p p:2"),
        Page("14b", ".fail.t2", unmatched = "p p:2"),
        Page("14c", "p.t1.t2", "t1"),
        Page("14c", "div.t1", unmatched = "t2"),
        Page("14c", "address.t5.t5", "t3"),
        Page("14d", ".t1:not(.t2)", unmatched = "target"),
        Page("14d", ":not(.t2).t1", unmatched = "target"),
        Page("14d", ".t2:not(.t1)", unmatched = "target"),
        Page("14d", ":not(.t1).t2", unmatched = "target"),
        Page("14e", "p:not(.t1):not(.t2)", unmatched = "t1"),
        Page("14e", "div:not(.t1)", "t2"),
        Page("14e", "address:not(.t5):not(.t5)", unmatched = "t3"),
        Page("15", "#t1", "t1"),
        Page("15", "li#t2", "t2"),
        Page("15", "li#t3", "t3"),
        Page("15", "#t4", unmatched = "t3"),
        Page("15b", "#test#fail", unmatched = "test"),
        Page("15b", "#fail#test", unmatched = "test"),
        Page("15b", "#fail", unmatched = "test"),
        Page("15b", "#pass#pass", "pass"),
        Page("16", "p.test *:link", "a"),
        Page("18a", ".b a:link", "t2"),
        Page("18a", ".c :link", "t3"),
        Page("21b", "p:target", unmatched = "t1"),
        Page("21c", ":root", "html"),
        Page("21c", ":target", unmatched = "html"),
        Page("22", "li:lang(en-GB)", "t1 t2", "t3 t4"),
        Page("25", "input:checked", "t1"),
        Page("25", "input:checked + span", "t2"),
        Page("27", "*:root", "t1"),
        Page("27b", "* html", unmatched = "html body"),
        Page("27b", "* :root", unmatched = "html body"),
        Page("28", "ul > li:nth-child(odd)", "t1 t2 t3"),
        Page("28", "ol > li:nth-child(even)", "t4 t5 t6"),
        Page("28", "table.t1 tr:nth-child(-n+4)", "t7 t8 t9 t10"),
        Page("28", "table.t2 td:nth-child(3n+1)", "t11 t12 t13 t14 t15 t16 t17 t18 t19"),
        Page("29", "ul > li:nth-last-child(odd)", "t1 t2 t3"),
        Page("29", "ol > li:nth-last-child(even)", "t4 t5 t6"),
        Page("29", "table.t1 tr:nth-last-child(-n+4)", "t7 t8 t9 t10"),
        Page("29", "table.t2 td:nth-last-child(3n+1)", "t11 t12 t13 t14 t15 t16 t17 t18 t19"),
        Page("30", "p:nth-of-type(3)", "t1"),
        Page("30", "dl > :nth-of-type(3n+1)", "t2 t3 t4 t5"),
        Page("31", "p:nth-last-of-type(3)", "t1"),
        Page("31", "dl > :nth-last-of-type(3n+1)", "t2 t3 t4 t5"),
        Page("32", ".t1 td:first-child", "t1 t2 t3"),
        Page("32", "p > *:first-child", "t4"),
        Page("33", ".t1 td:last-child", "t1 t2 t3"),
        Page("33", "p > *:last-child", "t4"),
        Page("34", "address:first-of-type", "t1"),
        Page("35", "address:last-of-type", "t3", "t1 t2"),
        Page("36", "p:only-child", "t1"),
        Page("37", ".t1 :only-of-type", "t1"),
        Page("43", "div.t1 p", "t1 t2"),
        Page("43b", "div.t1 p", unmatched = "t3"),
        Page("44", "div > p.test", "t1 t2", "t3"),
        Page("44b", "div > p.test", unmatched = "t1"),
        Page("44c", ".fail > div", unmatched = "t1 t2"),
        Page("44d", "#fail > div", unmatched = "unstyled"),
        Page("45", "div.stub > p + p", "t1 t2"),
        Page("45b", "div.stub > p + p", unmatched = "t1 t4 t5"),
        Page("45c", ".fail + div", unmatched = "t1 t2"),
        Page("46", "div.stub > p ~ p", "t1 t2 t3"),
        Page("46b", "div.stub > p ~ p", unmatched = "first"),
        Page("47", "div.stub *:not(p)", "t1 t2 t3 t4", "t5"),
        Page("48", "div.stub > *|*", "address s t u"),
        Page("48", "div.stub > *|*:not(*)", unmatched = "address s t u"),
        Page("54", "div.stub *:not([title^=\"si on\"])", "p p:2 span"),
        Page("55", "div.stub *:not([title\$=\"tait\"])", "p p:2 span"),
        Page("56", "div.stub *:not([title*=\" on\"])", "p p:2 span"),
        Page("59", "div.stub *:not(.foo)", "p p:2 span"),
        Page("60", "div.stub *:not(#foo)", "p foo2 span"),
        Page("66b", "p:not(:target)", "t1"),
        Page("67", "div.stub *:not(:lang(fr))", "t1 t2 t3"),
        Page("70", "input:not(:checked)", "t1"),
        Page("70", "input:not(:checked) + span", "t2"),
        Page("72", "p:not(:root)", "t1"),
        Page("72b", "html:not(:root)", unmatched = "html"),
        Page("72b", "test:not(:root)", unmatched = "html"),
        Page("73", "ul > li:not(:nth-child(odd))", "t1 t2 t3"),
        Page("73", "ol > li:not(:nth-child(even))", "t4 t5 t6"),
        Page("73", "table.t1 tr:not(:nth-child(-n+4))", "t7 t8"),
        Page(
            "73",
            "table.t2 td:not(:nth-child(3n+1))",
            "t9 t10 t11 t12 t13 t14 t15 t16 t17 t18 t19 t20 t21 t22 t23"
        ),
        Page("74", "ul > li:not(:nth-last-child(odd))", "u1 u2 u3"),
        Page("74", "ol > li:not(:nth-last-child(even))", "o1 o2 o3"),
        Page("74", "table.t1 tr:not(:nth-last-child(-n+4))", "r1 r2"),
        Page(
            "74",
            "table.t2 td:not(:nth-last-child(3n+1))",
            "c1 c2 c3 c4 c5 c6 c7 c8 c9 c10 c11 c12 c13 c14 c15"
        ),
        Page("75", "p:not(:nth-of-type(3))", "t1 t2"),
        Page("75", "dl > *:not(:nth-of-type(3n+1))", "t3 t4 t5 t6 t7 t8 t9 t10"),
        Page("75b", "p:not(:nth-of-type(3))", unmatched = "u1 u2 u3 u4 u5 u6"),
        Page("75b", "dl > *:not(:nth-of-type(3n+1))", unmatched = "u1 u2 u3 u4 u5 u6"),
        Page("76", "p:not(:nth-last-of-type(3))", "t1 t2", "u1 u2 u3 u4 u5 u6"),
        Page("76", "dl > *:not(:nth-last-of-type(3n+1))", "t3 t4 t5 t6 t7 t8 t9 t10", "u1 u2 u3 u4 u5 u6"),
        Page("77", ".t1 td:not(:first-child)", "t1 t2 t3 t4 t5 t6", "f1 f2 f3"),
        Page("77", "p > *:not(:first-child)", unmatched = "f4"),
        Page("77b", ".t1 td:not(:first-child)", unmatched = "first1 first2 first3"),
        Page("77b", "p > *:not(:first-child)", unmatched = "span1"),
        Page("78", ".t1 td:not(:last-child)", "t1 t2 t3 t4 t5 t6", "t1_3"),
        Page("78", "p > *:not(:last-child)", unmatched = "s1"),
        Page("78b", ".t1 td:not(:last-child)", unmatched = "t1_3 t2_3 t3_3"),
        Page("78b", "p > *:not(:last-child)", unmatched = "t7"),
        Page("79", "address:not(:first-of-type)", "t1 t2"),
        Page("80", "address:not(:last-of-type)", "t1 t2", "u1"),
        Page("81", "p:not(:only-child)", "t1", "t2"),
        Page("81b", "p:not(:only-child)", unmatched = "t2"),
        Page("82", ".t1 *:not(:only-of-type)", "t1 t2", "t3"),
        Page("83", "p:not(:not(p))", "p"),
        Page("86", "blockquote > div p", "t1"),
        Page("87", "blockquote + div ~ p", "p"),
        Page("88", "blockquote + div p", "t1"),
        Page("89", "blockquote div > p", "t1"),
        Page("90", "blockquote ~ div + p", "p"),
        Page("92", "div.myTest *|testA", "t1"),
        Page("93", "|testA", "t1"),
        Page("95", "div.test *|*", "t1 t2 t3 t4 t5"),
        Page("96", "div.test |*", "t1 t2 t3"),
        Page("96b", "div.test |*", unmatched = "u1 u2"),
        Page("104", "*|*[*|title]", "t1 t3 t4", "t2"),
        Page("105", "*|*[*|title=\"si on chantait\"]", "p r s", "q q:2"),
        Page("106", "*|*[*|class~=\"deux\"], *|*[*|foo~=\"deux\"]", "p r s", "q q:2"),
        Page("108", "*|*[*|title^=\"si on\"]", "p r s", "q t"),
        Page("109", "*|*[*|title\$=\"tait\"]", "p r s", "q t"),
        Page("110", "*|*[*|title*=\"on ch\"]", "p r s", "q t"),
        Page("111", "*|*[|title]", "t1 t3", "t2"),
        Page("111b", "*|*[|title]", unmatched = "t2"),
        Page("112", "*|*[|title=\"si on chantait\"]", "p r", "q s t"),
        Page("113", "*|*[|class~=\"foo\"]", "t1 t2", "u1 u2"),
        Page("114", "*|*[|lang|=\"foo-bar\"], *|*[|myattr|=\"tat-tut\"]", "t1 t2", "u1 u2 u3"),
        Page("115", "*|*[|title^=\"si on\"]", "p r", "q s t"),
        Page("116", "*|*[|title\$=\"tait\"]", "p r", "q s t"),
        Page("117", "*|*[|title*=\"on ch\"]", "p r", "q s t"),
        Page("119", "div.stub > *:not(*|div)", "t1 t2 t3 t4"),
        Page("119", "div.test > *:not(*|p):not(*|div)", "t5 t6 t7 t8"),
        Page("120", "div.stub > *:not(|p)", "t1 t2 t3 t5"),
        Page("120", "div.stub > *|l > *:not(|p)", unmatched = "t4"),
        Page("122", "div.stub > *|*", "address s t u"),
        Page("122", "div.stub > *|*:not(*|*)", unmatched = "address s t u"),
        Page("123", "div.stub > *|*:not(|*)", "t1 t2 t3"),
        Page("123b", "div.stub > *|*:not(|*)", unmatched = "t1"),
        Page("130", "div.stub *|*:not([*|title])", "t1", "u1 u2"),
        Page("130b", "div.stub *|*:not([*|title])", unmatched = "t2 t3"),
        Page("131", "div.stub *|*:not([*|title=\"si on chantait\"])", "t1 t2", "t3 t4"),
        Page("131b", "div.stub *|*:not([*|title=\"si on chantait\"])", unmatched = "t3 t4"),
        Page("134", "div.stub *|*:not([*|title^=\"si on\"])", "p:2 q t", "p r s"),
        Page("135", "div.stub *|*:not([*|title\$=\"tait\"])", "p:2 q t", "p r s"),
        Page("136", "div.stub *|*:not([*|title*=\"on ch\"])", "p:2 q t", "p r s"),
        Page("137", "div.stub *|*:not([|title])", "t1", "t2"),
        Page("137b", "div.stub *|*:not([|title])", unmatched = "r"),
        Page("138", "div.stub *|*:not([|title=\"si on chantait\"])", "t1 t2 t3", "t4"),
        Page("138b", "div.stub *|*:not([|title=\"si on chantait\"])", unmatched = "t2"),
        Page("139", "div.stub *|*:not([|class~=\"foo\"])", "t1 t2"),
        Page("139b", "div.stub *|*:not([|class~=\"foo\"])", unmatched = "t1 t3"),
        Page("140", "div.stub *|*:not([|lang|=\"foo-bar\"])", "t1 t2 t3", "u1 u2"),
        Page("141", "div.stub *|*:not([|title^=\"si on\"])", "q s t", "p r"),
        Page("142", "div.stub *|*:not([|title\$=\"tait\"])", "q s t", "p r"),
        Page("143", "div.stub *|*:not([|title*=\"on ch\"])", "q s t", "p r"),
        Page("144", "div :not(:enabled):not(:disabled)", "t1"),
        Page("145a", "line:nth-of-type(odd)", "t1 t2 t3 t4 t5 t6 t7 t8", "u1 u2 u3 u4 u5 u6 u7"),
        Page("145b", "line:nth-of-type(odd)", unmatched = "t2 t4 t6 t8 t10 t12 t14"),
        Page(
            "146a",
            "line:nth-child(3n-1)",
            "t1 t2 t3 t4 t5 t6 t7",
            "u1 u2 u3 u4 u5 u6 u7 u8 u9 u10 u11 u12 u13 u14"
        ),
        Page(
            "147a",
            "line:nth-last-of-type(3n-1)",
            "t1 t2 t3 t4 t5 t6 t7",
            "u1 u2 u3 u4 u5 u6 u7 u8 u9 u10 u11 u12 u13 u14"
        ),
        Page("148", "p:empty", unmatched = "p"),
        Page("149", "address:empty", "address"),
        Page("149b", "address:empty", "address"),
        Page("150", "address:empty", "t1"),
        Page("151", "address:empty", unmatched = "address"),
        Page("152", "address:empty", unmatched = "address"),
        Page("153", "address:empty", "t1"),
        Page("155a", ".\\5cm", unmatched = "p"),
        Page("155b", ".two\\ words", unmatched = "p"),
        Page("155c", ".one.word", unmatched = "p"),
        Page("155d", ".one\\.word", "p"),
        Page("170", List(1025) { "span" }.joinToString(", "), "span"),
        Page("170a", List(1025) { ".span" }.joinToString(", "), "p"),
        Page("170b", ".span".repeat(1025), "p"),
        Page("170c", "p" + ":not(.span)".repeat(1025), "p"),
        Page("170d", "p" + ":first-child".repeat(1025), "p"),
        Page("171", ".fail", unmatched = "t1"),
        Page("172a", "testA[|attribute]", unmatched = "testA"),
        Page("172a", "testB[|attribute=\"fail\"]", unmatched = "testB"),
        Page("172a", "testC[|attribute~=\"fail\"]", unmatched = "testC"),
        Page("172a", "testD[|attribute^=\"fail\"]", unmatched = "testD"),
        Page("172a", "testE[|attribute*=\"fail\"]", unmatched = "testE"),
        Page("172a", "testF[|attribute\$=\"fail\"]", unmatched = "testF"),
        Page("172a", "testG[|attribute|=\"fail\"]", unmatched = "testG"),
        Page("173a", "testA[*|attribute]", "testA"),
        Page("173a", "testB[*|attribute=\"pass\"]", "testB"),
        Page("173a", "testC[*|attribute~=\"pass\"]", "testC"),
        Page("173a", "testD[*|attribute^=\"pass\"]", "testD"),
        Page("173a", "testE[*|attribute*=\"pass\"]", "testE"),
        Page("173a", "testF[*|attribute\$=\"pass\"]", "testF"),
        Page("173a", "testG[*|attribute|=\"pass\"]", "testG"),
        Page("173b", "testA[*|attribute]", "testA"),
        Page("173b", "testB[*|attribute=\"pass\"]", "testB"),
        Page("173b", "testC[*|attribute~=\"pass\"]", "testC"),
        Page("173b", "testD[*|attribute^=\"pass\"]", "testD"),
        Page("173b", "testE[*|attribute*=\"pass\"]", "testE"),
        Page("173b", "testF[*|attribute\$=\"pass\"]", "testF"),
        Page("173b", "testG[*|attribute|=\"pass\"]", "testG"),
        Page("174a", "testA[*|attribute=\"pass\"]", "t1"),
        Page("174a", "testB[*|attribute=\"pass\"]", "t2"),
        Page("174b", "testA:not([*|attribute=\"pass\"])", unmatched = "t1"),
        Page("174b", "testB:not([*|attribute=\"pass\"])", unmatched = "t2"),
        Page("175b", ".\\13", unmatched = "p"),
        Page("175c", ".\\31 \\33", "p"),
        Page("176", "p:not(#other).class:not(.fail).test#id#id", "id"),
        Page("176", "div:not(#theid).class:not(.fail).test#theid#theid", unmatched = "theid"),
        Page("176", "div:not(#other).notclass:not(.fail).test#theid#theid", unmatched = "theid"),
        Page("176", "div:not(#other).class:not(.test).test#theid#theid", unmatched = "theid"),
        Page("176", "div:not(#other).class:not(.fail).nottest#theid#theid", unmatched = "theid"),
        Page("176", "div:not(#other).class:not(.fail).nottest#theid#other", unmatched = "theid"),
        Page("182", "foo\\:bar", unmatched = "t1"),
        Page("184a", "p[class\$=\"\"]", unmatched = "p p:2"),
        Page("184b", "p[class^=\"\"]", unmatched = "p p:2"),
        Page("184c", "p[class*=\"\"]", unmatched = "p p:2"),
        Page("184d", "p:not([class\$=\"\"])", "p p:2"),
        Page("184e", "p:not([class^=\"\"])", "p p:2"),
        Page("184f", "p:not([class*=\"\"])", "p p:2")
    )

    private fun readPage(number: String): TreeNode = wptXmlPage("css/selectors/old-tests/css3-modsel-$number.xml")

    private fun TreeNode.find(name: String): TreeNode {
        getElementById(name)?.let { return it }
        val position = name.substringAfter(':', "1").toInt()
        return elementsNamed(name.substringBefore(':'))[position - 1]
    }

    @Test
    fun `matching elements`() {
        assertEquals(160, pages.distinctBy { it.number }.size, "Number of pages")
        runCases(expectedCount = 246) {
            for (page in pages) case("css3-modsel-${page.number}.xml: ${page.selector.take(100)}") {
                val document = readPage(page.number)
                val expected = page.matched.names().map { it to true } + page.unmatched.names().map { it to false }
                val actual = expected.map { (name) -> name to document.find(name).matches(page.selector) }
                assertEquals(expected, actual)
            }
        }
    }

    private fun String.names() = split(' ').filter { it.isNotEmpty() }

    private val invalidSelectors = listOf(
        "49" to "div.stub > *|*:not()",
        "154" to "p,",
        "155" to ".5cm",
        "156" to "foo % address, p",
        "156b" to "foo % address, p",
        "156c" to "foo % address, p",
        "157" to "[*=test]",
        "158" to "[*|*=test]",
        "160" to "p:subject",
        "161" to ":canvas",
        "161" to ":viewport",
        "161" to ":window",
        "161" to ":menu",
        "161" to ":table",
        "161" to ":select",
        "161" to "::canvas",
        "161" to "::viewport",
        "161" to "::window",
        "161" to "::menu",
        "161" to "::table",
        "161" to "::select",
        "175a" to ".13",
        "177a" to "p:selection",
        "177b" to "p::first-child",
        "178" to "p:not(:first-line)",
        "178" to "p:not(:after)",
        "183" to "..test",
        "183" to ".foo..quux",
        "183" to ".bar."
    )

    @Test
    fun `invalid selectors`() {
        assertEquals(15, invalidSelectors.distinctBy { it.first }.size, "Number of pages")
        runCases(expectedCount = 29) {
            for ((number, selector) in invalidSelectors) case("css3-modsel-$number.xml: $selector") {
                assertInvalid(selector)
            }
        }
    }

    @Test
    fun `matching elements after the tree changes`() = runCases(expectedCount = 5) {
        case("css3-modsel-d1.xml") {
            val document = readPage("d1")
            document.byId("test").appendChild(TreeNode.createText("This line should be green."))
            document.assertMatches("#test:not(:empty)", "test")
        }
        case("css3-modsel-d1b.xml") {
            val document = readPage("d1b")
            document.byId("test1").appendChild(TreeNode.createText(""))
            document.byId("test2").appendChild(TreeNode.createText(" "))
            document.assertMatches("#test1:empty", "test1")
            document.assertNotMatches("#test2:empty", "test2")
        }
        case("css3-modsel-d2.xml") {
            val document = readPage("d2")
            val selector = "#stub ~ div div + div > div"
            document.assertNotMatches(selector, "test")
            val parent = document.byId("test").parent!!
            parent.parent!!.insertBefore(TreeNode.createElement("div"), parent)
            document.assertMatches(selector, "test")
        }
        case("css3-modsel-d3.xml") {
            val document = readPage("d3")
            document.elementsNamed("t")[1].setAttribute("attribute", "start middle end")
            document.assertMatches(
                "stub ~ [|attribute^=start]:not([|attribute~=mid])[|attribute*=dle][|attribute\$=end] ~ t",
                "target"
            )
        }
        case("css3-modsel-d4.xml") {
            val document = readPage("d4")
            val two = document.byId("two")
            two.parent!!.insertBefore(document.byId("three").nextSibling!!, two)
            document.assertNotMatches("#two:first-child", "two")
            document.assertMatches("#three:last-child", "three")
        }
    }
}
