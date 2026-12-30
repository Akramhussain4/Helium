package com.theakram.helium.demo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.ui.components.SegmentedControl
import com.theakram.helium.demo.ui.page.PagePanel
import com.theakram.helium.demo.ui.source.SourcePanel
import com.theakram.helium.demo.ui.tree.TreePanel

private enum class PanelTab(val title: String) { Page("Page"), Tree("Tree"), Html("HTML") }

@Composable
internal fun Panels(state: DemoState, isWide: Boolean, modifier: Modifier = Modifier) {
    if (isWide) WidePanels(state, modifier) else NarrowPanels(state, modifier)
}

@Composable
private fun WidePanels(state: DemoState, modifier: Modifier = Modifier) {
    val sample = state.visit.sample
    var tab by remember(sample) { mutableStateOf(if (sample == null) PanelTab.Tree else PanelTab.Html) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        TabPanel(
            state = state,
            tab = tab,
            isWide = true,
            title = { PanelTabs(listOf(PanelTab.Html, PanelTab.Tree), tab, onSelect = { tab = it }) },
            modifier = Modifier.weight(1f),
        )
        TabPanel(
            state = state,
            tab = PanelTab.Page,
            isWide = true,
            title = { PanelTitle(state.visit.page.title.ifEmpty { "Untitled" }) },
            modifier = Modifier.weight(1.25f),
        )
    }
}

@Composable
private fun NarrowPanels(state: DemoState, modifier: Modifier = Modifier) {
    // Back to the page tab whenever another page opens
    var tab by remember(state.visit) { mutableStateOf(PanelTab.Page) }
    TabPanel(
        state = state,
        tab = tab,
        isWide = false,
        title = { PanelTabs(PanelTab.entries, tab, onSelect = { tab = it }) },
        modifier = modifier,
    )
}

@Composable
private fun TabPanel(
    state: DemoState,
    tab: PanelTab,
    isWide: Boolean,
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (tab) {
        PanelTab.Page -> PagePanel(state, isWide, title, modifier)
        PanelTab.Tree -> TreePanel(state.visit, state.inspector, title, modifier)
        PanelTab.Html -> SourcePanel(state.visit, state::onHtmlEdited, state::startOver, title, modifier)
    }
}

@Composable
private fun PanelTabs(tabs: List<PanelTab>, selected: PanelTab, onSelect: (PanelTab) -> Unit) {
    SegmentedControl(tabs, selected, title = PanelTab::title, onSelect = onSelect, height = 32.dp)
}

@Composable
private fun PanelTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(start = 6.dp),
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
