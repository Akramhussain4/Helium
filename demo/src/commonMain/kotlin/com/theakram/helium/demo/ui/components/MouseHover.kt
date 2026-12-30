package com.theakram.helium.demo.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput

fun Modifier.onMouseHover(key: Any?, onMove: (Offset) -> Unit, onExit: () -> Unit): Modifier = pointerInput(key) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.first()
            if (change.type != PointerType.Mouse) continue
            when (event.type) {
                PointerEventType.Enter, PointerEventType.Move -> onMove(change.position)
                PointerEventType.Exit -> onExit()
            }
        }
    }
}
