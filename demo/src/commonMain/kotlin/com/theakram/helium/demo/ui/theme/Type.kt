package com.theakram.helium.demo.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.theakram.helium.demo.resources.Inter_Italic
import com.theakram.helium.demo.resources.Inter_Regular
import com.theakram.helium.demo.resources.Inter_SemiBold
import com.theakram.helium.demo.resources.Inter_SemiBoldItalic
import com.theakram.helium.demo.resources.JetBrainsMono_Regular
import com.theakram.helium.demo.resources.Res
import org.jetbrains.compose.resources.Font

val LocalCodeStyle = staticCompositionLocalOf { codeStyle(FontFamily.Monospace) }

// There are no system fonts on the web

@Composable
internal fun sansFamily(): FontFamily {
    val regular = Font(Res.font.Inter_Regular)
    val italic = Font(Res.font.Inter_Italic, style = FontStyle.Italic)
    val semiBold = Font(Res.font.Inter_SemiBold, FontWeight.SemiBold)
    val semiBoldItalic = Font(Res.font.Inter_SemiBoldItalic, FontWeight.SemiBold, FontStyle.Italic)
    return remember(regular, italic, semiBold, semiBoldItalic) {
        FontFamily(regular, italic, semiBold, semiBoldItalic)
    }
}

@Composable
internal fun monoFamily(): FontFamily {
    val regular = Font(Res.font.JetBrainsMono_Regular)
    return remember(regular) { FontFamily(regular) }
}

internal fun textStyle(family: FontFamily) = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp)

internal fun codeStyle(family: FontFamily) = TextStyle(
    color = Palette.Text,
    fontFamily = family,
    fontSize = 13.sp,
    lineHeight = 21.sp,
    fontFeatureSettings = "liga 0, calt 0", // no ligatures
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)
