package com.theakram.helium.demo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.theme.ControlHeight
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.InnerShape
import com.theakram.helium.demo.ui.theme.Palette

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    title: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = ControlHeight,
    fillWidth: Boolean = false,
) {
    Row(
        modifier = modifier
            .height(height)
            .background(Palette.SurfaceDark, ControlShape)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for (option in options) {
            val text = title(option)
            Segment(
                title = text,
                isSelected = option == selected,
                onClick = { onSelect(option) },
                // roughly proportional to the text width
                modifier = if (fillWidth) Modifier.weight(text.length + 4f) else Modifier,
                padding = if (fillWidth) 2.dp else 12.dp,
            )
        }
    }
}

@Composable
private fun Segment(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    padding: Dp = 12.dp,
) {
    val look = if (isSelected) {
        Modifier.background(Palette.Background, InnerShape).border(1.dp, Palette.Border, InnerShape)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(look)
            .demoSelectable(selected = isSelected, onClick = onClick)
            .fillMaxHeight()
            .padding(horizontal = padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            color = if (isSelected) Palette.Accent else Palette.Muted,
            maxLines = 1,
            softWrap = false,
        )
    }
}
