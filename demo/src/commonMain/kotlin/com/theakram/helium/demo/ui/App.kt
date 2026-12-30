package com.theakram.helium.demo.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.ui.components.LoadingBar
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.DemoTheme
import com.theakram.helium.demo.ui.theme.Palette

@Composable
fun App(state: DemoState) {
    DemoTheme {
        Surface(Modifier.fillMaxSize()) {
            BoxWithConstraints {
                Demo(state, isWide = maxWidth >= 900.dp)
            }
        }
    }
}

@Composable
private fun Demo(state: DemoState, isWide: Boolean) {
    val edge = if (isWide) 24.dp else 12.dp
    Column(Modifier.padding(start = edge, end = edge, bottom = edge)) {
        Header(isWide, onCopy = state::copy)
        PagePicker(state, isWide)
        state.message?.let { ErrorMessage(it) }
        Spacer(Modifier.height(if (isWide) 16.dp else 10.dp))
        if (state.isStarting) {
            Starting(state.loadingTitle.orEmpty(), Modifier.weight(1f))
        } else {
            Panels(state, isWide, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ErrorMessage(message: String) {
    Text(
        text = message,
        modifier = Modifier
            .padding(top = 10.dp)
            .fillMaxWidth()
            .background(Palette.ErrorTint, ControlShape)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Palette.Error,
    )
}

@Composable
private fun Starting(title: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().clip(ControlShape).border(1.dp, Palette.Border, ControlShape),
        contentAlignment = Alignment.Center,
    ) {
        LoadingBar(Modifier.align(Alignment.TopCenter))
        Text("Opening $title…", color = Palette.Muted)
    }
}
