package com.theakram.helium.demo.html

import com.theakram.helium.tree.TreeNode

internal class TableReader {
    // A tiny page can ask for millions of cells with colspan and rowspan
    private var spannedCells = 20_000

    fun read(table: TreeNode, readCell: (cell: TreeNode, isHeader: Boolean) -> List<Block>): List<List<Cell>>? {
        val rows = table.tableRows().map { row -> row.childElements.filter { it.isCell() && !it.isHidden() } }
        val reserved = mutableSetOf<Position>()
        val grid = rows
            .mapIndexed { index, cells -> readRow(index, cells, rows.size, reserved, readCell) }
            .filter { row -> row.any { it.blocks.isNotEmpty() } }
        val columns = grid.maxOfOrNull { it.width } ?: return null
        return grid.map { row ->
            val missing = columns - row.width
            if (missing > 0) row + Cell(emptyList(), missing, isHeader = false) else row
        }
    }

    private fun readRow(
        rowIndex: Int,
        cells: List<TreeNode>,
        rowCount: Int,
        reserved: MutableSet<Position>,
        readCell: (cell: TreeNode, isHeader: Boolean) -> List<Block>,
    ): List<Cell> {
        val row = mutableListOf<Cell>()
        var column = 0
        fun skipReserved() {
            while (Position(rowIndex, column) in reserved) {
                row += Cell(emptyList(), columns = 1, isHeader = false)
                column++
            }
        }
        for (cell in cells) {
            skipReserved()
            val (columns, height) = cellSpan(cell)
            for (below in rowIndex + 1 until minOf(rowIndex + height, rowCount)) {
                repeat(columns) { reserved += Position(below, column + it) }
            }
            val isHeader = cell.isHtml("th")
            row += Cell(readCell(cell, isHeader), columns, isHeader)
            column += columns
        }
        skipReserved()
        return row
    }

    private fun cellSpan(cell: TreeNode): Pair<Int, Int> {
        val columns = cell.span("colspan")
        val rows = cell.span("rowspan")
        spannedCells -= columns * rows - 1
        return if (spannedCells < 0) 1 to 1 else columns to rows
    }
}

private data class Position(val row: Int, val column: Int)

private val List<Cell>.width: Int get() = sumOf { it.columns }

private fun TreeNode.tableRows(): List<TreeNode> =
    childElements
        .flatMap { if (it.localName in TABLE_SECTIONS) it.childElements else listOf(it) }
        .filter { it.isHtml("tr") && !it.isHidden() }

private fun TreeNode.isCell(): Boolean = isHtml("td") || isHtml("th")

private fun TreeNode.span(attribute: String): Int =
    getAttribute(attribute)?.trim()?.toIntOrNull()?.coerceIn(1, 50) ?: 1

private val TABLE_SECTIONS = setOf("thead", "tbody", "tfoot")
