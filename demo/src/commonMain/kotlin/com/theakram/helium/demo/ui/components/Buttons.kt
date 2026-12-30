package com.theakram.helium.demo.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.theme.ControlHeight
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.Palette

@Composable
fun BorderedButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .border(1.dp, Palette.Border, ControlShape)
            .demoClickable(onClick = onClick)
            .height(ControlHeight)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, maxLines = 1)
    }
}

@Composable
fun LinkButton(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .demoClickable(onClick = onClick)
            .height(30.dp)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = Palette.Accent, maxLines = 1)
    }
}
