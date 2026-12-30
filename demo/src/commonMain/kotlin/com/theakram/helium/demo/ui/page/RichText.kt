package com.theakram.helium.demo.ui.page

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.theakram.helium.demo.html.Span
import com.theakram.helium.demo.html.Style
import com.theakram.helium.demo.html.contains
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette
import com.theakram.helium.tree.TreeNode

@Composable
internal fun RichText(
    node: TreeNode,
    spans: List<Span>,
    context: BlockContext,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    softWrap: Boolean = true,
) {
    val mono = LocalCodeStyle.current.fontFamily
    val text = remember(spans, mono, context.onLink) { spans.toAnnotatedString(mono, context.onLink) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        modifier = modifier
            .inspectOnPointer(spans, context.inspector) { position ->
                layout?.let { spans.nodeAt(it.getOffsetForPosition(position)) } ?: node
            }
            .drawBehind {
                for (highlight in context.inspector.highlights()) {
                    if (node in highlight.node) {
                        drawRect(highlight.color)
                    } else if (highlight.node in node) {
                        val current = layout ?: continue
                        for (range in spans.rangesIn(highlight.node)) {
                            // layout may still be from the previous text
                            if (range.end > current.layoutInput.text.length) continue
                            drawPath(current.getPathForRange(range.start, range.end), highlight.color)
                        }
                    }
                }
            },
        softWrap = softWrap,
        onTextLayout = { layout = it },
        style = style,
    )
}

private fun List<Span>.nodeAt(offset: Int): TreeNode {
    var end = 0
    val span = firstOrNull { span ->
        end += span.text.length
        offset < end
    }
    return (span ?: last()).node
}

// Merges adjacent spans so the highlights don't overlap
internal fun List<Span>.rangesIn(node: TreeNode): List<TextRange> {
    val ranges = mutableListOf<TextRange>()
    var start = 0
    for (span in this) {
        val end = start + span.text.length
        if (span.node in node) {
            val from = if (ranges.lastOrNull()?.end == start) ranges.removeLast().start else start
            ranges += TextRange(from, end)
        }
        start = end
    }
    return ranges
}

private fun List<Span>.toAnnotatedString(mono: FontFamily?, onLink: (String) -> Unit): AnnotatedString =
    buildAnnotatedString {
        for (span in this@toAnnotatedString) {
            withStyle(span.style.toSpanStyle(mono)) {
                val link = span.style.link
                if (link == null) {
                    append(span.text)
                } else {
                    withLink(LinkAnnotation.Clickable(link, LinkStyles) { onLink(link) }) { append(span.text) }
                }
            }
        }
    }

private val LinkStyles = TextLinkStyles(
    style = SpanStyle(Palette.Accent),
    hoveredStyle = SpanStyle(textDecoration = TextDecoration.Underline),
)

private fun Style.toSpanStyle(mono: FontFamily?) = SpanStyle(
    fontWeight = if (bold) FontWeight.SemiBold else null,
    fontStyle = if (italic) FontStyle.Italic else null,
    fontFamily = if (code) mono else null,
    fontSize = when {
        shift != 0 -> 0.75.em
        code -> 0.93.em
        else -> TextUnit.Unspecified
    },
    baselineShift = when (shift) {
        1 -> BaselineShift(0.4f)
        -1 -> BaselineShift(-0.2f)
        else -> null
    },
    textDecoration = if (strikethrough) TextDecoration.LineThrough else null,
)
