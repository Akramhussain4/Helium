@file:OptIn(ExperimentalWasmJsInterop::class)

package com.theakram.helium.demo.platform

import kotlinx.coroutines.await
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.Promise

actual suspend fun writeClipboard(text: String) {
    writeText(text).await<JsAny?>()
}

private fun writeText(text: String): Promise<JsAny?> = js("navigator.clipboard.writeText(text)")
