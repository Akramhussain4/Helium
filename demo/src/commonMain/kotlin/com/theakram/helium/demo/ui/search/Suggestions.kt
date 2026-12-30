package com.theakram.helium.demo.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import com.theakram.helium.demo.ui.components.demoClickable
import com.theakram.helium.demo.ui.theme.ControlHeight
import com.theakram.helium.demo.ui.theme.ControlShape
import com.theakram.helium.demo.ui.theme.InnerShape
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun Suggestions(
    titles: List<String>,
    selectedIndex: Int,
    width: Dp,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val offset = with(LocalDensity.current) { IntOffset(0, (ControlHeight + 4.dp).roundToPx()) }
    Popup(offset = offset, onDismissRequest = onDismiss) {
        Column(
            Modifier
                .width(width)
                .shadow(8.dp, ControlShape)
                .background(Palette.Background, ControlShape)
                .border(1.dp, Palette.Border, ControlShape)
                .padding(4.dp),
        ) {
            titles.forEachIndexed { index, title ->
                Text(
                    text = title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (index == selectedIndex) Palette.AccentTint else Palette.Background, InnerShape)
                        .semantics { selected = index == selectedIndex }
                        .demoClickable(onClick = { onOpen(title) })
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                )
            }
        }
    }
}
