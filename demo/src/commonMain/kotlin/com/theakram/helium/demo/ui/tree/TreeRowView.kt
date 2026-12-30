package com.theakram.helium.demo.ui.tree

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.TreeRow
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.ui.components.DemoIcons
import com.theakram.helium.demo.ui.components.demoClickable
import com.theakram.helium.demo.ui.components.onMouseHover
import com.theakram.helium.demo.ui.theme.InnerRadius
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode

@Composable
internal fun TreeRowView(row: TreeRow, inspector: Inspector, modifier: Modifier = Modifier) {
    val node = row.node
    val depth = minOf(row.depth, MAX_INDENTS)
    Row(modifier.guides(depth), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(IndentWidth * depth))
        if (row.hasChildren) {
            Toggle(isCollapsed = node in inspector.collapsed, onClick = { inspector.toggle(node) })
        } else {
            Spacer(Modifier.size(ToggleSize))
        }
        Text(
            text = remember(node) { node.toLine() },
            modifier = Modifier
                .weight(1f)
                .highlighted(node, inspector)
                .onMouseHover(
                    key = node,
                    onMove = { inspector.hoverInTree(node) },
                    onExit = { inspector.leave(node) },
                )
                .semantics { selected = node === inspector.selected }
                .demoClickable(label = "Show how to read it", onClick = { inspector.selectInTree(node) })
                .padding(horizontal = 6.dp, vertical = 2.dp),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = LocalCodeStyle.current,
        )
    }
}

@Composable
private fun Toggle(isCollapsed: Boolean, onClick: () -> Unit) {
    Box(Modifier.demoClickable(onClick = onClick).size(ToggleSize), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = DemoIcons.Expanded,
            contentDescription = if (isCollapsed) "Expand" else "Collapse",
            modifier = Modifier.rotate(if (isCollapsed) -90f else 0f),
            tint = Palette.Muted,
        )
    }
}

private fun Modifier.highlighted(node: TreeNode, inspector: Inspector) = drawBehind {
    val color = when {
        node === inspector.hovered -> Palette.HoverTint
        node === inspector.selected -> Palette.AccentTint
        else -> return@drawBehind
    }
    drawRoundRect(color, cornerRadius = CornerRadius(InnerRadius.toPx()))
}

private fun Modifier.guides(depth: Int) = drawBehind {
    for (level in 0 until depth) {
        val x = (IndentWidth * level + ToggleSize / 2).toPx()
        drawLine(Palette.Border, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
    }
}

private fun TreeNode.toLine(): AnnotatedString = buildAnnotatedString {
    when (type) {
        NodeType.ELEMENT -> withStyle(SpanStyle(Palette.Accent)) {
            append("<$name")
            for (attribute in attributes.take(20)) {
                append(" ${attribute.name}")
                withStyle(SpanStyle(Palette.Muted)) { append("=\"${attribute.value.toSingleLine()}\"") }
            }
            append(">")
        }
        NodeType.TEXT -> append("\"${data.orEmpty().toSingleLine()}\"")
        else -> withStyle(SpanStyle(Palette.Muted)) { append(outerHtml().toSingleLine()) }
    }
}

internal fun String.toSingleLine() = take(300).replace("\n", "↵")

private const val MAX_INDENTS = 12
private val IndentWidth = 16.dp
private val ToggleSize = 24.dp
