package com.theakram.helium.demo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.components.DemoIcons
import com.theakram.helium.demo.ui.components.demoClickable
import com.theakram.helium.demo.ui.theme.ControlHeight
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.Palette

@Composable
fun SearchField(
    title: String?,
    suggest: suspend (String) -> List<String>,
    onOpen: (String) -> Unit,
    onOpenRandom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val state = remember { SearchState() }
    val currentSuggest by rememberUpdatedState(suggest)
    LaunchedEffect(state) { state.loadSuggestions { currentSuggest(it) } }
    fun close() {
        state.clear()
        focusManager.clearFocus()
    }
    fun open(article: String) {
        if (article.isBlank()) return
        close()
        onOpen(article)
    }

    var isFocused by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        val width = maxWidth
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ControlHeight)
                .background(Palette.Background, ControlShape)
                .border(if (isFocused) 2.dp else 1.dp, if (isFocused) Palette.Accent else Palette.Border, ControlShape)
                .padding(start = 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(DemoIcons.Search, contentDescription = null, tint = Palette.Muted)
            QueryField(
                state = state,
                placeholder = title.takeUnless { isFocused },
                onGo = { open(state.result) },
                onClose = ::close,
                modifier = Modifier.weight(1f).onFocusChanged { isFocused = it.isFocused },
            )
            RandomButton(
                onClick = {
                    close()
                    onOpenRandom()
                },
            )
        }
        if (state.suggestions.isNotEmpty()) {
            Suggestions(
                state.suggestions,
                state.selectedIndex,
                width,
                onOpen = ::open,
                onDismiss = state::hideSuggestions,
            )
        }
    }
}

@Composable
private fun QueryField(
    state: SearchState,
    placeholder: String?,
    onGo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        state = state.input,
        modifier = modifier
            .semantics { contentDescription = "Search Wikipedia" }
            .onPreviewKeyEvent { event -> handleKey(event, onMove = state::move, onClose = onClose) },
        textStyle = LocalTextStyle.current.copy(color = Palette.Text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        onKeyboardAction = { onGo() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(Palette.Text),
        decorator = { field ->
            if (state.input.text.isEmpty()) {
                Text(
                    text = placeholder ?: "Search Wikipedia",
                    color = if (placeholder == null) Palette.Muted else Palette.Text,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }
            field()
        },
    )
}

private fun handleKey(event: KeyEvent, onMove: (step: Int) -> Boolean, onClose: () -> Unit): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    return when (event.key) {
        Key.DirectionDown -> onMove(1)
        Key.DirectionUp -> onMove(-1)
        Key.Escape -> {
            onClose()
            true
        }
        else -> false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RandomButton(onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = {
            PlainTooltip(containerColor = Palette.Text, contentColor = Palette.Background) { Text("Random article") }
        },
        state = rememberTooltipState(),
    ) {
        Box(Modifier.demoClickable(onClick = onClick).size(28.dp), contentAlignment = Alignment.Center) {
            Icon(DemoIcons.Shuffle, contentDescription = "Random article", tint = Palette.Muted)
        }
    }
}
