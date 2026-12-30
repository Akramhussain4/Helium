package com.theakram.helium.demo.html

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.TreeNode
import kotlin.time.Duration
import kotlin.time.measureTimedValue

class ParsedPage(
    val html: String,
    val document: TreeNode,
    val problems: List<Problem>,
    val nodeCount: Int,
    val duration: Duration,
) {
    val blocks: List<Block> = readBlocks(document)
    val title: String = document.descendants().firstOrNull { it.name == "title" }?.textContent?.trim().orEmpty()

    // The text field gets slow with more than this
    val isEditable: Boolean get() = html.length <= 20_000
}

fun parsePage(html: String): ParsedPage {
    val parser = HTMLParser()
    val (document, duration) = measureTimedValue { parser.parse(html) }
    return ParsedPage(
        html = html,
        document = document,
        problems = describeProblems(parser.errors, html, document),
        nodeCount = document.descendants().count(),
        duration = duration,
    )
}
