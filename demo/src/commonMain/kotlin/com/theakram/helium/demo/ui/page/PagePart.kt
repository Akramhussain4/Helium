package com.theakram.helium.demo.ui.page

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.Block
import com.theakram.helium.demo.html.ListBlock
import com.theakram.helium.demo.html.Picture
import com.theakram.helium.demo.html.contains
import com.theakram.helium.tree.TreeNode

internal class PagePart(val block: Block, val space: Dp)

// Reference lists can have hundreds of items, too many for one lazy item
internal fun Block.split(): List<PagePart> {
    if (this !is ListBlock || items.size <= ITEMS_PER_PART) return listOf(PagePart(this, BlockSpacing))
    val chunks = items.chunked(ITEMS_PER_PART)
    return chunks.mapIndexed { index, items ->
        val part = ListBlock(node, ordered, start + index * ITEMS_PER_PART, items)
        PagePart(part, if (index == chunks.lastIndex) BlockSpacing else ItemSpacing)
    }
}

internal fun List<PagePart>.indexOfNode(node: TreeNode): Int =
    indexOfFirst { it.block.has(node) }.takeIf { it >= 0 } ?: indexOfFirst { node in it.block.node }

private fun Block.has(target: TreeNode): Boolean {
    if (node in target) return true
    return when (this) {
        is ListBlock -> items.any { item -> item.any { it.has(target) } }
        is Picture -> target in node || caption.any { it.has(target) }
        else -> target in node
    }
}

private const val ITEMS_PER_PART = 10

internal val BlockSpacing = 12.dp
internal val ItemSpacing = 5.dp
