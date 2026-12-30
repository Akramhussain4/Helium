package com.theakram.helium.demo.html

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

class TreeRow(val id: Int, val node: TreeNode, val depth: Int, val hasChildren: Boolean)

private val TreeNode.shownChildren: List<TreeNode> get() = templateContent?.children ?: children

private class PendingNode(val node: TreeNode, val depth: Int, val isHidden: Boolean)

fun treeRows(document: TreeNode, collapsed: Set<TreeNode>, showWhitespace: Boolean): List<TreeRow> {
    fun isShown(node: TreeNode) = showWhitespace || node.type != NodeType.TEXT || !node.data.isNullOrBlank()

    val rows = mutableListOf<TreeRow>()
    // Not recursive, deeply nested pages would overflow the stack
    val pending = mutableListOf<PendingNode>()
    fun addChildren(node: TreeNode, depth: Int, areHidden: Boolean) {
        node.shownChildren.asReversed().mapTo(pending) { PendingNode(it, depth, areHidden || !isShown(it)) }
    }

    addChildren(document, depth = 0, areHidden = false)
    var id = 0 // also counts hidden nodes, so ids don't change when collapsing
    while (pending.isNotEmpty()) {
        val next = pending.removeAt(pending.lastIndex)
        val node = next.node
        if (!next.isHidden) rows += TreeRow(id, node, next.depth, node.shownChildren.any(::isShown))
        id++
        addChildren(node, next.depth + 1, areHidden = next.isHidden || node in collapsed)
    }
    return rows
}
