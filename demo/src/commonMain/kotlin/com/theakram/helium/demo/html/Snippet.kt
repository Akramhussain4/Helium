package com.theakram.helium.demo.html

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

class Snippet(val code: String, val results: List<Pair<String, String>>)

fun snippetFor(node: TreeNode, document: TreeNode): Snippet? {
    if (node.type == NodeType.ELEMENT) {
        val attributes = node.attributes.take(3).map { "getAttribute(${it.name.quoted()})" to it.value }
        val content = listOf("outerHtml()" to node.outerHtml(), "textContent" to node.textContent.orEmpty())
        return Snippet(queryFor(node, document) ?: return null, content + attributes)
    }
    val parent = node.parent ?: return null
    val finder = if (parent === document) "document" else queryFor(parent, document) ?: return null
    val index = parent.children.indexOfFirst { it === node }
    val isDoctype = node.type == NodeType.DOCUMENT_TYPE
    val result = if (isDoctype) "name" to node.name.orEmpty() else "data" to node.data.orEmpty()
    return Snippet("$finder\n    .children[$index]", listOf(result))
}

private fun queryFor(element: TreeNode, document: TreeNode): String? {
    val id = element.getAttribute("id")
    if (!id.isNullOrEmpty() && document.getElementById(id) === element) {
        return "document.getElementById(${id.quoted()})"
    }
    val condition = "{ it.name == ${element.name.orEmpty().quoted()} }"
    val index = document.descendants().filter { it.name == element.name }.indexOfFirst { it === element }
    return when (index) {
        -1 -> null
        0 -> "document.descendants().first $condition"
        else -> "document.descendants().filter $condition.elementAt($index)"
    }
}

private fun String.quoted(): String {
    val escaped = replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$").replace("\n", "\\n")
    return "\"$escaped\""
}
