package com.theakram.helium.demo.ui.source

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.theme.LocalCodeStyle

@Composable
internal fun SourceText(html: String, modifier: Modifier = Modifier) {
    val parts = remember(html) { html.toSourceParts() }
    val style = LocalCodeStyle.current
    SelectionContainer(modifier) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp)) {
            items(parts) { Text(it, style = style) }
        }
    }
}

// Split by length and not by line, some pages are a few huge lines
private fun String.toSourceParts(): List<AnnotatedString> {
    val parts = mutableListOf<AnnotatedString>()
    var part = AnnotatedString.Builder()
    fun append(text: String, isTag: Boolean) {
        for (piece in text.chunked(PART_LENGTH)) {
            if (isTag) part.withStyle(TagStyle) { append(piece) } else part.append(piece)
            if (part.length > PART_LENGTH) {
                parts += part.toAnnotatedString()
                part = AnnotatedString.Builder()
            }
        }
    }

    var end = 0
    for (tag in TAG.findAll(this)) {
        append(substring(end, tag.range.first), isTag = false)
        append(tag.value, isTag = true)
        end = tag.range.last + 1
    }
    append(substring(end), isTag = false)
    if (part.length > 0) parts += part.toAnnotatedString()
    return parts
}

private const val PART_LENGTH = 1000
