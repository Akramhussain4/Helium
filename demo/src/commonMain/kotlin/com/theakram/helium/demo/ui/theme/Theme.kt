package com.theakram.helium.demo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember

private val DemoColors = lightColorScheme(
    primary = Palette.Accent,
    onPrimary = Palette.Background,
    background = Palette.Background,
    onBackground = Palette.Text,
    surface = Palette.Background,
    onSurface = Palette.Text,
)

@Composable
fun DemoTheme(content: @Composable () -> Unit) {
    val sans = sansFamily()
    val mono = monoFamily()
    val typography = remember(sans) { Typography(bodyLarge = textStyle(sans), labelLarge = textStyle(sans)) }
    val code = remember(mono) { codeStyle(mono) }
    MaterialTheme(colorScheme = DemoColors, typography = typography) {
        CompositionLocalProvider(LocalCodeStyle provides code, content = content)
    }
}
