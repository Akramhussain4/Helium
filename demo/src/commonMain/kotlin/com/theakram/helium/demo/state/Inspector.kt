package com.theakram.helium.demo.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.theakram.helium.tree.TreeNode

class Inspector {
    var selected by mutableStateOf<TreeNode?>(null)
        private set

    var hovered by mutableStateOf<TreeNode?>(null)
        private set

    var collapsed by mutableStateOf(emptySet<TreeNode>())
        private set

    var pageTarget by mutableStateOf<ScrollTarget?>(null)
        private set
    var treeTarget by mutableStateOf<ScrollTarget?>(null)
        private set

    fun selectInTree(node: TreeNode) {
        selected = node
        showOnPage(node)
    }

    fun selectOnPage(node: TreeNode) {
        selected = node
        collapsed = collapsed - generateSequence(node.parent) { it.parent }.toSet()
        treeTarget = ScrollTarget(node)
    }

    fun hoverInTree(node: TreeNode) {
        hovered = node
    }

    fun hoverOnPage(node: TreeNode) {
        if (node === hovered) return
        hovered = node
        treeTarget = ScrollTarget(node)
    }

    fun leave(node: TreeNode?) {
        if (hovered === node) hovered = null
    }

    fun toggle(node: TreeNode) {
        collapsed = if (node in collapsed) collapsed - node else collapsed + node
    }

    fun showOnPage(node: TreeNode) {
        pageTarget = ScrollTarget(node)
    }

    fun reset(selected: TreeNode? = null, collapsed: Set<TreeNode> = emptySet()) {
        this.selected = selected
        this.collapsed = collapsed
        hovered = null
        pageTarget = null
        treeTarget = null
    }
}

// Not a data class, so scrolling to the same node twice works
class ScrollTarget(val node: TreeNode)
