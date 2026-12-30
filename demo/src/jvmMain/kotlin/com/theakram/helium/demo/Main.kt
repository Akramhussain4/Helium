package com.theakram.helium.demo

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.theakram.helium.demo.state.DemoState
import com.theakram.helium.demo.state.FIRST_ARTICLE
import com.theakram.helium.demo.ui.App
import kotlinx.coroutines.MainScope

fun main() {
    val state = DemoState(MainScope())
    state.start(FIRST_ARTICLE)
    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(width = 1280.dp, height = 860.dp),
            title = "Try Helium",
        ) {
            App(state)
        }
    }
}
