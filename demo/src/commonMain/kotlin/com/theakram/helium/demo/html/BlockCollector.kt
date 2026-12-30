package com.theakram.helium.demo.html

import com.theakram.helium.tree.TreeNode

internal class BlockCollector(private var owner: TreeNode) {
    private val blocks = mutableListOf<Block>()
    private val spans = mutableListOf<Span>()

    fun text(text: String, style: Style, node: TreeNode) {
        spans += Span(text.replace(WHITESPACE, " "), style, node)
    }

    fun lineBreak(style: Style, node: TreeNode) {
        spans += Span("\n", style, node)
    }

    inline fun inBlock(node: TreeNode, read: () -> Unit) {
        endParagraph()
        val outer = owner
        owner = node
        read()
        endParagraph()
        owner = outer
    }

    fun add(block: Block) {
        endParagraph()
        blocks += block
    }

    fun finish(): List<Block> {
        endParagraph()
        return blocks
    }

    fun endParagraph() {
        val text = spans.collapseWhitespace()
        spans.clear()
        if (text.isNotEmpty()) blocks += Paragraph(owner, text)
    }
}

private fun List<Span>.collapseWhitespace(): List<Span> {
    var last = '\n'
    val spans = mapNotNull { span ->
        val text = buildString {
            for (char in span.text) {
                if (char == ' ' && (last == ' ' || last == '\n')) continue
                append(char)
                last = char
            }
        }
        if (text.isEmpty()) null else Span(text, span.style, span.node)
    }
    val filled = spans.dropWhile { it.text.isBlank() }.dropLastWhile { it.text.isBlank() }
    return filled.mapIndexed { index, span ->
        var text = span.text
        if (index == 0) text = text.trimStart()
        if (index == filled.lastIndex) text = text.trimEnd()
        Span(text, span.style, span.node)
    }
}

internal val WHITESPACE = Regex("[ \t\n\r\u000C]+")
