package com.theakram.helium.demo.ui.source

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import com.theakram.helium.demo.html.Problem

internal class SourceEditorState(val text: TextFieldState, val scroll: ScrollState) {
    val focus = FocusRequester()

    var layout by mutableStateOf<TextLayoutResult?>(null)

    suspend fun show(problem: Problem, inputModes: InputModeManager) {
        text.edit { selection = TextRange(minOf(problem.start, length), minOf(problem.end, length)) }
        // Otherwise the field thinks it was touched and shows selection handles
        inputModes.requestInputMode(InputMode.Keyboard)
        focus.requestFocus()
        val layout = layout ?: return
        val line = layout.getLineForOffset(problem.start.coerceAtMost(layout.layoutInput.text.length))
        scroll.animateScrollTo((layout.getLineTop(line) - SPACE_ABOVE).toInt())
    }
}

private const val SPACE_ABOVE = 60
