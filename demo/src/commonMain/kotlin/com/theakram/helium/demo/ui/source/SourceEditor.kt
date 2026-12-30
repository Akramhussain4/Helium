package com.theakram.helium.demo.ui.source

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.ParsedPage
import com.theakram.helium.demo.html.Problem
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun SourceEditor(state: SourceEditorState, page: ParsedPage, modifier: Modifier = Modifier) {
    val style = LocalCodeStyle.current
    val measurer = rememberTextMeasurer(cacheSize = 128)
    BasicTextField(
        state = state.text,
        // Scrolls the whole field instead of its text, so the line numbers move along
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(state.scroll)
            .padding(top = 12.dp, bottom = 12.dp, end = 14.dp)
            .lineNumbers(state, page.problems, measurer, style)
            .padding(start = NumbersWidth)
            .focusRequester(state.focus)
            .semantics { contentDescription = "HTML" },
        textStyle = style,
        onTextLayout = { getResult -> state.layout = getResult() },
        cursorBrush = SolidColor(Palette.Text),
        outputTransformation = remember(page) { SourceHighlighter(page) },
        decorator = { field ->
            if (state.text.text.isEmpty()) {
                Text("Type or paste HTML here", color = Palette.Muted, style = style)
            }
            field()
        },
    )
}

private fun Modifier.lineNumbers(
    state: SourceEditorState,
    problems: List<Problem>,
    measurer: TextMeasurer,
    style: TextStyle,
): Modifier {
    val wrongLines = problems.mapTo(HashSet()) { it.line }
    return drawBehind {
        val layout = state.layout ?: return@drawBehind
        val text = layout.layoutInput.text.text
        val scroll = state.scroll
        val right = (NumbersWidth - 14.dp).toPx()
        var number = 1
        var start = 0
        while (true) {
            val top = layout.getLineTop(layout.getLineForOffset(start))
            if (top > scroll.value + scroll.viewportSize) break
            if (top > scroll.value - 100) {
                val color = if (number in wrongLines) Palette.Error else Palette.Muted
                val measured = measurer.measure("$number", style.copy(color = color))
                drawText(measured, topLeft = Offset(right - measured.size.width, top))
            }
            val lineBreak = text.indexOf('\n', start)
            if (lineBreak < 0) break
            start = lineBreak + 1
            number++
        }
    }
}

private val NumbersWidth = 46.dp
