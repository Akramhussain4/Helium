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

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

private val PATTERN_TYPES = setOf("text", "search", "tel", "url", "email", "password")
private val PLACEHOLDER_TYPES = PATTERN_TYPES + "number"
private val READONLY_TYPES = PLACEHOLDER_TYPES + setOf("date", "month", "week", "time", "datetime-local")
private val REQUIRED_TYPES = READONLY_TYPES + setOf("checkbox", "radio", "file")

// Names with a hyphen that SVG and MathML already use
private val RESERVED_NAMES = setOf(
    "annotation-xml", "color-profile", "font-face", "font-face-src", "font-face-uri", "font-face-format",
    "font-face-name", "missing-glyph"
)

private const val MAX_HEADING_LEVEL = 9

/**
 * Answers the pseudo-classes that depend on what HTML says about an element, from the tree as it is now and not from
 * how it was built or changed. No scripts ran and no user did anything.
 *
 * It remembers what it worked out, so use one for a single query, on elements of one tree that doesn't change
 * meanwhile.
 *
 * Spec: https://html.spec.whatwg.org/multipage/semantics-other.html#pseudo-classes
 */
internal class HtmlState {
    private val inDisabledFieldset = Inherited({ false }) { element, outer -> outer || isDisabledByParent(element) }
    private val inDisabledOptgroup = Inherited({ false }) { element, outer ->
        when (element.htmlName) {
            "select", "hr", "datalist", "option" -> false
            "optgroup" -> element.has("disabled")
            else -> outer
        }
    }

    // https://html.spec.whatwg.org/multipage/form-elements.html#option-element-nearest-ancestor-select
    private val selects = Inherited({ NO_SELECT }) { element, outer ->
        when (element.htmlName) {
            "select" -> SelectScope(element, inOptgroup = false)
            "optgroup" -> if (outer.inOptgroup) NO_SELECT else SelectScope(outer.select, inOptgroup = true)
            "datalist", "hr", "option", "selectedcontent" -> NO_SELECT
            else -> outer
        }
    }
    private val fieldsets = Inherited<TreeNode?>({ null }) { element, outer ->
        if (element.htmlName == "fieldset") element else outer
    }
    private val inDatalist = Inherited({ false }) { element, outer -> outer || element.htmlName == "datalist" }
    private val editable = Inherited({ false }, ::isEditable)
    private val headingOffsets = Inherited({ 0 }, ::headingOffset)
    private val directions = Inherited({ true }, ::isLeftToRight)
    private val languages = Inherited({ Language(defaultLanguage(it)) }) { element, outer ->
        element.ownLanguage()?.let(::Language) ?: outer
    }

    private val firstLegends = HashMap<TreeNode, TreeNode>()
    private val selectedOptions = HashMap<TreeNode, TreeNode?>()
    private var isInDocument: Boolean? = null
    private var radioGroups: Map<RadioGroup, RadioGroupState>? = null
    private var defaultButtons: Map<TreeNode, TreeNode>? = null
    private var notValid: Map<TreeNode, Boolean?>? = null

    /** An `a` element in SVG is a link too: https://www.w3.org/TR/SVG2/linking.html#Links */
    fun isLink(element: TreeNode): Boolean = when (element.namespace) {
        Namespaces.HTML -> (element.localName == "a" || element.localName == "area") && element.has("href")
        Namespaces.SVG -> element.localName == "a" &&
            (element.has("href") || element.hasAttributeNS(Namespaces.XLINK, "href"))
        else -> false
    }

    /** Without scripts nothing defines custom elements, so every element that could be one is undefined. */
    fun isDefined(element: TreeNode): Boolean {
        val name = element.htmlName ?: return true
        val isCustomName = name.first() in 'a'..'z' && '-' in name && name.none { it in 'A'..'Z' } &&
            name !in RESERVED_NAMES
        return !isCustomName && !element.has("is")
    }

    fun isOpen(element: TreeNode): Boolean =
        (element.htmlName == "details" || element.htmlName == "dialog") && element.has("open")

    fun isPaused(element: TreeNode): Boolean = element.htmlName == "audio" || element.htmlName == "video"

    fun isMuted(element: TreeNode): Boolean = isPaused(element) && element.has("muted")

    fun isEnabled(element: TreeNode): Boolean = when (element.htmlName) {
        "button", "input", "select", "textarea", "optgroup", "option", "fieldset" -> !isDisabled(element)
        else -> false
    }

    /** Spec: https://html.spec.whatwg.org/multipage/semantics-other.html#concept-element-disabled */
    fun isDisabled(element: TreeNode): Boolean = when (element.htmlName) {
        "button", "input", "select", "textarea", "fieldset" -> element.has("disabled") || inDisabledFieldset[element]
        "optgroup" -> element.has("disabled") || isInDisabledSelect(element)
        "option" -> isDisabledOption(element) || isInDisabledSelect(element)
        else -> false
    }

    private fun isDisabledByParent(element: TreeNode): Boolean {
        val fieldset = element.parent
        if (fieldset?.htmlName != "fieldset" || !fieldset.has("disabled")) return false
        if (element.htmlName != "legend") return true
        return element !== firstLegends.getOrPut(fieldset) { fieldset.children.first { it.htmlName == "legend" } }
    }

    private fun isDisabledOption(option: TreeNode): Boolean =
        option.has("disabled") || inDisabledOptgroup[option.parent]

    private fun isInDisabledSelect(element: TreeNode): Boolean =
        selects[element.parent].select?.let(::isDisabled) == true

    fun isChecked(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> when (element.inputType()) {
            "checkbox" -> element.has("checked")
            "radio" -> isCheckedRadio(element)
            else -> false
        }
        "option" -> isSelected(element)
        else -> false
    }

    /** Spec: https://drafts.csswg.org/selectors-4/#checked */
    fun isUnchecked(element: TreeNode): Boolean {
        val canBeChecked = when (element.htmlName) {
            "input" -> element.inputType() == "checkbox" || element.inputType() == "radio"
            "option" -> true
            else -> false
        }
        return canBeChecked && !isChecked(element) && !isIndeterminate(element)
    }

    fun isIndeterminate(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> element.inputType() == "radio" && !hasCheckedRadioInGroup(element)
        "progress" -> !element.has("value")
        else -> false
    }

    /** Checking a radio button unchecks the others in its group. The last one in tree order counts as checked last. */
    private fun isCheckedRadio(radio: TreeNode): Boolean {
        if (!radio.has("checked")) return false
        val group = radioGroup(radio) ?: return true
        if (groupStates(radio)[group]?.lastChecked === radio) return true
        // Outside a document a radio button never becomes connected. Only getting a form owner unchecks the others.
        val inDocument = isInDocument ?: (radio.root().type == NodeType.DOCUMENT).also { isInDocument = it }
        return group.formOwner == null && !inDocument
    }

    private fun hasCheckedRadioInGroup(radio: TreeNode): Boolean {
        val group = radioGroup(radio) ?: return radio.has("checked")
        return groupStates(radio)[group]?.lastChecked != null
    }

    private fun hasRequiredRadioInGroup(radio: TreeNode): Boolean {
        val group = radioGroup(radio) ?: return radio.has("required")
        return groupStates(radio)[group]?.isRequired == true
    }

    private fun groupStates(element: TreeNode): Map<RadioGroup, RadioGroupState> {
        radioGroups?.let { return it }
        val result = HashMap<RadioGroup, RadioGroupState>()
        for (node in element.nodesInTree()) {
            if (node.htmlName != "input" || node.inputType() != "radio") continue
            val state = result.getOrPut(radioGroup(node) ?: continue) { RadioGroupState() }
            if (node.has("checked")) state.lastChecked = node
            if (node.has("required")) state.isRequired = true
        }
        radioGroups = result
        return result
    }

    /** Null for a radio button without a name, which is alone in its group. */
    private fun radioGroup(radio: TreeNode): RadioGroup? {
        val name = radio.attribute("name")
        return if (name.isNullOrEmpty()) null else RadioGroup(radio.formOwner, name)
    }

    private fun isSelected(option: TreeNode): Boolean {
        val select = selects[option.parent].select
        if (select == null || select.has("multiple")) return option.has("selected")
        if (select !in selectedOptions) selectedOptions[select] = findSelectedOption(select)
        return selectedOptions[select] === option
    }

    /** Spec: https://html.spec.whatwg.org/multipage/form-elements.html#selectedness-setting-algorithm */
    private fun findSelectedOption(select: TreeNode): TreeNode? {
        val options = listOfOptions(select)
        options.lastOrNull { it.has("selected") }?.let { return it }
        return if (displaySize(select) == 1) options.firstOrNull { !isDisabledOption(it) } else null
    }

    /** Spec: https://html.spec.whatwg.org/multipage/form-elements.html#concept-select-option-list */
    private fun listOfOptions(select: TreeNode): List<TreeNode> {
        val options = ArrayList<TreeNode>()
        var node = select.firstChild
        while (node != null) {
            if (node.htmlName == "option") options.add(node)
            val skipsDescendants = when (node.htmlName) {
                "select", "hr", "option", "datalist", "selectedcontent" -> true
                "optgroup" -> selects[node.parent].inOptgroup
                else -> false
            }
            node = node.nextIn(select, skipsDescendants)
        }
        return options
    }

    private fun displaySize(select: TreeNode): Int =
        select.attribute("size")?.let(::parseNonNegativeInteger) ?: if (select.has("multiple")) 4 else 1

    fun isDefault(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> when (element.inputType()) {
            "checkbox", "radio" -> element.has("checked")
            else -> isDefaultButton(element)
        }
        "button" -> isDefaultButton(element)
        "option" -> element.has("selected")
        else -> false
    }

    private fun isDefaultButton(element: TreeNode): Boolean {
        val form = element.formOwner ?: return false
        if (!isSubmitButton(element)) return false
        val buttons = defaultButtons ?: findDefaultButtons(element).also { defaultButtons = it }
        return buttons[form] === element
    }

    /** The first submit button of each form. */
    private fun findDefaultButtons(element: TreeNode): Map<TreeNode, TreeNode> {
        val result = HashMap<TreeNode, TreeNode>()
        for (node in element.nodesInTree()) {
            val form = node.formOwner ?: continue
            if (form !in result && isSubmitButton(node)) result[form] = node
        }
        return result
    }

    private fun isSubmitButton(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> element.inputType() == "submit" || element.inputType() == "image"
        // https://html.spec.whatwg.org/multipage/form-elements.html#concept-submit-button
        "button" -> when (element.attribute("type")?.asciiLowercase()) {
            "submit" -> true
            "reset", "button" -> false
            else -> !element.has("command") && !element.has("commandfor") && element.parent?.htmlName != "select"
        }
        else -> false
    }

    fun isRequired(element: TreeNode): Boolean = canBeRequired(element) && element.has("required")

    fun isOptional(element: TreeNode): Boolean = canBeRequired(element) && !element.has("required")

    private fun canBeRequired(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> element.inputType() in REQUIRED_TYPES
        "select", "textarea" -> true
        else -> false
    }

    fun isReadWrite(element: TreeNode): Boolean = when (element.htmlName) {
        "input" -> element.inputType() in READONLY_TYPES && !element.has("readonly") && !isDisabled(element)
        "textarea" -> !element.has("readonly") && !isDisabled(element)
        else -> editable[element]
    }

    /** Only HTML elements are read-only. */
    fun isReadOnly(element: TreeNode): Boolean = element.htmlName != null && !isReadWrite(element)

    fun isPlaceholderShown(element: TreeNode): Boolean {
        if (!element.has("placeholder")) return false
        return when (element.htmlName) {
            "input" -> element.inputType() in PLACEHOLDER_TYPES && element.inputValue().isEmpty()
            "textarea" -> element.textareaValue().isEmpty()
            else -> false
        }
    }

    fun isInRange(element: TreeNode): Boolean = element.isWithinLimits() == true && isValidationCandidate(element)

    fun isOutOfRange(element: TreeNode): Boolean = element.isWithinLimits() == false && isValidationCandidate(element)

    /**
     * True if the element is :valid, false if it is :invalid, and null if it is neither. It is also null if that
     * depends on a url value, a pattern or a step of more than 17 digits (a few less for dates and weeks), which can't be
     * checked here.
     */
    fun validity(element: TreeNode): Boolean? = when (element.htmlName) {
        "form", "fieldset" -> {
            val found = notValid ?: findNotValid(element).also { notValid = it }
            if (element in found) found[element] else true
        }
        else -> if (isValidationCandidate(element)) checkConstraints(element) else null
    }

    /** The forms and fieldsets with a control that is invalid (false) or can't be checked (null). */
    private fun findNotValid(element: TreeNode): Map<TreeNode, Boolean?> {
        val result = HashMap<TreeNode, Boolean?>()
        // Returns whether that changed anything
        fun add(container: TreeNode, validity: Boolean?): Boolean {
            if (container in result && (validity == null || result[container] == false)) return false
            result[container] = validity
            return true
        }
        for (node in element.nodesInTree()) {
            if (!isValidationCandidate(node)) continue
            val validity = checkConstraints(node)
            if (validity == true) continue
            node.formOwner?.let { add(it, validity) }
            var fieldset = fieldsets[node.parent]
            while (fieldset != null && add(fieldset, validity)) fieldset = fieldsets[fieldset.parent]
        }
        return result
    }

    /** Spec: https://html.spec.whatwg.org/multipage/form-control-infrastructure.html#constraint-validation */
    private fun isValidationCandidate(element: TreeNode): Boolean {
        val isCandidate = when (element.htmlName) {
            "input" -> when (element.inputType()) {
                "hidden", "reset", "button" -> false
                else -> !element.has("readonly")
            }
            "textarea" -> !element.has("readonly")
            "button" -> isSubmitButton(element)
            "select" -> true
            else -> false
        }
        return isCandidate && !isDisabled(element) && !inDatalist[element.parent]
    }

    /**
     * Whether a candidate satisfies its constraints, or null if that can't be told. Only users and scripts can make a
     * value too long or too short, or cause bad input and custom errors.
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-control-infrastructure.html#the-constraint-validation-api
     */
    private fun checkConstraints(element: TreeNode): Boolean? {
        if (isMissingValue(element)) return false
        if (element.htmlName != "input") return true
        val type = element.inputType()
        if (type == "email" && !element.hasValidEmail()) return false
        if (element.isWithinLimits() == false) return false
        val stepMismatch = element.hasStepMismatch()
        if (stepMismatch == true) return false
        val needsOtherChecks = type == "url" || (type in PATTERN_TYPES && element.has("pattern"))
        return if (stepMismatch == null || (needsOtherChecks && element.inputValue().isNotEmpty())) null else true
    }

    private fun isMissingValue(element: TreeNode): Boolean {
        // One required radio button makes its whole group required
        if (element.htmlName == "input" && element.inputType() == "radio") {
            return hasRequiredRadioInGroup(element) && !hasCheckedRadioInGroup(element)
        }
        if (!isRequired(element)) return false
        return when (element.htmlName) {
            "input" -> when (element.inputType()) {
                "checkbox" -> !element.has("checked")
                "file" -> true
                else -> element.inputValue().isEmpty()
            }
            "select" -> {
                val options = listOfOptions(element)
                val selected = options.filter(::isSelected)
                selected.isEmpty() ||
                    (selected.size == 1 && selected[0] === options[0] && isPlaceholderLabel(element, options[0]))
            }
            else -> element.textareaValue().isEmpty()
        }
    }

    /**
     * Whether the [first] option of a required select is its placeholder label option.
     *
     * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#placeholder-label-option
     */
    private fun isPlaceholderLabel(select: TreeNode, first: TreeNode): Boolean =
        displaySize(select) == 1 && !selects[first.parent].inOptgroup &&
            (first.attribute("value")?.isEmpty() ?: !hasTextForValue(first))

    /**
     * The level of an h1 to h6 element, or null for other elements.
     *
     * Spec: https://html.spec.whatwg.org/multipage/sections.html#get-an-element's-computed-heading-level
     */
    fun headingLevel(element: TreeNode): Int? {
        val level = when (element.htmlName) {
            "h1" -> 1
            "h2" -> 2
            "h3" -> 3
            "h4" -> 4
            "h5" -> 5
            "h6" -> 6
            else -> return null
        }
        return minOf(level + headingOffsets[element], MAX_HEADING_LEVEL)
    }

    fun isLeftToRight(element: TreeNode): Boolean = directions[element]

    /**
     * The element's language tag as written, or an empty string if its language is unknown.
     *
     * Spec: https://html.spec.whatwg.org/multipage/dom.html#language
     */
    fun language(element: TreeNode): String = languages[element].tag

    fun matchesLanguage(element: TreeNode, range: String): Boolean = languages[element].matches(range)
}

/** The elements that inherit a language share this, so that its tag is compared with each range once. */
private class Language(val tag: String) {
    private val results = HashMap<String, Boolean>()

    fun matches(range: String): Boolean = results.getOrPut(range) { languageMatches(range, tag) }
}

private val NO_SELECT = SelectScope(null, inOptgroup = false)

/** The nearest ancestor select of an element's children, and whether an optgroup is in between. */
private class SelectScope(val select: TreeNode?, val inOptgroup: Boolean)

private data class RadioGroup(val formOwner: TreeNode?, val name: String)

/** [lastChecked] is the last radio button in the group with a checked attribute. */
private class RadioGroupState(var lastChecked: TreeNode? = null, var isRequired: Boolean = false)

/**
 * A value that each element works out from its parent's. [initial] gives the value above the topmost element, from the
 * document or fragment it is in, if any. Keeping the values makes asking for every element of a deep tree linear.
 */
private class Inherited<T>(private val initial: (TreeNode?) -> T, private val compute: (TreeNode, T) -> T) {
    private val values = HashMap<TreeNode, T>()

    operator fun get(node: TreeNode?): T {
        val missing = ArrayList<TreeNode>()
        var current = node
        while (current != null && current.type == NodeType.ELEMENT && current !in values) {
            missing.add(current)
            current = current.parent
        }
        var value = if (current?.type == NodeType.ELEMENT) values.getValue(current) else initial(current)
        for (i in missing.indices.reversed()) {
            value = compute(missing[i], value)
            values[missing[i]] = value
        }
        return value
    }
}

/**
 * Whether the element is an editing host or editable.
 *
 * Spec: https://html.spec.whatwg.org/multipage/interaction.html#editing-host and
 * https://w3c.github.io/editing/docs/execCommand/#editable
 */
private fun isEditable(element: TreeNode, parentIsEditable: Boolean): Boolean = when (element.namespace) {
    Namespaces.HTML -> when (element.attribute("contenteditable")?.asciiLowercase()) {
        "", "true", "plaintext-only" -> true
        "false" -> false
        else -> parentIsEditable
    }
    // The elements inside an svg or math element aren't editable, only the element itself
    Namespaces.SVG -> parentIsEditable && element.localName == "svg"
    Namespaces.MATHML -> parentIsEditable && element.localName == "math"
    else -> false
}

private fun headingOffset(element: TreeNode, outer: Int): Int {
    if (element.htmlName == null) return outer
    val offset = element.attribute("headingoffset")?.let(::parseNonNegativeInteger) ?: 0
    val inherited = if (element.has("headingreset")) 0 else outer
    return inherited + minOf(offset, MAX_HEADING_LEVEL - inherited)
}

private fun TreeNode.ownLanguage(): String? {
    getAttributeNS(Namespaces.XML, "lang")?.let { return it }
    return if (namespace == Namespaces.HTML || namespace == Namespaces.SVG) attribute("lang") else null
}

/**
 * The language that the last valid `<meta http-equiv="content-language">` sets, which counts only in a document.
 *
 * Spec: https://html.spec.whatwg.org/multipage/semantics.html#attr-meta-http-equiv-content-language
 */
private fun defaultLanguage(root: TreeNode?): String {
    if (root?.type != NodeType.DOCUMENT) return ""
    var language = ""
    for (node in root.descendants()) {
        if (node.htmlName != "meta" || node.attribute("http-equiv")?.asciiLowercase() != "content-language") continue
        val content = node.attribute("content") ?: continue
        if (',' in content) continue
        val tag = content.dropWhile(::isAsciiWhitespace).takeWhile { !isAsciiWhitespace(it) }
        if (tag.isNotEmpty()) language = tag
    }
    return language
}

/**
 * Whether the text that an option without a value attribute has as its value isn't empty.
 *
 * Spec: https://html.spec.whatwg.org/multipage/form-elements.html#get-html-aware-text-content
 */
private fun hasTextForValue(option: TreeNode): Boolean {
    var node = option.firstChild
    while (node != null) {
        if (node.isText && !node.data.orEmpty().all(::isAsciiWhitespace)) return true
        val isScript = node.localName == "script" &&
            (node.namespace == Namespaces.HTML || node.namespace == Namespaces.SVG)
        node = node.nextIn(option, skipsDescendants = isScript || node.htmlName == "img")
    }
    return false
}

/** The local name of an HTML element, and null for anything else. */
internal val TreeNode.htmlName: String?
    get() = if (namespace == Namespaces.HTML) localName else null

/** CDATA sections are text nodes in the DOM. */
internal val TreeNode.isText: Boolean
    get() = type == NodeType.TEXT || type == NodeType.CDATA_SECTION

internal fun TreeNode.attribute(name: String): String? = getAttributeNS(null, name)

internal fun TreeNode.has(name: String): Boolean = hasAttributeNS(null, name)

/** The node after this one in tree order among the descendants of [ancestor]. */
internal fun TreeNode.nextIn(ancestor: TreeNode, skipsDescendants: Boolean): TreeNode? {
    if (!skipsDescendants) firstChild?.let { return it }
    var node = this
    while (node !== ancestor) {
        node.nextSibling?.let { return it }
        node = node.parent ?: return null
    }
    return null
}

private fun TreeNode.root(): TreeNode {
    var root = this
    while (true) root = root.parent ?: return root
}

private fun TreeNode.nodesInTree(): Sequence<TreeNode> {
    val root = root()
    return sequenceOf(root) + root.descendants()
}
