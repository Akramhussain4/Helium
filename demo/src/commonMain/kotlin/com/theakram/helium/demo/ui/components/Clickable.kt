package com.theakram.helium.demo.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ripple
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusEventModifierNode
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.ui.theme.InnerRadius
import com.theakram.helium.demo.ui.theme.InnerShape
import com.theakram.helium.demo.ui.theme.Palette

private val Ripple = ripple()

fun Modifier.demoClickable(label: String? = null, onClick: () -> Unit): Modifier = clickableBase().clickable(
    interactionSource = null,
    indication = Ripple,
    onClickLabel = label,
    role = Role.Button,
    onClick = onClick,
)

fun Modifier.demoSelectable(selected: Boolean, onClick: () -> Unit): Modifier = clickableBase().selectable(
    selected = selected,
    interactionSource = null,
    indication = if (selected) null else Ripple,
    role = Role.Tab,
    onClick = { if (!selected) onClick() },
)

private fun Modifier.clickableBase() = focusOutline().clip(InnerShape).pointerHoverIcon(PointerIcon.Hand)

// Only visible when navigating with the keyboard
private fun Modifier.focusOutline(): Modifier = this then FocusOutlineElement

private data object FocusOutlineElement : ModifierNodeElement<FocusOutlineNode>() {
    override fun create() = FocusOutlineNode()

    override fun update(node: FocusOutlineNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "focusOutline"
    }
}

private class FocusOutlineNode :
    Modifier.Node(),
    FocusEventModifierNode,
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var isFocused = false

    override fun onFocusEvent(focusState: FocusState) {
        if (isFocused == focusState.isFocused) return
        isFocused = focusState.isFocused
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!isFocused || currentValueOf(LocalInputModeManager).inputMode != InputMode.Keyboard) return
        val width = 2.dp.toPx()
        drawRoundRect(
            color = Palette.Accent,
            topLeft = Offset(width / 2, width / 2),
            size = Size(size.width - width, size.height - width),
            cornerRadius = CornerRadius(InnerRadius.toPx() - width / 2),
            style = Stroke(width),
        )
    }
}
