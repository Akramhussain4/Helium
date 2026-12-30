package com.theakram.helium.demo.ui.tree

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.ParsedPage
import com.theakram.helium.demo.html.treeRows
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.state.Visit
import com.theakram.helium.demo.ui.components.LinkButton
import com.theakram.helium.demo.ui.components.Panel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun TreePanel(visit: Visit, inspector: Inspector, title: @Composable () -> Unit, modifier: Modifier = Modifier) {
    var showWhitespace by remember { mutableStateOf(false) }
    val page = visit.page
    Panel(
        title = title,
        details = { key(page) { NodeDetails(page.document, inspector) } },
        detailsHeight = 172.dp,
        modifier = modifier,
        summary = page.summary(),
        actions = {
            LinkButton(
                title = if (showWhitespace) "Hide whitespace" else "Show whitespace",
                onClick = { showWhitespace = !showWhitespace },
            )
        },
    ) {
        Tree(page, inspector, visit.treeScroll, showWhitespace, Modifier.weight(1f))
    }
}

@Composable
private fun Tree(
    page: ParsedPage,
    inspector: Inspector,
    scroll: LazyListState,
    showWhitespace: Boolean,
    modifier: Modifier = Modifier,
) {
    val rows by remember(page, inspector, showWhitespace) {
        derivedStateOf { treeRows(page.document, inspector.collapsed, showWhitespace) }
    }
    LaunchedEffect(page, inspector, scroll, showWhitespace) {
        snapshotFlow { inspector.treeTarget }.collectLatest { target ->
            if (target == null) return@collectLatest
            delay(40.milliseconds) // debounce mouse movement
            val index = rows.indexOfFirst { it.node === target.node }
            // The first and last items may be cut off
            val visible = scroll.layoutInfo.visibleItemsInfo.map { it.index }.drop(1).dropLast(1)
            if (index >= 0 && index !in visible) scroll.scrollToItem(maxOf(0, index - 4))
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = scroll,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
    ) {
        items(rows, key = { it.id }) { row -> TreeRowView(row, inspector) }
    }
}

private fun ParsedPage.summary(): String {
    val milliseconds = duration.inWholeMilliseconds
    val time = if (milliseconds < 1) "under 1" else "$milliseconds"
    return "${nodeCount.withSeparators()} nodes in $time\u00A0ms"
}

private fun Int.withSeparators() = toString().reversed().chunked(3).joinToString(",").reversed()
