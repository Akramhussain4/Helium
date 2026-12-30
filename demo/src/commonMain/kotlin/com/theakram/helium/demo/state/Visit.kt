package com.theakram.helium.demo.state

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import com.theakram.helium.demo.data.Sample
import com.theakram.helium.demo.html.ParsedPage

class Visit(val address: String, page: ParsedPage) {
    val sample: Sample? = Sample.at(address)

    var page by mutableStateOf(page)

    val editor = TextFieldState(if (page.isEditable) page.html else "", TextRange.Zero)

    val editorScroll = ScrollState(0)
    val pageScroll = LazyListState()
    val treeScroll = LazyListState()
}
