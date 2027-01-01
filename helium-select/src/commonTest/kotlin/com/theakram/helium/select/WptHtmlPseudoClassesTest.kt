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

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The tests of web-platform-tests at dba3b9d1682d330b2843515602966e70614b38ef in
 * html/semantics/selectors/pseudo-classes/.
 *
 * Form control values and states that their scripts set are set with the attributes here. Left out are the ones about
 * focus, clicks, autofill, cloned controls and states that no attribute sets, and a manual one.
 */
class WptHtmlPseudoClassesTest {

    private lateinit var page: TreeNode

    private fun open(name: String) {
        page = wptPage("html/semantics/selectors/pseudo-classes/$name.html")
    }

    private fun WptCases.selects(selector: String, ids: String) =
        case("$selector is $ids") { page.assertSelects(selector, ids) }

    @Test
    fun checked() = runCases(3) {
        open("checked")
        selects(":checked", "option1 checkbox1 radio1")
        page.byId("checkbox1").removeAttribute("type")
        page.byId("radio1").removeAttribute("type")
        selects(":checked", "option1")
        page.byId("option1").removeAttribute("selected")
        page.byId("option2").setAttribute("selected", "selected")
        page.byId("checkbox2").setAttribute("checked", "")
        page.byId("radio2").setAttribute("checked", "")
        selects(":checked", "option2 checkbox2 radio2")
    }

    @Test
    fun `checked after changes`() = runCases(2) {
        case("checked-002") {
            open("checked-002")
            val select = page.byId("select")
            select.assertSelects(":checked", "option")
            page.byId("option").removeAttribute("selected")
            select.assertSelects(":checked", "")
        }
        case("checked-type-change") {
            open("checked-type-change")
            page.assertNotMatches(":checked + span", "sibling")
            page.byId("checked").setAttribute("type", "radio")
            page.assertMatches(":checked + span", "sibling")
        }
    }

    @Test
    fun default() = runCases(2) {
        open("default")
        selects(":default", "button2 button4 input3 input5 input7 checkbox1 radio1 option2 button6 button8")
        page.byId("button1").setAttribute("type", "submit")
        selects(":default", "button1 button4 input3 input5 input7 checkbox1 radio1 option2 button6 button8")
    }

    @Test
    fun `dir changed on an ancestor of bdi`() = runCases(4) {
        fun ancestor(dir: String?, change: (TreeNode) -> Unit) = case("ancestor with $dir") {
            open("dir-bdi-dynamic-ancestor")
            page.byId("container").setInnerHtml(
                "<div id=\"ancestor\"><p><bdi id=\"bdi\">abc<span id=\"inner\">def</span></bdi></p></div>"
            )
            val ancestor = page.byId("ancestor")
            if (dir != null) ancestor.setAttribute("dir", dir)
            change(ancestor)
            ancestor.setAttribute("dir", "rtl")
            page.assertMatches(":dir(ltr)", "bdi inner")
            page.assertNotMatches(":dir(rtl)", "bdi inner")
        }

        ancestor(null) {
            page.assertMatches(":dir(ltr)", "bdi inner")
            page.assertNotMatches(":dir(rtl)", "bdi inner")
        }
        ancestor("ltr") {}
        ancestor("rtl") { it.removeAttribute("dir") }
        ancestor("auto") {}
    }

    @Test
    fun `dir and text changes`() = runCases(5) {
        for (id in listOf("inp", "ta", "div", "pre")) case("dir-dynamic $id") {
            open("dir-dynamic")
            val element = page.byId(id)
            element.setAttribute("dir", "ltr")
            page.assertMatches(":dir(ltr)", id)
            element.setAttribute("dir", "rtl")
            page.assertMatches(":dir(rtl)", id)
            element.setAttribute("dir", "auto")
            page.assertMatches(":dir(ltr)", id)
            element.setAttribute("value", "\u05D0;")
            element.appendChild(TreeNode.createText("\u05D0;"))
            page.assertMatches(":dir(rtl)", id)
            element.setAttribute("dir", "ltr")
            page.assertMatches(":dir(ltr)", id)
            element.setAttribute("dir", "auto")
            page.assertMatches(":dir(rtl)", id)
            element.removeAttribute("dir")
            page.assertMatches(":dir(ltr)", id)
        }
        case("dir-html-input-dynamic-text") {
            open("dir-html-input-dynamic-text")
            val input = page.elementsNamed("input").single()
            assertTrue(input.matches(":dir(ltr)"))
            val text = TreeNode.createText("\uFDFA")
            input.appendChild(text)
            assertTrue(input.matches(":dir(ltr)"))
            input.setAttribute("value", "ltr2")
            assertTrue(input.matches(":dir(ltr)"))
            input.setAttribute("value", "\uFDFA")
            assertTrue(input.matches(":dir(rtl)"))
            text.data = "ltr"
            assertTrue(input.matches(":dir(rtl)"))
        }
    }

    @Test
    fun dir() = runCases(4) {
        open("dir")
        page.byId("ta3").setInnerHtml("HEBREW")
        selects(":dir(rtl)", "bdo1 bdi2 bdi4 span2 span5 span7 input-tel3 bdo4 ta1 pre1")
        val ltr = "html head meta title link1 link2 script1 script2 script3 style body log " +
            "bdo2 bdi1 bdi3 span1 span3 span4 span6 input-tel1 input-tel2 bdo3 bdo5 ta2 ta3 pre2 script4"
        selects(":dir(ltr)", ltr)
        TreeNode.createElement("bdo").setAttribute("dir", "ltr")
        selects(":dir(ltr)", ltr)
        case("direction doesn't affect :dir()") {
            open("dir01")
            assertEquals(
                page.descendants().filter { it.type == NodeType.ELEMENT }.toList(),
                page.querySelectorAll(":dir(ltr)")
            )
        }
    }

    @Test
    fun disabled() = runCases(7) {
        open("disabled")
        selects(":disabled", "button2 input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        page.byId("button2").removeAttribute("disabled")
        selects(":disabled", "input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        page.byId("button1").setAttribute("disabled", "disabled")
        selects(":disabled", "button1 input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        page.byId("button1").setAttribute("disabled", "disabled")
        selects(":disabled", "button1 input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        page.byId("input2").setAttribute("type", "submit")
        selects(":disabled", "button1 input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        selects(":disabled", "button1 input2 select2 optgroup2 option2 textarea2 fieldset2 clubname clubnum")
        val fieldset = TreeNode.createElement("fieldset")
        fieldset.setAttribute("id", "fieldset_nested")
        fieldset.setInnerHtml(
            """
            <input id=input_nested>
            <button id=button_nested>button nested</button>
            <select id=select_nested>
              <optgroup label="options" id=optgroup_nested>
                <option value="options" id=option_nested>option nested</option>
              </optgroup>
            </select>
            <textarea id=textarea_nested>textarea nested</textarea>
            <object id=object_nested></object>
            <output id=output_nested></output>
            <fieldset id=fieldset_nested2>
              <input id=input_nested2>
            </fieldset>
            """
        )
        page.byId("fieldset2").appendChild(fieldset)
        selects(
            "#fieldset2 :disabled",
            "clubname clubnum fieldset_nested input_nested button_nested select_nested optgroup_nested " +
                "option_nested textarea_nested fieldset_nested2 input_nested2"
        )
    }

    @Test
    fun enabled() = runCases(1) {
        open("enabled")
        selects(":enabled", "button1 input1 select1 optgroup1 option1 textarea1 submitbutton fieldset1")
    }

    @Test
    fun `controls in a changed fieldset`() = runCases(9) {
        fun check(
            name: String,
            controls: List<String>,
            required: Boolean,
            enabled: Pair<Boolean, Boolean>,
            disabled: Pair<Boolean, Boolean>,
            pseudoClasses: Pair<String, String>
        ) {
            fun create(parent: TreeNode) = controls.map { localName ->
                TreeNode.createElement(localName).also {
                    if (required) it.setAttribute("required", "")
                    parent.appendChild(it)
                }
            }

            fun List<TreeNode>.match(expected: Pair<Boolean, Boolean>) = forEach {
                val actual = it.matches(pseudoClasses.first) to it.matches(pseudoClasses.second)
                assertEquals(expected, actual, "$it matches $pseudoClasses")
            }

            case("Toggling the disabled attribute of an ancestor fieldset updates $name") {
                open("disabled-fieldset-dynamic")
                val fieldset = page.byId("fieldset")
                val inFieldset = create(fieldset)
                val inLegend = create(page.byId("legend"))
                inFieldset.match(enabled)
                fieldset.setAttribute("disabled", "")
                inFieldset.match(disabled)
                inLegend.match(enabled)
                fieldset.removeAttribute("disabled")
                inFieldset.match(enabled)
            }
            case("Inserting into and removing from a disabled fieldset updates $name") {
                open("disabled-fieldset-dynamic")
                page.byId("fieldset").setAttribute("disabled", "")
                val inFieldset = create(page.byId("fieldset"))
                inFieldset.match(disabled)
                inFieldset.forEach { page.body.appendChild(it) }
                inFieldset.match(enabled)
            }
            case("Changing the first legend of a disabled fieldset updates $name") {
                open("disabled-fieldset-dynamic")
                val fieldset = page.byId("fieldset")
                fieldset.setAttribute("disabled", "")
                val inLegend = create(page.byId("legend"))
                inLegend.match(enabled)
                val newLegend = TreeNode.createElement("legend")
                fieldset.insertBefore(newLegend, fieldset.firstChild)
                inLegend.match(disabled)
                fieldset.removeChild(newLegend)
                inLegend.match(enabled)
            }
        }

        check(
            ":read-write and :read-only", listOf("input", "textarea"), required = false,
            enabled = true to false, disabled = false to true, ":read-write" to ":read-only"
        )
        check(
            ":valid and :invalid of invalid controls", listOf("input", "textarea", "select"), required = true,
            enabled = false to true, disabled = false to false, ":valid" to ":invalid"
        )
        check(
            ":valid and :invalid of valid controls", listOf("input", "textarea", "select"), required = false,
            enabled = true to false, disabled = false to false, ":valid" to ":invalid"
        )
    }

    // The 6th subtest sets the indeterminate property of a checkbox.
    @Test
    fun indeterminate() = runCases(5) {
        open("indeterminate")
        selects(":indeterminate", "radio2 radio3 radio4 radio5 progress1")
        page.byId("radio2").setAttribute("checked", "checked")
        selects(":indeterminate", "radio4 radio5 progress1")
        page.byId("radio4").setAttribute("checked", "")
        selects(":indeterminate", "progress1")
        page.byId("progress1").setAttribute("value", "20")
        selects(":indeterminate", "")
        page.byId("progress2").removeAttribute("value")
        selects(":indeterminate", "progress2")
    }

    @Test
    fun `indeterminate radio buttons`() = runCases(3) {
        case("indeterminate-radio") {
            open("indeterminate-radio")
            page.assertNotMatches("input:indeterminate + #test", "test")
        }
        case("indeterminate-radio-group") {
            open("indeterminate-radio-group")
            assertEquals(emptyList(), page.querySelectorAll("input:indeterminate + label"))
            page.assertSelects("input:checked", "two")
        }
        case("indeterminate-type-change") {
            open("indeterminate-type-change")
            page.assertNotMatches(":indeterminate + span", "sibling")
            page.byId("indeterminate").setAttribute("type", "radio")
            page.assertMatches(":indeterminate + span", "sibling")
        }
    }

    // The 2 subtests in a shadow tree are left out.
    @Test
    fun `indeterminate and changed radio button groups`() = runCases(10) {
        fun TreeNode.radio(name: String) = querySelector(".$name")!!
        fun assertIndeterminate(expected: Boolean, vararg radios: TreeNode) =
            radios.forEach { assertEquals(expected, it.matches("input:indeterminate"), "$it") }

        case("Removing checked radio button invalidates :indeterminate on group") {
            open("indeterminate-radio-group-invalidation")
            val a = page.byId("test1").radio("a")
            val b = page.byId("test1").radio("b")
            assertIndeterminate(false, a, b)
            a.setAttribute("name", "other1")
            assertIndeterminate(false, a)
            assertIndeterminate(true, b)
        }
        case("Adding checked or unchecked radio button invalidates :indeterminate") {
            val a = page.byId("test2").radio("a")
            val b = page.byId("test2").radio("b")
            val c = page.byId("test2").radio("c")
            assertIndeterminate(false, a)
            assertIndeterminate(true, b, c)
            a.setAttribute("name", "g2")
            assertIndeterminate(false, a, b)
            assertIndeterminate(true, c)
            c.setAttribute("name", "g2")
            assertIndeterminate(false, a, b, c)
        }

        fun withRadios(name: String, html: String, test: (TreeNode) -> Unit) = case(name) {
            val container = TreeNode.createElement("div")
            container.setInnerHtml(html)
            page.body.appendChild(container)
            test(container)
            page.body.removeChild(container)
        }

        val leaveGroup = listOf<Pair<String, (TreeNode) -> Unit>>(
            "Removing the name of" to { a: TreeNode -> a.removeAttribute("name") },
            "Changing the type of" to { a: TreeNode -> a.setAttribute("type", "checkbox") },
            "Removing the type of" to { a: TreeNode -> a.removeAttribute("type") },
            "Changing the form owner of" to { a: TreeNode -> a.setAttribute("form", "form") },
            "Disconnecting" to { a: TreeNode -> a.parent!!.removeChild(a) }
        )
        for ((description, leave) in leaveGroup) {
            withRadios(
                "$description the checked radio button invalidates :indeterminate on old group",
                """
                <form id="form"></form>
                <input type="radio" name="group" class="a" checked>
                <input type="radio" name="group" class="b">
                <input type="radio" name="group" class="c">
                """
            ) { container ->
                val b = container.radio("b")
                val c = container.radio("c")
                assertIndeterminate(false, b, c)
                leave(container.radio("a"))
                assertIndeterminate(true, b, c)
            }
        }
        withRadios(
            "Removing an unchecked radio button from the document updates its own :indeterminate",
            """
            <input type="radio" name="group" class="a" checked>
            <input type="radio" name="group" class="b">
            """
        ) { container ->
            val b = container.radio("b")
            assertIndeterminate(false, b)
            container.removeChild(b)
            assertIndeterminate(true, b)
        }
        withRadios(
            "Removing a whole radio button group from the document does not affect :indeterminate",
            """
            <div>
              <input type="radio" name="group" class="a">
              <input type="radio" name="group" class="b" checked>
            </div>
            """
        ) { container ->
            val a = container.radio("a")
            val b = container.radio("b")
            assertIndeterminate(false, a, b)
            container.removeChild(container.querySelector("div")!!)
            assertIndeterminate(false, a, b)
        }
        withRadios(
            "Checking a radio button preceding the checked one does not make the group :indeterminate",
            """
            <input type="radio" name="group">
            <input type="radio" name="group">
            <input type="radio" name="group" checked>
            """
        ) { container ->
            val radios = container.querySelectorAll("input")
            radios[1].setAttribute("checked", "")
            radios.forEach { assertIndeterminate(false, it) }
        }
    }

    @Test
    fun `in and out of range`() = runCases(6) {
        open("inrange-outofrange")
        selects(":in-range", "number1 datein timein weekin monthin datetimelocalin range0 range1 range2 range3")
        selects(
            ":out-of-range",
            "number3 number4 dateunder dateover timeunder timeover weekunder weekover monthunder monthover " +
                "datetimelocalunder datetimelocalover"
        )
        page.byId("number1").setAttribute("value", "-10")
        selects(":in-range", "datein timein weekin monthin datetimelocalin range0 range1 range2 range3")
        selects(
            ":out-of-range",
            "number1 number3 number4 dateunder dateover timeunder timeover weekunder weekover monthunder " +
                "monthover datetimelocalunder datetimelocalover"
        )
        page.byId("number3").setAttribute("min", "0")
        selects(":in-range", "number3 datein timein weekin monthin datetimelocalin range0 range1 range2 range3")
        selects(
            ":out-of-range",
            "number1 number4 dateunder dateover timeunder timeover weekunder weekover monthunder monthover " +
                "datetimelocalunder datetimelocalover"
        )
    }

    @Test
    fun `in and out of range for times and type changes`() = runCases(6) {
        open("inrange-outofrange-time-reversed")
        selects(":in-range", "time-after-min time-before-max time-at-min time-at-max")
        selects(":out-of-range", "time-in-gap time-past-max time-before-min")
        page.byId("time-after-min").setAttribute("value", "12:00:00")
        page.byId("time-in-gap").setAttribute("value", "23:00:00")
        case("Dynamic update from in-range to out-of-range in a reversed time range") {
            page.assertNotMatches(":in-range", "time-after-min")
            page.assertMatches(":out-of-range", "time-after-min")
        }
        case("Dynamic update from out-of-range to in-range in a reversed time range") {
            page.assertMatches(":in-range", "time-in-gap")
            page.assertNotMatches(":out-of-range", "time-in-gap")
        }
        open("inrange-outofrange-type-change")
        for ((id, sibling, pseudo) in listOf(
            Triple("t1", "sibling1", ":in-range"),
            Triple("t2", "sibling2", ":out-of-range")
        )) {
            case("Evaluation of $pseudo changes for input type change.") {
                page.assertNotMatches("#$id$pseudo + span", sibling)
                page.byId(id).setAttribute("type", "number")
                page.assertMatches("#$id$pseudo + span", sibling)
            }
        }
    }

    @Test
    fun link() = runCases(1) {
        open("link")
        selects(":link", "link7 link8 link10")
    }

    // Left out are the 2 subtests that use designMode.
    @Test
    fun `read write and read only`() = runCases(23) {
        open("readwrite-readonly")
        selects("#set0 :read-write", "")
        selects("#set0 :read-only", "checkbox1 hidden1 range1 color1 radio1 file1 submit1 image1 button1 reset1")
        selects("#set1 :read-write", "input1")
        selects("#set1 :read-only", "input2 input3 input4 input5")
        page.byId("input1").setAttribute("readonly", "readonly")
        selects("#set1 :read-write", "")
        selects("#set1 :read-only", "input1 input2 input3 input4 input5")
        page.byId("input1").removeAttribute("readonly")
        selects("#set1 :read-write", "input1")
        selects("#set1 :read-only", "input2 input3 input4 input5")
        page.byId("input1").setAttribute("disabled", "")
        selects("#set1 :read-write", "")
        selects("#set1 :read-only", "input1 input2 input3 input4 input5")
        page.byId("input1").removeAttribute("disabled")
        selects("#set1 :read-write", "input1")
        selects("#set1 :read-only", "input2 input3 input4 input5")
        selects("#set2 :read-write", "textarea1")
        selects("#set2 :read-only", "textarea2")
        page.byId("textarea1").setAttribute("readonly", "readonly")
        selects("#set2 :read-write", "")
        selects("#set2 :read-only", "textarea1 textarea2")
        selects("#set3 :read-write", "textarea3")
        selects("#set3 :read-only", "textarea4")
        selects("#set4 :read-write", "p2")
        selects("#set4 :read-only", "p1")
        selects("#set5 :read-write", "cd1 p3 ci3 ci4 ct3 ct4")
        selects("#set6 :read-only", "ce1")
        selects("#set6 :read-write", "ce2 ce3 ce4 ce5")
    }

    @Test
    fun `required and optional`() = runCases(6) {
        open("required-optional")
        selects(":required", "text1 text2 select1 textarea1")
        selects(":optional", "text3 select2 textarea2")
        page.byId("text1").removeAttribute("required")
        selects(":required", "text2 select1 textarea1")
        selects(":optional", "text1 text3 select2 textarea2")
        page.byId("select2").setAttribute("required", "required")
        selects(":required", "text2 select1 select2 textarea1")
        selects(":optional", "text1 text3 textarea2")
    }

    @Test
    fun `changed input types`() = runCases(3) {
        fun typeChange(name: String, input: String, vararg selectors: String) = case(name) {
            open(name)
            for (selector in selectors) page.assertNotMatches(selector, "sibling")
            page.byId(input).setAttribute("type", "text")
            for (selector in selectors) page.assertMatches(selector, "sibling")
        }

        typeChange("placeholder-shown-type-change", "input", ":placeholder-shown + span")
        typeChange(
            "readwrite-readonly-type-change", "hiddenInput",
            ":read-write + span", ":not(:read-only) + span"
        )
        typeChange("required-optional-hidden", "hiddenInput", ":required + span", ":not(:optional) + span")
    }

    @Test
    fun `valid and invalid`() = runCases(14) {
        open("valid-invalid")
        selects("#simpleConstraints :valid", "text1")
        selects("#FormSelection :valid", "form1 text3")
        selects("#FieldSetSelection :valid", "fieldset1 text5")
        selects("#patternConstraints :valid", "text8")
        selects("#numberConstraints :valid", "number2")
        selects("#simpleConstraints :invalid", "text2")
        selects("#FormSelection :invalid", "form2 text4")
        selects("#FieldSetSelection :invalid", "fieldset2 text6")
        selects("#patternConstraints :invalid", "text7")
        selects("#numberConstraints :invalid", "number1")
        page.byId("text7").setAttribute("value", "0BBB")
        selects("#patternConstraints :valid", "text7 text8")
        selects("#patternConstraints :invalid", "")
        page.byId("text8").setAttribute("value", "BBB")
        selects("#patternConstraints :valid", "text7")
        selects("#patternConstraints :invalid", "text8")
    }

    @Test
    fun `valid and invalid forms and fieldsets`() = runCases(14) {
        open("valid-invalid")
        for (type in listOf("form", "fieldset")) {
            val (empty, valid, invalid) = page.querySelectorAll("#styleTests $type")
            val validInput = valid.querySelector("input")!!
            val invalidInput = invalid.querySelector("input")!!

            fun assertValid(expected: Boolean, element: TreeNode) {
                assertEquals(expected, element.matches("#styleTests > :valid"))
                assertEquals(!expected, element.matches("#styleTests > :invalid"))
            }

            case("empty $type") { assertValid(true, empty) }
            case("valid $type") { assertValid(true, valid) }
            case("invalid $type") { assertValid(false, invalid) }
            case("programmatically adding valid to empty $type") {
                empty.appendChild(validInput.deepCopy())
                assertValid(true, empty)
            }
            case("programmatically adding invalid to empty $type") {
                empty.appendChild(invalidInput.deepCopy())
                assertValid(false, empty)
            }
            validInput.setAttribute("type", "number")
            invalidInput.setAttribute("type", "text")
            case("programmatically-invalidated $type") { assertValid(false, valid) }
            case("programmatically-validated $type") { assertValid(true, invalid) }
        }
    }

    // The other subtest uses setCustomValidity().
    @Test
    fun `valid fieldset outside of a document`() = runCases(1) {
        case("<select> element becomes valid inside disconnected <fieldset>") {
            open("valid-invalid-fieldset-disconnected")
            val fieldset = page.byId("fieldset2")
            val select = page.byId("select1")
            assertFalse(fieldset.matches(":valid"))
            assertTrue(fieldset.matches(":invalid"))
            fieldset.parent!!.removeChild(fieldset)
            select.removeAttribute("required")
            assertTrue(fieldset.matches(":valid"))
            assertFalse(fieldset.matches(":invalid"))
            select.setAttribute("required", "")
            select.querySelector("option")!!.setAttribute("selected", "")
            assertTrue(fieldset.matches(":valid"))
            assertFalse(fieldset.matches(":invalid"))
        }
    }
}
