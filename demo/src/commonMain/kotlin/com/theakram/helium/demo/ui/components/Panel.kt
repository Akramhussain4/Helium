package com.theakram.helium.demo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.Palette

@Composable
fun Panel(
    title: @Composable () -> Unit,
    details: @Composable () -> Unit,
    detailsHeight: Dp,
    modifier: Modifier = Modifier,
    summary: String = "",
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.clip(ControlShape).border(1.dp, Palette.Border, ControlShape)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (summary.isEmpty()) {
                Box(Modifier.weight(1f)) { title() }
            } else {
                title()
                Summary(summary, Modifier.weight(1f).padding(start = 8.dp))
            }
            actions()
        }
        HorizontalDivider(color = Palette.Border)
        content()
        HorizontalDivider(color = Palette.Border)
        Box(Modifier.fillMaxWidth().height(detailsHeight).background(Palette.Surface)) { details() }
    }
}

@Composable
private fun Summary(text: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        // Not enough room on phones
        if (maxWidth > 100.dp) {
            Text(text, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun PanelHint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = Palette.Muted)
}

@Composable
fun LoadingBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        modifier = modifier.fillMaxWidth().height(2.dp),
        color = Palette.Accent,
        trackColor = Palette.AccentTint,
    )
}
