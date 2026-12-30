package com.theakram.helium.demo.html

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

fun readBlocks(document: TreeNode): List<Block> {
    val base = document.descendants().firstOrNull { it.isHtml("base") && it.hasAttribute("href") }?.getAttribute("href")
    val body = document.findChildElement("html")?.findChildElement("body") ?: return emptyList()
    return PageReader(base).read(body)
}

private class PageReader(private val base: String?) {
    private val tables = TableReader()

    fun read(node: TreeNode): List<Block> = collect(node, Style(), 0)

    private fun collect(node: TreeNode, style: Style, depth: Int): List<Block> =
        BlockCollector(node).apply { readChildren(node, style, depth) }.finish()

    private fun BlockCollector.readChildren(node: TreeNode, style: Style, depth: Int) {
        // Avoid a stack overflow, just keep the text
        if (depth > MAX_DEPTH) return text(node.textContent.orEmpty(), style, node)
        node.children.forEach { readNode(it, style, depth + 1) }
    }

    private fun BlockCollector.readNode(node: TreeNode, style: Style, depth: Int) {
        if (node.type == NodeType.TEXT) return text(node.data.orEmpty(), style, node.parent ?: node)
        if (node.type != NodeType.ELEMENT) return
        if (node.namespace == Namespaces.MATHML) return readFormula(node, style, depth)
        if (node.namespace != Namespaces.HTML || node.localName in SKIPPED || node.isHidden()) return
        readElement(node, style.with(node), depth)
    }

    private fun BlockCollector.readElement(node: TreeNode, style: Style, depth: Int) {
        when (node.localName) {
            "br" -> lineBreak(style, node)
            "hr" -> add(Rule(node))
            "img" -> readPicture(node, caption = null, style, depth)
            "figure" -> readFigure(node, style, depth)
            "h1", "h2", "h3", "h4", "h5", "h6" -> readHeading(node, style, depth)
            "ul", "ol", "menu" -> readList(node, style, depth)
            "blockquote" -> {
                val blocks = collect(node, style, depth + CONTAINER_DEPTH)
                if (blocks.isNotEmpty()) add(Quote(node, blocks))
            }
            "pre" -> readCode(node)
            "table" -> readTable(node, style, depth)
            in BLOCKS -> inBlock(node) { readChildren(node, style, depth) }
            else -> readChildren(node, style, depth)
        }
    }

    private fun BlockCollector.readFormula(node: TreeNode, style: Style, depth: Int) {
        val shift = when (node.localName) {
            "msup" -> 1
            "msub" -> -1
            "annotation", "annotation-xml" -> return
            else -> 0
        }
        if (shift == 0 || depth > MAX_DEPTH) return readChildren(node, style, depth)
        node.childElements.forEachIndexed { index, child ->
            readNode(child, if (index == 0) style else style.copy(shift = shift), depth + 1)
        }
    }

    private fun BlockCollector.readHeading(node: TreeNode, style: Style, depth: Int) {
        val text = collect(node, style, depth).flatMap { (it as? Paragraph)?.text.orEmpty() }
        if (text.isNotEmpty()) add(Heading(node, node.localName.orEmpty().last().digitToInt(), text))
    }

    private fun BlockCollector.readCode(node: TreeNode) {
        val text = node.textContent.orEmpty().trim('\n')
        if (text.isNotBlank()) add(Code(node, listOf(Span(text, Style(code = true), node))))
    }

    private fun BlockCollector.readFigure(node: TreeNode, style: Style, depth: Int) {
        val image = node.descendants().firstOrNull { it.isHtml("img") }
        if (image == null) {
            inBlock(node) { readChildren(node, style, depth) }
        } else {
            readPicture(image, node.findChildElement("figcaption"), style, depth)
        }
    }

    private fun BlockCollector.readPicture(image: TreeNode, caption: TreeNode?, style: Style, depth: Int) {
        val width = image.length("width")
        val height = image.length("height")
        // Images are always drawn as blocks, so inline icons would split the text
        if (width in ICON_SIZES || height in ICON_SIZES) return
        val url = image.getAttribute("src")
            ?.let { resolveUrl(base, it) }
            ?.takeIf { it.startsWith("http", ignoreCase = true) }
            ?: return
        val alt = image.getAttribute("alt").orEmpty().replace(WHITESPACE, " ").trim()
        val captionBlocks = caption?.let { collect(it, style, depth + CONTAINER_DEPTH) }.orEmpty()
        add(Picture(image, url, alt, width, height, captionBlocks))
    }

    private fun BlockCollector.readList(node: TreeNode, style: Style, depth: Int) {
        val items = mutableListOf<List<Block>>()
        for (child in node.children) {
            val isItem = child.isHtml("li")
            if (isItem && child.isHidden()) continue
            val blocks = if (isItem) {
                collect(child, style, depth + CONTAINER_DEPTH)
            } else {
                BlockCollector(child).apply { readNode(child, style, depth + CONTAINER_DEPTH) }.finish()
            }
            if (blocks.isEmpty()) continue
            // <ul> directly inside <ul>, add it to the previous item
            if (isItem || items.isEmpty()) items += blocks else items[items.lastIndex] = items.last() + blocks
        }
        if (items.isEmpty()) return
        val start = node.getAttribute("start")?.trim()?.toIntOrNull() ?: 1
        add(ListBlock(node, ordered = node.localName == "ol", start, items))
    }

    private fun BlockCollector.readTable(node: TreeNode, style: Style, depth: Int) {
        node.findChildElement("caption")?.let { caption ->
            inBlock(caption) { readChildren(caption, style.copy(bold = true), depth) }
        }
        val rows = tables.read(node) { cell, isHeader ->
            collect(cell, style.copy(bold = isHeader), depth + CONTAINER_DEPTH)
        } ?: return
        add(Table(node, rows, columns = rows.first().sumOf { it.columns }))
    }

    private fun Style.with(node: TreeNode): Style = when (node.localName) {
        "b", "strong" -> copy(bold = true)
        "i", "em", "cite", "dfn", "var" -> copy(italic = true)
        "s", "strike", "del" -> copy(strikethrough = true)
        "code", "kbd", "samp", "tt" -> copy(code = true)
        "sup" -> copy(shift = 1)
        "sub" -> copy(shift = -1)
        "a" -> copy(link = resolveLink(node) ?: link)
        else -> this
    }

    private fun resolveLink(node: TreeNode): String? {
        val href = node.getAttribute("href") ?: return null
        return if (href.startsWith("#")) href else resolveUrl(base, href)
    }
}

private fun TreeNode.length(attribute: String): Int =
    getAttribute(attribute)?.trim()?.removeSuffix("px")?.toIntOrNull()?.coerceIn(0, 4000) ?: 0

private const val MAX_DEPTH = 150

// Quotes, lists and tables also use a lot of stack when drawn
private const val CONTAINER_DEPTH = 5
private val ICON_SIZES = 1..30
private val SKIPPED = setOf(
    "script", "style", "noscript", "template", "title", "iframe", "object", "embed", "audio", "video", "canvas",
    "select", "textarea", "input", "datalist",
)
private val BLOCKS = setOf(
    "address", "article", "aside", "body", "caption", "center", "dd", "details", "dialog", "div", "dl", "dt",
    "fieldset", "figcaption", "footer", "form", "header", "hgroup", "legend", "li", "main", "nav", "p", "search",
    "section", "summary", "tbody", "td", "tfoot", "th", "thead", "tr",
)
