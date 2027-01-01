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

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class HtmlStateTest {
    private fun parse(html: String): TreeNode = HTMLParser().parse("<!DOCTYPE html>$html")

    private fun fragment(html: String): TreeNode =
        HTMLParser().parseFragment(html, TreeNode.createElement("div"))

    /** The IDs of the elements that [matches] is true for, separated by spaces. */
    private fun TreeNode.ids(matches: HtmlState.(TreeNode) -> Boolean): String {
        val state = HtmlState()
        return descendants().filter { it.type == NodeType.ELEMENT && it.hasAttribute("id") && state.matches(it) }
            .joinToString(" ") { it.getAttribute("id")!! }
    }

    private fun idsIn(html: String, matches: HtmlState.(TreeNode) -> Boolean): String = parse(html).ids(matches)

    @Test
    fun linksAreAnchorsAndAreasWithAnHref() {
        val html = "<a id=a href></a><a id=b></a><area id=c href=x><link id=d href=x>" +
            "<svg><a id=e href=x></a><a id=f xlink:href=x></a><a id=g></a></svg>"
        assertEquals("a c e f", idsIn(html) { isLink(it) })
    }

    @Test
    fun possibleCustomElementsAreNotDefined() {
        val html = "<p id=a></p><x-y id=b></x-y><unknown id=c></unknown><p is id=d></p><font-face id=e></font-face>" +
            "<svg><x-y id=f></x-y><g is=x id=g></g></svg><x-é id=h></x-é>"
        assertEquals("a c e f g", idsIn(html) { isDefined(it) })
    }

    @Test
    fun openAndMediaStates() {
        val html = "<details id=a open></details><details id=b></details><dialog id=c open></dialog>" +
            "<div id=d open></div><video id=e autoplay muted></video><audio id=f></audio><p id=g muted></p>"
        assertEquals("a c", idsIn(html) { isOpen(it) })
        assertEquals("e f", idsIn(html) { isPaused(it) })
        assertEquals("e", idsIn(html) { isMuted(it) })
    }

    @Test
    fun onlyTheFirstLegendOfADisabledFieldsetStaysEnabled() {
        val html = """
            <fieldset id=f1 disabled>
              <div><legend><input id=a></legend></div>
              <legend><input id=b><fieldset id=f2><input id=c></fieldset></legend>
              <legend><input id=d></legend>
              <fieldset id=f3><legend><button id=e></button></legend></fieldset>
              <object id=f></object><output id=g></output>
            </fieldset>
            <fieldset id=f4><select id=h></select><textarea id=i disabled></textarea></fieldset>
        """
        assertEquals("f1 a d f3 e i", idsIn(html) { isDisabled(it) })
        assertEquals("b f2 c f4 h", idsIn(html) { isEnabled(it) })
    }

    @Test
    fun optionsAreDisabledByTheirOptgroupOrSelect() {
        val html = """
            <select disabled><optgroup id=g1><option id=a></optgroup></select>
            <select><optgroup id=g2 disabled><option id=b></optgroup><option id=c disabled><option id=d></select>
            <datalist><option id=e></datalist>
            <fieldset disabled><select id=s><option id=f></select></fieldset>
        """
        assertEquals("g1 a g2 b c s f", idsIn(html) { isDisabled(it) })
        assertEquals("d e", idsIn(html) { isEnabled(it) })
    }

    @Test
    fun lastCheckedRadioButtonOfAGroupIsChecked() {
        val html = """
            <input type=radio name=x id=a checked><input type=RADIO name=x id=b checked>
            <input type=radio name=X id=c checked><input type=radio id=d checked><input type=radio id=e checked>
            <form id=f><input type=radio name=x id=g checked></form><input type=radio name=x id=h form=f>
            <input type=checkbox id=i checked><input id=j checked>
        """
        assertEquals("b c d e g i", idsIn(html) { isChecked(it) })
        assertEquals("a h", idsIn(html) { isUnchecked(it) })
    }

    @Test
    fun radioButtonsInAFragmentUncheckEachOtherOnlyInAForm() {
        val html = "<input type=radio name=x id=a checked><input type=radio name=x id=b checked>" +
            "<form><input type=radio name=x id=c checked><input type=radio name=x id=d checked></form>"
        assertEquals("a b d", fragment(html).ids { isChecked(it) })
        val template = assertNotNull(parse("<template id=t>$html</template>").getElementById("t")?.templateContent)
        assertEquals("a b d", template.ids { isChecked(it) })
    }

    @Test
    fun indeterminateElements() {
        val html = """
            <input type=radio id=a><input type=radio name=x id=b><input type=radio name=x id=c>
            <input type=radio name=y id=d><input type=radio name=y id=e checked>
            <input type=checkbox id=f><progress id=g></progress><progress id=h value></progress>
        """
        assertEquals("a b c g", idsIn(html) { isIndeterminate(it) })
        assertEquals("d f", idsIn(html) { isUnchecked(it) })
    }

    @Test
    fun selectedOptions() {
        val html = """
            <select><option id=a disabled><optgroup disabled><option id=b></optgroup><option id=c><option id=d></select>
            <select><option id=e selected><option id=f selected disabled><option id=g></select>
            <select size=2><option id=h></select><select size=0><option id=i></select>
            <select size=" +1x"><option id=j></select><select size=-1><option id=k></select>
            <select multiple><option id=l><option id=m selected><option id=n selected></select>
            <select multiple size=1><option id=o></select>
            <datalist><option id=p selected><option id=q></datalist>
            <select><option id=r disabled></select>
        """
        assertEquals("c f j k m n p", idsIn(html) { isChecked(it) })
        assertEquals("a b d e g h i l o q r", idsIn(html) { isUnchecked(it) })
    }

    @Test
    fun optionsInNestedOptgroupsAreNotInTheList() {
        val select = TreeNode.createElement("select")
        val outer = TreeNode.createElement("optgroup")
        val inner = TreeNode.createElement("optgroup")
        val nested = TreeNode.createElement("option")
        val listed = TreeNode.createElement("option")
        select.appendChild(outer)
        outer.appendChild(inner)
        inner.appendChild(nested)
        outer.appendChild(listed)
        val state = HtmlState()
        assertFalse(state.isChecked(nested))
        assertTrue(state.isChecked(listed))
    }

    @Test
    fun defaultElements() {
        val html = """
            <form id=f><button type=button id=a></button><button command=x id=b></button>
              <button type=x id=c disabled></button><input type=submit id=d></form>
            <form><input type=image id=e><button id=g></button></form>
            <button id=h></button><button form=f id=i></button>
            <input type=radio name=x id=j checked><input type=radio name=x id=k checked><input id=l checked>
            <select><option id=m selected><option id=n selected></select>
        """
        assertEquals("c e j k m n", idsIn(html) { isDefault(it) })
    }

    @Test
    fun requiredAndOptional() {
        val html = """
            <input id=a required><input id=b><input type=hidden id=c required><input type=range id=d>
            <input type=file id=e required><select id=f required></select><textarea id=g></textarea>
            <button id=h required></button>
        """
        assertEquals("a e f", idsIn(html) { isRequired(it) })
        assertEquals("b g", idsIn(html) { isOptional(it) })
    }

    @Test
    fun readWriteElements() {
        val html = """
            <input id=a><input id=b readonly><input id=c disabled><input id=d type=checkbox>
            <textarea id=e></textarea><p id=f></p>
            <div id=g contenteditable><p id=h></p><p id=i contenteditable=x></p><input id=j type=checkbox>
              <div id=k contenteditable=FALSE><p id=l></p><p id=m contenteditable=plaintext-only></p></div>
              <svg id=n><rect id=o></rect><foreignObject><p id=p></p></foreignObject></svg></div>
        """
        assertEquals("a e g h i m n", idsIn(html) { isReadWrite(it) })
        assertEquals("b c d f j k l p", idsIn(html) { isReadOnly(it) })
    }

    @Test
    fun placeholderIsShownForAnEmptyValue() {
        val html = """
            <input id=a placeholder=x><input id=b placeholder><input id=c placeholder=x value=" ">
            <input id=d placeholder=x type=number value=abc><input id=e placeholder=x type=date>
            <input id=f placeholder=x type=url value=" "><input id=g placeholder=x value="&#10;"><input id=h>
            <input id=i placeholder=x type=email multiple value=" , "><input id=j placeholder=x type=email value=" ">
            <textarea id=k placeholder=x></textarea><textarea id=l placeholder=x> </textarea>
        """
        assertEquals("a b d f g j k", idsIn(html) { isPlaceholderShown(it) })
    }

    /** "in", "out" or "neither" for an input with these attributes. */
    private fun range(attributes: String): String {
        val input = assertNotNull(parse("<input id=a $attributes>").getElementById("a"))
        val state = HtmlState()
        return when {
            state.isInRange(input) -> if (state.isOutOfRange(input)) "both" else "in"
            state.isOutOfRange(input) -> "out"
            else -> "neither"
        }
    }

    @Test
    fun numbersInRange() {
        assertEquals("neither", range("type=number value=1"))
        assertEquals("neither", range("type=text min=2 value=1"))
        assertEquals("neither", range("type=number min=x value=1"))
        assertEquals("in", range("type=number min=2"))
        assertEquals("out", range("type=number min=2 value=1"))
        assertEquals("out", range("type=number max=-1 value=0"))
        assertEquals("in", range("type=number min=0 value=-0"))
        assertEquals("out", range("type=number min=' +5px' value=4.9"))
        assertEquals("out", range("type=number min=5.e1 value=49"))
        assertEquals("in", range("type=number min=.5 value=.5"))
        assertEquals("in", range("type=number min=5 value=+4"))
        assertEquals("in", range("type=number min=5 value=4."))
        assertEquals("in", range("type=number min=5 value=-1e999999999999999999999"))
        assertEquals("out", range("type=number min=5 value=1e-999999999999999999999"))
        assertEquals("in", range("type=number min=1 value=0.${"0".repeat(500)}1e501"))
        assertEquals("out", range("type=number min=2 value=1 step=any"))
        assertEquals("in", range("type=number min=1.7976931348623157e308 value=1.7976931348623157e308"))
        assertEquals("neither", range("type=number max=1.7976931348623159e308 value=1"))
        assertEquals("neither", range("type=number min=2 value=1 readonly"))
        assertEquals("neither", range("type=number min=2 value=1 disabled"))
        val document = parse("<datalist><input id=a type=number min=2 value=1></datalist>")
        assertEquals("", document.ids { isOutOfRange(it) || isInRange(it) })
    }

    @Test
    fun rangeInputsAreOutOfRangeOnlyWithoutAPossibleValue() {
        assertEquals("in", range("type=range value=500"))
        assertEquals("out", range("type=range max=-1"))
        assertEquals("out", range("type=range min=5 max=4 value=x"))
        assertEquals("in", range("type=range min=5 max=4 value=1e999"))
    }

    @Test
    fun datesAndTimesInRange() {
        assertEquals("out", range("type=date min=2024-02-29 value=2024-02-28"))
        assertEquals("neither", range("type=date min=2023-02-29 value=2023-02-28"))
        assertEquals("neither", range("type=date min=1900-02-29 value=1900-02-28"))
        assertEquals("out", range("type=date max=9999-12-31 value=10000-01-01"))
        assertEquals("out", range("type=date max=99999999999999999999-01-01 value=100000000000000000000-01-01"))
        assertEquals("in", range("type=date max=0000099999-01-01 value=99998-01-01"))
        assertEquals("neither", range("type=date max=0000-01-01"))
        assertEquals("neither", range("type=date max=' 2020-01-01'"))
        assertEquals("out", range("type=month min=2020-02 value=2020-01"))
        assertEquals("neither", range("type=month min=2020-13"))
        assertEquals("in", range("type=week max=2020-W53 value=2020-W53"))
        assertEquals("neither", range("type=week max=2021-W53"))
        assertEquals("neither", range("type=week max=2020-w05"))
        assertEquals("out", range("type=datetime-local min=2020-01-01T10:00 value='2020-01-01 09:59:59.999'"))
        assertEquals("in", range("type=datetime-local min=2020-01-01T10:00 value='2020-01-01 10:00'"))
        assertEquals("neither", range("type=datetime-local min=2020-01-01t10:00"))
        assertEquals("out", range("type=time min=10:00:00.1234 value=10:00:00.123"))
        assertEquals("in", range("type=time min=10:00:00.1234 value=10:00:00.1230"))
        assertEquals("neither", range("type=time min=10:00:60"))
        assertEquals("neither", range("type=time min=10:00:00."))
        assertEquals("neither", range("type=time min=24:00"))
    }

    @Test
    fun timeRangeCanGoPastMidnight() {
        assertEquals("in", range("type=time min=22:00 max=06:00 value=23:00"))
        assertEquals("in", range("type=time min=22:00 max=06:00 value=06:00"))
        assertEquals("out", range("type=time min=22:00 max=06:00 value=12:00"))
        assertEquals("out", range("type=date min=2020-02-02 max=2020-01-01 value=2020-01-15"))
    }

    private fun validity(html: String, id: String = "a"): Boolean? =
        HtmlState().validity(assertNotNull(parse(html).getElementById(id)))

    private fun inputValidity(attributes: String): Boolean? = validity("<input id=a $attributes>")

    @Test
    fun requiredControlsWithoutAValueAreInvalid() {
        assertEquals(false, inputValidity("required"))
        assertEquals(true, inputValidity("required value=x"))
        assertEquals(false, inputValidity("type=number required value=x"))
        assertEquals(false, inputValidity("type=date required value=2023-02-29"))
        assertEquals(false, inputValidity("type=url required value=' '"))
        assertEquals(false, inputValidity("type=checkbox required"))
        assertEquals(false, inputValidity("type=file required value=x"))
        assertEquals(true, inputValidity("type=color required"))
        assertNull(inputValidity("required readonly"))
        assertNull(inputValidity("required disabled"))
        assertNull(inputValidity("type=hidden required"))
        assertNull(validity("<datalist><input id=a required></datalist>"))
        assertEquals(false, validity("<textarea id=a required></textarea>"))
        assertEquals(true, validity("<textarea id=a required> </textarea>"))
        assertEquals(true, validity("<button id=a></button>"))
        assertNull(validity("<button id=a type=button></button>"))
        assertNull(validity("<p id=a></p>"))
    }

    @Test
    fun oneRequiredRadioButtonMakesItsGroupRequired() {
        val html = "<input type=radio name=x id=a><input type=radio name=x id=b required disabled>"
        assertEquals(false, validity(html))
        assertNull(validity(html, "b"))
        assertEquals(true, validity("$html<input type=radio name=x checked>"))
        assertEquals(true, validity("<input type=radio id=a><input type=radio required>"))
    }

    @Test
    fun requiredSelectNeedsMoreThanThePlaceholderLabel() {
        fun select(attributes: String, content: String) = 
            validity("<select id=a required $attributes>$content</select>")
        assertEquals(false, select("", ""))
        assertEquals(false, select("", "<option value=''>Pick one<option>x"))
        assertEquals(false, select("", "<option> <script>x</script>"))
        assertEquals(true, select("", "<option>x"))
        assertEquals(true, select("", "<option value=x><option value='' selected>"))
        assertEquals(true, select("", "<optgroup><option value=''></optgroup>"))
        assertEquals(false, select("size=2", "<option>x"))
        assertEquals(true, select("size=2", "<option value='' selected>"))
        assertEquals(false, select("multiple", "<option>x"))
        assertEquals(true, select("multiple readonly", "<option>x<option selected>y"))
        assertEquals(false, select("multiple size=1", "<option value='' selected>x"))
    }

    @Test
    fun emailAddresses() {
        for (address in listOf("a@b", "a.b!#$%&'*+/=?^_`{|}~-@c-d.e", " a@b\n", "a@${"b".repeat(63)}", ".@1")) {
            assertEquals(true, inputValidity("type=email value=\"$address\""), address)
        }
        val invalid = listOf(
            "a", "@b", "a@", "a@b.", "a@.b", "a@-b", "a@b-", "a@b@c", "a b@c", "é@b", "a@é", "a@b,c@d",
            "a@${"b".repeat(64)}"
        )
        for (address in invalid) assertEquals(false, inputValidity("type=email value=\"$address\""), address)
        assertEquals(true, inputValidity("type=email multiple value=' a@b , c@d '"))
        assertEquals(true, inputValidity("type=email multiple value=' '"))
        assertEquals(false, inputValidity("type=email multiple value='a@b,'"))
    }

    @Test
    fun steps() {
        assertEquals(true, inputValidity("type=number value=1.5"))
        assertEquals(false, inputValidity("type=number min=0 value=1.5"))
        assertEquals(true, inputValidity("type=number min=0.5 value=1.5"))
        assertEquals(true, inputValidity("type=number min=0 value=1.5 step=ANY"))
        assertEquals(false, inputValidity("type=number min=0 value=1.5 step=-0.5"))
        assertEquals(true, inputValidity("type=number min=0 value=0.3 step=0.1"))
        assertEquals(true, inputValidity("type=number min=-1 value=3.6 step=2.3"))
        assertEquals(true, inputValidity("type=number min=-12345678.9 value=0 step=1e-12"))
        assertEquals(false, inputValidity("type=number min=0 value=17 step=3e-15"))
        assertEquals(false, inputValidity("type=number min=0 value=1e-300 step=1e300"))
        assertEquals(false, inputValidity("type=date min=2024-02-28 value=2024-03-02 step=2"))
        assertEquals(true, inputValidity("type=date min=2023-02-28 value=2023-03-02 step=2"))
        val leapYear = "100000000000000000000"
        assertEquals(true, inputValidity("type=date min=$leapYear-02-28 value=$leapYear-03-01 step=2"))
        assertEquals(false, inputValidity("type=month min=2020-12 value=2021-02 step=3"))
        assertEquals(true, inputValidity("type=week min=2020-W53 value=2021-W02 step=2"))
        assertEquals(false, inputValidity("type=time min=10:00 value=10:00:30"))
        assertEquals(true, inputValidity("type=time min=10:00 value=10:00:30 step=0.5"))
        assertEquals(false, inputValidity("type=datetime-local min=2020-01-01T00:00 value=2020-01-02T00:00:01"))
        assertNull(inputValidity("type=number min=0 value=1 step=0.333333333333333333333"))
    }

    @Test
    fun rangeInputsAreMovedToAStepIfThereIsOne() {
        assertEquals(true, inputValidity("type=range min=0 max=10 step=3 value=4"))
        assertEquals(true, inputValidity("type=range max=5 step=10 value=-20"))
        assertEquals(false, inputValidity("type=range max=5 step=10 value=-1"))
        assertEquals(true, inputValidity("type=range max=0 step=0.1 value=-0.3"))
        assertEquals(false, inputValidity("type=range max=-1"))
    }

    @Test
    fun urlValuesAndPatternsAreNeitherValidNorInvalid() {
        assertNull(inputValidity("type=url value=http://example.com"))
        assertEquals(true, inputValidity("type=url"))
        assertNull(inputValidity("pattern=a value=a"))
        assertEquals(true, inputValidity("pattern=a"))
        assertEquals(true, inputValidity("type=number pattern=a value=1"))
        assertEquals(false, inputValidity("type=email pattern=a value=a"))
    }

    @Test
    fun formsAndFieldsetsDependOnTheirControls() {
        val html = """
            <form id=f1><fieldset id=s1><fieldset id=s2><input required></fieldset>
              <fieldset id=s3></fieldset></fieldset></form>
            <form id=f2></form><fieldset id=s4><input form=f2 required></fieldset>
            <form id=f3><fieldset id=s5><input type=url value=x><fieldset id=s6><input></fieldset></fieldset></form>
            <form id=f4><fieldset id=s7><input pattern=x value=x>
              <fieldset id=s8><input required></fieldset></fieldset></form>
            <form id=f5><fieldset id=s9><input required disabled><input type=hidden required></fieldset></form>
        """
        assertEquals("f1 s1 s2 f2 s4 f4 s7 s8", idsIn(html) { validity(it) == false })
        assertEquals("s3 s6 f5 s9", idsIn(html) { validity(it) == true })
    }

    @Test
    fun headingLevels() {
        val document = parse("""
            <h1 id=a></h1><section headingoffset=2><h1 id=b></h1><h3 id=c headingoffset=1></h3>
            <div headingoffset=x><h2 id=d></h2></div><h6 id=e headingoffset=99999999999></h6>
            <div headingreset headingoffset=1><h1 id=f></h1></div><h2 id=g headingreset></h2><p id=h></p></section>
        """)
        val state = HtmlState()
        val levels = "abcdefgh".map { state.headingLevel(document.getElementById("$it")!!) }
        assertEquals(listOf(1, 3, 6, 4, 9, 2, 2, null), levels)
    }

    @Test
    fun directionality() {
        val html = """
            <p id=a dir=RTL><b id=b></b><b id=c dir=x></b><input type=tel id=d><input id=e><bdi id=f></bdi>
              <bdi id=g>123 א</bdi></p>
            <p id=h dir=auto>1 <b dir=ltr>a</b><script>a</script><bdi>a</bdi><i dir=x>ب</i>a</p>
            <p id=i dir=auto>1 a א</p><p id=j dir=auto>&#x10800;</p><p id=k dir=auto>&#x1F600;&#x1E900;</p>
            <div dir=rtl><p id=l dir=auto>1</p><p id=m dir></p><svg id=n dir=ltr></svg></div>
            <input id=o dir=auto value="1 א"><input id=p dir=auto type=checkbox value=א>
            <textarea id=q dir=auto>א</textarea><input id=r dir=auto type=number value=א>
            <div id=s dir=auto><textarea>א</textarea></div>
        """
        assertEquals("a b c e g h j k m n o q", idsIn(html) { !isLeftToRight(it) })
    }

    @Test
    fun templateContentsDoNotInheritDirectionOrLanguage() {
        val document = parse("<div dir=rtl lang=en><template id=t><p id=a></p></template></div>")
        val template = assertNotNull(document.getElementById("t"))
        val paragraph = assertNotNull(template.templateContent?.getElementById("a"))
        assertTrue(HtmlState().isLeftToRight(paragraph))
        assertEquals("", HtmlState().language(paragraph))
    }

    @Test
    fun strongCharacters() {
        assertEquals(true, isFirstStrongLeftToRight("1 a"))
        assertEquals(false, isFirstStrongLeftToRight("\u05D0a"))
        assertEquals(false, isFirstStrongLeftToRight("\u0627"))
        assertNull(isFirstStrongLeftToRight("123 \u20AC!"))
        // Unassigned code points, by the defaults for their blocks
        assertEquals(false, isFirstStrongLeftToRight("\u05FF"))
        assertEquals(true, isFirstStrongLeftToRight("\u0378"))
        assertEquals(true, isFirstStrongLeftToRight(Char(0xD83C).toString()))
        assertEquals(true, isFirstStrongLeftToRight("\uDBFF\uDFFD"))
        assertNull(isFirstStrongLeftToRight("\uDBFF\uDFFF"))
    }

    @Test
    fun languages() {
        val html = """
            <html lang=en><body id=a><p id=b lang="de-AT"><b id=c></b></p><p id=d lang></p><p id=e xml:lang=fr></p>
            <svg id=f lang=it><g id=g xml:lang=pt lang=es></g></svg><math id=h lang=es></math>
            <math id=i xml:lang=fi></math>
        """
        val document = parse(html)
        val state = HtmlState()
        val languages = "abcdefghi".map { state.language(document.getElementById("$it")!!) }
        assertEquals(listOf("en", "de-AT", "de-AT", "", "en", "it", "pt", "en", "fi"), languages)
    }

    @Test
    fun metaElementSetsTheDefaultLanguage() {
        val html = """
            <meta http-equiv=Content-Language content=" de en"><body><p id=a></p><p id=b lang></p>
            <meta http-equiv=content-language content="fr,en"><meta http-equiv=content-language content=" ">
            <meta http-equiv=content-language>
        """
        val document = parse(html)
        assertEquals("de", HtmlState().language(document.getElementById("a")!!))
        assertEquals("", HtmlState().language(document.getElementById("b")!!))
        assertEquals("", HtmlState().language(fragment(html).getElementById("a")!!))
    }

    private fun TreeNode.body(): TreeNode = descendants().first { it.localName == "body" }

    private fun askEverything(root: TreeNode) {
        val state = HtmlState()
        for (node in root.descendants()) {
            if (node.type != NodeType.ELEMENT) continue
            state.isLink(node)
            state.isDefined(node)
            state.isEnabled(node)
            state.isChecked(node)
            state.isUnchecked(node)
            state.isIndeterminate(node)
            state.isDefault(node)
            state.isReadWrite(node)
            state.isPlaceholderShown(node)
            state.isInRange(node)
            state.validity(node)
            state.headingLevel(node)
            state.isLeftToRight(node)
            state.language(node)
        }
    }

    @Test
    fun deepTree() {
        // Parsing block elements this deep is slow, and so is inserting a fieldset far down, so they are at the top
        val attributes = listOf("dir" to "auto", "contenteditable" to "", "lang" to "en", "headingoffset" to "1")
        val controls = "<input type=radio name=x checked><input type=number min=1 required><h1></h1>" +
            "<select><option></select>"
        for (name in listOf("div", "bdi")) {
            val document = parse("")
            var parent = document.body()
            repeat(50_000) { i ->
                val child = TreeNode.createElement(if (i < 2_000) "fieldset" else name)
                attributes.getOrNull(i % 10)?.let { (key, value) -> child.setAttribute(key, value) }
                parent.appendChild(child)
                parent = child
            }
            for (node in parse(controls).body().children.toList()) parent.appendChild(node)
            askEverything(document)
        }
    }

    @Test
    fun deepTreeInheritsFromTheTop() {
        val html = "<!DOCTYPE html><fieldset disabled lang=en dir=rtl contenteditable headingoffset=1>" +
            "<x>".repeat(50_000) + "<h1 id=a><input id=b>"
        val document = HTMLParser().parse(html)
        val heading = assertNotNull(document.getElementById("a"))
        val state = HtmlState()
        assertEquals(2, state.headingLevel(heading))
        assertEquals("en", state.language(heading))
        assertFalse(state.isLeftToRight(heading))
        assertTrue(state.isReadWrite(heading))
        assertTrue(state.isDisabled(assertNotNull(document.getElementById("b"))))
    }

    @Test
    fun wideTree() {
        val siblings = "<input type=radio name=x checked required><input type=radio name=x checked form=f>" +
            "<button></button><legend></legend><p></p><bdi></bdi><input type=submit form=f>" +
            "<select required><option></select>"
        askEverything(parse("<form id=f><fieldset dir=auto>${siblings.repeat(7_000)}</fieldset></form>"))
        val options = "<option selected>x<optgroup disabled><option></optgroup>".repeat(25_000)
        askEverything(parse("<select required>$options</select><select multiple required>$options</select>"))
    }
}
