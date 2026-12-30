package com.theakram.helium.demo.ui.source

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.ParsedPage
import com.theakram.helium.demo.state.Visit
import com.theakram.helium.demo.ui.components.LinkButton
import com.theakram.helium.demo.ui.components.Panel
import kotlinx.coroutines.launch

@Composable
fun SourcePanel(
    visit: Visit,
    onEdit: () -> Unit,
    onStartOver: () -> Unit,
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val inputModes = LocalInputModeManager.current
    val editor = remember(visit) { SourceEditorState(visit.editor, visit.editorScroll) }
    val currentOnEdit by rememberUpdatedState(onEdit)
    LaunchedEffect(visit) {
        snapshotFlow { visit.editor.text }.collect { currentOnEdit() }
    }
    val page = visit.page
    Panel(
        title = title,
        details = {
            ProblemList(
                problems = page.problems,
                onClick = if (page.isEditable) {
                    { problem -> scope.launch { editor.show(problem, inputModes) } }
                } else {
                    null
                },
            )
        },
        detailsHeight = if (page.problems.isEmpty()) 36.dp else 148.dp,
        modifier = modifier,
        summary = page.summary(),
        actions = {
            if (visit.sample != null && !page.isEditable) LinkButton("Start over", onStartOver)
        },
    ) {
        if (page.isEditable) {
            SourceEditor(editor, page, Modifier.weight(1f))
        } else {
            SourceText(page.html, Modifier.weight(1f))
        }
    }
}

private fun ParsedPage.summary(): String = when {
    !isEditable -> "Too long to edit here"
    problems.isEmpty() -> ""
    problems.size == 1 -> "1 mistake"
    else -> "${problems.size} mistakes"
}
