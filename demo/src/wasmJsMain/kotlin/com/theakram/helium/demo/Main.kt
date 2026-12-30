@file:OptIn(ExperimentalWasmJsInterop::class)

package com.theakram.helium.demo

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.theakram.helium.demo.data.decodeTitle
import com.theakram.helium.demo.data.encodeTitle
import com.theakram.helium.demo.resources.Inter_Italic
import com.theakram.helium.demo.resources.Inter_Regular
import com.theakram.helium.demo.resources.Inter_SemiBold
import com.theakram.helium.demo.resources.Inter_SemiBoldItalic
import com.theakram.helium.demo.resources.JetBrainsMono_Regular
import com.theakram.helium.demo.resources.Res
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.state.FIRST_ARTICLE
import com.theakram.helium.demo.ui.App
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.time.Duration.Companion.seconds

private val fonts = listOf(
    Res.font.Inter_Regular,
    Res.font.Inter_Italic,
    Res.font.Inter_SemiBold,
    Res.font.Inter_SemiBoldItalic,
    Res.font.JetBrainsMono_Regular,
)

@OptIn(ExperimentalComposeUiApi::class, ExperimentalResourceApi::class)
fun main() {
    val state = DemoState(MainScope(), onVisit = { pushHash(encodeTitle(it)) })
    fun openAddress() = state.start(decodeTitle(hash()).ifEmpty { FIRST_ARTICLE })
    openAddress()
    listenForAddress(::openAddress)
    ComposeViewport("app") {
        // Wait for the fonts, otherwise the text flashes in a fallback font
        val loadedFonts = fonts.map { preloadFont(it).value }
        val hasWaited by produceState(false) {
            delay(10.seconds)
            value = true
        }
        if (hasWaited || loadedFonts.all { it != null }) {
            App(state)
            SideEffect(Unit) { hideLoading() }
            val title = if (state.isStarting) "" else state.visit.page.title
            LaunchedEffect(title) { setTabTitle(if (title.isEmpty()) "Try Helium" else "$title – Try Helium") }
        }
    }
}

private fun hideLoading(): Unit = js("document.getElementById('loading').remove()")

private fun setTabTitle(title: String): Unit = js("document.title = title")

private fun hash(): String = js("location.hash.slice(1)")

private fun pushHash(hash: String): Unit = js("history.pushState(null, '', '#' + hash)")

private fun listenForAddress(onChange: () -> Unit): Unit =
    js("window.addEventListener('popstate', () => onChange())")
