package com.theakram.helium.demo.ui.tree

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.Snippet
import com.theakram.helium.demo.html.snippetFor
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.ui.components.PanelHint
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette
import com.theakram.helium.tree.TreeNode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun NodeDetails(document: TreeNode, inspector: Inspector) {
    var node by remember { mutableStateOf(inspector.selected) }
    LaunchedEffect(inspector) {
        snapshotFlow { inspector.hovered ?: inspector.selected }.collectLatest {
            delay(60.milliseconds) // debounce mouse movement
            node = it
        }
    }
    val snippet = remember(node, document) { node?.let { snippetFor(it, document) } }
    when {
        node == null -> PanelHint("Hover a node to see how to get it in Kotlin. Click to pin it.")
        snippet == null -> PanelHint("This node is inside a <template>, use templateContent to get it.")
        else -> SnippetView(snippet)
    }
}

@Composable
private fun SnippetView(snippet: Snippet, modifier: Modifier = Modifier) {
    val style = LocalCodeStyle.current
    SelectionContainer(modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(snippet.code, Modifier.padding(bottom = 6.dp), style = style)
            for ((name, value) in snippet.results) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(".$name", color = Palette.Accent, style = style)
                    Text(
                        text = value.toSingleLine().ifEmpty { "(empty)" },
                        color = Palette.Muted,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                        style = style,
                    )
                }
            }
        }
    }
}
