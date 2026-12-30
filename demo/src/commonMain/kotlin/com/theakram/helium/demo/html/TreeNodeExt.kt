package com.theakram.helium.demo.html

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode

operator fun TreeNode.contains(node: TreeNode): Boolean = generateSequence(node) { it.parent }.any { it === this }

internal fun TreeNode.isHtml(name: String): Boolean = localName == name && namespace == Namespaces.HTML

internal fun TreeNode.isHidden(): Boolean = hasAttribute("hidden")

internal fun pathOf(node: TreeNode): List<Int> =
    generateSequence(node) { it.parent }
        .mapNotNull { child -> child.parent?.children?.indexOfFirst { it === child } }
        .toList()
        .asReversed()

internal fun nodeAt(document: TreeNode, path: List<Int>): TreeNode? =
    path.fold(document as TreeNode?) { node, index -> node?.children?.getOrNull(index) }
