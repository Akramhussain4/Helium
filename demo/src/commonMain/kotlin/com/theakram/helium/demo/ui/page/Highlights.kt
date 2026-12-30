package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.contains
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.ui.components.onMouseHover
import com.theakram.helium.demo.ui.theme.Palette
import com.theakram.helium.tree.TreeNode

internal class Highlight(val node: TreeNode, val color: Color)

// Call this while drawing, so hovering doesn't recompose the page
internal fun Inspector.highlights(): List<Highlight> {
    val selected = selected
    val hovered = hovered
    return listOfNotNull(
        selected?.let { Highlight(it, Palette.AccentTint) },
        hovered?.takeIf { it !== selected }?.let { Highlight(it, Palette.HoverTint) },
    )
}

internal fun Modifier.inspectOnPointer(key: Any?, inspector: Inspector, nodeAt: (Offset) -> TreeNode): Modifier {
    var last: TreeNode? = null
    return onMouseHover(
        key = key,
        onMove = { position ->
            val node = nodeAt(position)
            last = node
            inspector.hoverOnPage(node)
        },
        onExit = { inspector.leave(last) },
    ).pointerInput(key) {
        detectTapGestures { inspector.selectOnPage(nodeAt(it)) }
    }
}

internal fun Modifier.inspectable(node: TreeNode, inspector: Inspector): Modifier =
    inspectOnPointer(node, inspector) { node }.drawWithContent {
        drawContent()
        for (highlight in inspector.highlights()) {
            if (node in highlight.node) drawRect(highlight.color, style = Stroke(3.dp.toPx()))
        }
    }
