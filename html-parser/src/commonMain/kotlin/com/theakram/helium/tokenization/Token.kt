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

package com.theakram.helium.tokenization

private const val KNOWN_NAMES_SIZE = 128
private const val MAX_KNOWN_NAME_LENGTH = 32
private const val MAX_SPARE_ATTRIBUTES = 16
private const val MAX_SPARE_LENGTH = 1024

// Comparing a few names with each other is cheaper than hashing them
private const val MAX_ATTRIBUTES_TO_COMPARE = 8

internal sealed interface Token {

    data class DocType(
        val name: String?,
        val publicId: String?,
        val systemId: String?,
        val forceQuirks: Boolean
    ) : Token

    data class StartTag(
        val name: String,
        val selfClosing: Boolean = false,
        val attributes: Map<String, String> = emptyMap()
    ) : Token

    /**
     * An end tag token. Like a start tag token it has a self-closing flag and attributes, which the tokenizer
     * reports as parse errors and tree construction ignores.
     */
    data class EndTag(
        val name: String,
        val selfClosing: Boolean = false,
        val attributes: Map<String, String> = emptyMap()
    ) : Token

    data class Comment(val data: String) : Token

    data class ProcessingInstruction(val target: String, val data: String) : Token

    /** A character token, holding one code point. */
    data class Character(val codePoint: Int) : Token

    data object EOF : Token
}

/**
 * Builder for DocType tokens. Accumulates state during tokenization.
 */
internal class DocTypeBuilder {
    val name = StringBuilder()
    val publicId = StringBuilder()
    val systemId = StringBuilder()
    var forceQuirks: Boolean = false
    var publicIdSet: Boolean = false
    var systemIdSet: Boolean = false

    fun build(): Token.DocType = Token.DocType(
        name = if (name.isEmpty()) null else name.toString(),
        publicId = if (publicIdSet) publicId.toString() else null,
        systemId = if (systemIdSet) systemId.toString() else null,
        forceQuirks = forceQuirks
    )

    fun reset() {
        name.clear()
        publicId.clear()
        systemId.clear()
        forceQuirks = false
        publicIdSet = false
        systemIdSet = false
    }
}

/**
 * The current tag token, a start or an end tag, as the tokenizer builds it.
 *
 * Spec: https://html.spec.whatwg.org/multipage/parsing.html#tokenization
 */
internal class TagTokenBuilder {
    private class AttributeBuilder {
        val name = StringBuilder()
        val value = StringBuilder()

        /** [name] as a string, set when the tokenizer leaves the attribute name state, after which it doesn't change. */
        var completeName = ""
    }

    var isStartTag: Boolean = true
        private set
    val name = StringBuilder()
    var selfClosing: Boolean = false
    private val attributes = mutableListOf<AttributeBuilder>()

    // The names of the attributes, only filled when there are more than MAX_ATTRIBUTES_TO_COMPARE
    private val attributeNames = HashSet<String>()

    // Builders of earlier tags to use again, without long ones, which would keep their memory
    private val spareAttributes = mutableListOf<AttributeBuilder>()

    // Tag and attribute names seen before, by hash, since most pages repeat a few names
    private val knownNames = arrayOfNulls<String>(KNOWN_NAMES_SIZE)

    // The attribute being built, or null until the tag has one. One removed as a duplicate stays here, so the rest of
    // it is consumed and dropped.
    private var attributeBeingBuilt: AttributeBuilder? = null
    private val currentAttribute: AttributeBuilder
        get() = checkNotNull(attributeBeingBuilt) { "The current tag token has no attribute yet" }

    val currentAttributeName: StringBuilder get() = currentAttribute.name
    val currentAttributeValue: StringBuilder get() = currentAttribute.value
    val hasAttributes: Boolean get() = attributes.isNotEmpty()

    /** Starts a new start or end tag token, with an empty name, the self-closing flag unset and no attributes. */
    fun create(isStartTag: Boolean) {
        this.isStartTag = isStartTag
        name.clear()
        selfClosing = false
        for (attribute in attributes) {
            if (spareAttributes.size == MAX_SPARE_ATTRIBUTES) break
            if (attribute.name.length <= MAX_SPARE_LENGTH && attribute.value.length <= MAX_SPARE_LENGTH) {
                attribute.name.clear()
                attribute.value.clear()
                spareAttributes += attribute
            }
        }
        attributes.clear()
        attributeNames.clear()
        attributeBeingBuilt = null
    }

    /** "Start a new attribute in the current tag token": its name and value are the empty string. */
    fun startNewAttribute() {
        val attribute = spareAttributes.removeLastOrNull() ?: AttributeBuilder()
        attributeBeingBuilt = attribute
        attributes += attribute
    }

    /**
     * Run when leaving the attribute name state: "if there is already an attribute on the token with the exact same
     * name, then this is a duplicate-attribute parse error and the new attribute must be removed from the token."
     *
     * @return whether the attribute was a duplicate
     */
    fun removeCurrentAttributeIfDuplicate(): Boolean {
        val attribute = currentAttribute
        attribute.completeName = nameOf(attribute.name)
        if (isNewName(attribute.completeName)) return false
        // The current attribute is always the one added last
        attributes.removeAt(attributes.lastIndex)
        return true
    }

    private fun isNewName(name: String): Boolean {
        val others = attributes.lastIndex
        if (others <= MAX_ATTRIBUTES_TO_COMPARE) {
            for (index in 0 until others) {
                if (attributes[index].completeName == name) return false
            }
            return true
        }
        if (attributeNames.isEmpty()) {
            for (index in 0 until others) attributeNames += attributes[index].completeName
        }
        return attributeNames.add(name)
    }

    private fun nameOf(builder: StringBuilder): String {
        if (builder.length > MAX_KNOWN_NAME_LENGTH) return builder.toString()
        var hash = 0
        for (index in builder.indices) hash = hash * 31 + builder[index].code
        val slot = (hash xor (hash ushr 7)) and (KNOWN_NAMES_SIZE - 1)
        val known = knownNames[slot]
        if (known != null && known.length == builder.length) {
            var index = 0
            while (index < known.length && known[index] == builder[index]) index++
            if (index == known.length) return known
        }
        return builder.toString().also { knownNames[slot] = it }
    }

    fun build(): Token {
        // associate would allocate a map for a tag without attributes too, such as nearly every end tag
        val attributes = if (attributes.isEmpty()) emptyMap() else {
            attributes.associate { it.completeName to it.value.toString() }
        }
        return if (isStartTag) {
            Token.StartTag(name = nameOf(name), selfClosing = selfClosing, attributes = attributes)
        } else {
            Token.EndTag(name = nameOf(name), selfClosing = selfClosing, attributes = attributes)
        }
    }
}
