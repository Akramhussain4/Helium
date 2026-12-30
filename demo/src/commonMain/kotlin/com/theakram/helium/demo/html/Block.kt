package com.theakram.helium.demo.html

import com.theakram.helium.tree.TreeNode

sealed interface Block {
    val node: TreeNode
}

class Heading(override val node: TreeNode, val level: Int, val text: List<Span>) : Block

class Paragraph(override val node: TreeNode, val text: List<Span>) : Block

class ListBlock(
    override val node: TreeNode,
    val ordered: Boolean,
    val start: Int,
    val items: List<List<Block>>,
) : Block

class Quote(override val node: TreeNode, val blocks: List<Block>) : Block

class Code(override val node: TreeNode, val text: List<Span>) : Block

class Rule(override val node: TreeNode) : Block

// width and height are 0 when not specified
class Picture(
    override val node: TreeNode,
    val url: String,
    val alt: String,
    val width: Int,
    val height: Int,
    val caption: List<Block>,
) : Block

class Table(override val node: TreeNode, val rows: List<List<Cell>>, val columns: Int) : Block

class Cell(val blocks: List<Block>, val columns: Int, val isHeader: Boolean)

class Span(val text: String, val style: Style, val node: TreeNode)

data class Style(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val strikethrough: Boolean = false,
    val code: Boolean = false,
    val shift: Int = 0, // 1 = superscript, -1 = subscript
    val link: String? = null,
)
