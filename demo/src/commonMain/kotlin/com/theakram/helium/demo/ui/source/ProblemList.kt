package com.theakram.helium.demo.ui.source

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.Problem
import com.theakram.helium.demo.ui.components.PanelHint
import com.theakram.helium.demo.ui.components.demoClickable
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun ProblemList(problems: List<Problem>, onClick: ((Problem) -> Unit)?, modifier: Modifier = Modifier) {
    if (problems.isEmpty()) {
        PanelHint("No mistakes in this HTML", modifier)
        return
    }
    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(6.dp)) {
        items(problems) { problem ->
            val click = if (onClick == null) {
                Modifier
            } else {
                Modifier.demoClickable(label = "Show it in the HTML", onClick = { onClick(problem) })
            }
            Row(click.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("Line ${problem.line}", Modifier.width(72.dp), color = Palette.Error)
                Text(problem.description)
            }
        }
    }
}
