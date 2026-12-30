package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.Cell
import com.theakram.helium.demo.html.Table
import com.theakram.helium.demo.ui.components.LinkButton
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun TableView(table: Table, context: BlockContext) {
    var expanded by remember(table) { mutableStateOf(table.rows.size <= FIRST_ROWS + 3) }
    val rows = if (expanded) table.rows else table.rows.take(FIRST_ROWS)
    CompositionLocalProvider(LocalTextStyle provides smallTextStyle()) {
        Column {
            Column(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .width(minOf(ColumnWidth * table.columns, MaxTableWidth)),
            ) {
                rows.forEachIndexed { index, row ->
                    if (index > 0) HorizontalDivider(color = Palette.Border)
                    TableRow(row, context)
                }
            }
            if (!expanded) LinkButton("Show all ${table.rows.size} rows", onClick = { expanded = true })
        }
    }
}

@Composable
private fun TableRow(cells: List<Cell>, context: BlockContext) {
    Row {
        for (cell in cells) {
            Box(Modifier.weight(cell.columns.toFloat()).padding(horizontal = 8.dp, vertical = 7.dp)) {
                BlockColumn(cell.blocks, 4.dp, context)
            }
        }
    }
}

private const val FIRST_ROWS = 12
private val ColumnWidth = 110.dp

// Compose crashes if a layout gets too wide
private val MaxTableWidth = 20_000.dp
