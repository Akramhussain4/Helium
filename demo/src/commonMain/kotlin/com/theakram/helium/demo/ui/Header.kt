package com.theakram.helium.demo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theakram.helium.demo.ui.components.BorderedButton
import com.theakram.helium.demo.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

const val DEPENDENCY = "implementation(\"com.theakram:helium:0.2.0\")"
private const val REPOSITORY = "https://github.com/Akramhussain4/Helium"

@Composable
internal fun Header(isWide: Boolean, onCopy: suspend (String) -> Boolean, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (isWide) 20.dp else 10.dp, bottom = if (isWide) 20.dp else 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Title(isWide, Modifier.weight(1f))
        if (isWide) CopyButton("Copy Gradle dependency", DEPENDENCY, onCopy)
        BorderedButton("GitHub", onClick = { uriHandler.openUri(REPOSITORY) })
    }
}

@Composable
private fun Title(isWide: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (isWide) 4.dp else 0.dp)) {
        Text(
            text = "Try Helium",
            modifier = Modifier.semantics { heading() },
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (isWide) {
                "A tiny browser in Kotlin. Helium parses the page and Compose draws it, without a web view."
            } else {
                "A tiny browser in Kotlin"
            },
            color = Palette.Muted,
        )
    }
}

@Composable
private fun CopyButton(title: String, text: String, onCopy: suspend (String) -> Boolean) {
    val scope = rememberCoroutineScope()
    var copies by remember { mutableIntStateOf(0) }
    var isCopied by remember { mutableStateOf(false) }
    LaunchedEffect(copies) {
        if (copies == 0) return@LaunchedEffect
        isCopied = true
        delay(1.5.seconds)
        isCopied = false
    }
    BorderedButton(
        title = if (isCopied) "Copied" else title,
        onClick = { scope.launch { if (onCopy(text)) copies++ } },
    )
}
