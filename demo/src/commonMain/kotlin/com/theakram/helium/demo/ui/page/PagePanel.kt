package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.ui.components.LinkButton
import com.theakram.helium.demo.ui.components.LoadingBar
import com.theakram.helium.demo.ui.components.Panel
import com.theakram.helium.demo.ui.components.PanelHint
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

private const val WIKIPEDIA_LICENSE = "https://creativecommons.org/licenses/by-sa/4.0/"

@Composable
fun PagePanel(state: DemoState, isWide: Boolean, title: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Panel(
        title = title,
        details = {
            Breadcrumbs(
                inspector = state.inspector,
                hint = if (isWide) {
                    "Hover anything to find it in the tree"
                } else {
                    "Tap anything, then open Tree to find it there"
                },
            )
        },
        detailsHeight = 36.dp,
        modifier = modifier,
        actions = {
            state.sourceUrl?.let { url ->
                LinkButton(if (isWide) "CC BY-SA 4.0" else "License", onClick = { uriHandler.openUri(WIKIPEDIA_LICENSE) })
                LinkButton(if (isWide) "Open on Wikipedia" else "Original", onClick = { uriHandler.openUri(url) })
            }
        },
    ) {
        Box(Modifier.weight(1f)) {
            val isLoading = state.loadingTitle != null
            PageView(
                page = state.visit.page,
                scroll = state.visit.pageScroll,
                inspector = state.inspector,
                images = state.images,
                // The desktop app throws if the link is malformed
                onLink = { url -> if (!state.follow(url)) runCatching { uriHandler.openUri(url) } },
                modifier = Modifier.alpha(if (isLoading) 0.4f else 1f),
            )
            if (isLoading) LoadingBar()
        }
    }
}

@Composable
private fun Breadcrumbs(inspector: Inspector, hint: String) {
    val node = inspector.hovered ?: inspector.selected
    if (node == null) {
        PanelHint(hint)
    } else {
        Text(
            text = node.breadcrumbs(),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = LocalCodeStyle.current,
            color = Palette.Muted,
            maxLines = 1,
            overflow = TextOverflow.StartEllipsis,
        )
    }
}

private fun TreeNode.breadcrumbs(): String =
    generateSequence(this) { it.parent }
        .filter { it.type == NodeType.ELEMENT }
        .toList()
        .asReversed()
        .joinToString(" › ") { it.name.orEmpty() }
