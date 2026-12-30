package com.theakram.helium.demo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.data.Sample
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.ui.components.SegmentedControl
import com.theakram.helium.demo.ui.search.SearchField
import com.theakram.helium.demo.ui.theme.ControlHeight
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun PagePicker(state: DemoState, isWide: Boolean) {
    if (isWide) {
        Row(
            modifier = Modifier.heightIn(min = ControlHeight),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PageTabs(state)
            SearchOrNote(state, Modifier.padding(start = 8.dp))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PageTabs(state, Modifier.fillMaxWidth(), fillWidth = true)
            Row(Modifier.heightIn(min = ControlHeight), verticalAlignment = Alignment.CenterVertically) {
                SearchOrNote(state, Modifier.padding(start = 2.dp))
            }
        }
    }
}

@Composable
private fun PageTabs(state: DemoState, modifier: Modifier = Modifier, fillWidth: Boolean = false) {
    SegmentedControl(
        options = listOf(null) + Sample.entries,
        selected = state.currentSample,
        title = { it?.title ?: "Wikipedia" },
        onSelect = state::switchTo,
        modifier = modifier,
        fillWidth = fillWidth,
    )
}

@Composable
private fun RowScope.SearchOrNote(state: DemoState, noteModifier: Modifier) {
    val sample = state.currentSample
    if (sample != null) {
        Text(sample.note, noteModifier.weight(1f), color = Palette.Muted)
        return
    }
    SearchField(
        title = state.loadingTitle ?: state.articleTitle,
        suggest = { state.wikipedia.suggestions(it) },
        onOpen = { state.open(it) },
        onOpenRandom = state::openRandom,
        modifier = Modifier.weight(1f, fill = false).widthIn(max = 560.dp),
    )
}
