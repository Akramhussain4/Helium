package com.theakram.helium.demo.ui.source

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import com.theakram.helium.demo.html.ParsedPage
import com.theakram.helium.demo.ui.theme.Palette

internal val TAG = Regex("<[^<>]*>")
internal val TagStyle = SpanStyle(Palette.Accent)

internal class SourceHighlighter(private val page: ParsedPage) : OutputTransformation {
    private val tags = tagsIn(page.html)
    private val problems = page.problems.distinctBy { it.start }.filter { it.start < it.end }

    override fun TextFieldBuffer.transformOutput() {
        val text = asCharSequence()
        // The page may lag behind the text by a frame
        val isParsed = text.contentEquals(page.html)
        for (tag in if (isParsed) tags else tagsIn(text)) addStyle(TagStyle, tag.first, tag.last + 1)
        if (!isParsed) return
        val mark = SpanStyle(
            color = Palette.Error,
            // Otherwise it covers the selection
            background = if (selection.collapsed) Palette.ErrorTint else Color.Unspecified,
            textDecoration = TextDecoration.Underline,
        )
        for (problem in problems) addStyle(mark, problem.start, problem.end)
    }
}

private fun tagsIn(html: CharSequence): List<IntRange> = TAG.findAll(html).map { it.range }.toList()
