package com.theakram.helium.demo.html

import com.theakram.helium.ParseError
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

class Problem(val line: Int, val start: Int, val end: Int, val description: String)

// The spec has no error codes for misplaced tags, so those are described by the tag itself
internal fun describeProblems(errors: List<ParseError>, html: String, document: TreeNode): List<Problem> {
    var needsDoctype = document.children.none { it.type == NodeType.DOCUMENT_TYPE }
    // Misplaced text gives one error per character
    return errors.groupBy { it.position to it.code }.values.map { same ->
        val code = same.first().code
        val location = checkNotNull(same.first().location)
        val isAtEnd = code == null && location.offset >= html.length
        val (start, end) = if (isAtEnd) html.length to html.length else html.rangeAt(location.offset)
        val marked = html.substring(start, end).let { if (it.length > 40) it.take(39) + "…" else it }
        val description = when {
            code != null -> code.replace('-', ' ').replaceFirstChar { it.uppercase() }
            needsDoctype -> "The document doesn't start with <!doctype html>".also { needsDoctype = false }
            isAtEnd -> "The document ends while a tag is still open"
            marked.startsWith("</") -> "$marked doesn't match the tag that is open"
            !marked.startsWith("<") -> "Text that isn't expected here"
            same.size > 1 -> "Text before $marked that isn't allowed there"
            else -> "$marked isn't expected here"
        }
        Problem(location.line, start, end, description)
    }
}

private fun String.rangeAt(offset: Int): Pair<Int, Int> {
    val nearest = maxOf(0, offset - MAX_MARK)
    var start = offset - 1
    while (start >= nearest && this[start] != '<' && this[start] != '>') start--
    if (start >= nearest && this[start] == '<') {
        var end = offset
        while (end < length && end - start < MAX_MARK && this[end - 1] != '>') end++
        return start to end
    }
    start = offset
    while (start > nearest && !this[start - 1].isWhitespace() && this[start - 1] != '>') start--
    return start to offset
}

private const val MAX_MARK = 1000
