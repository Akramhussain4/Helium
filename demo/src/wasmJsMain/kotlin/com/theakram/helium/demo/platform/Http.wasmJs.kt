@file:OptIn(ExperimentalWasmJsInterop::class)

package com.theakram.helium.demo.platform

import kotlinx.coroutines.await
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsString
import kotlin.js.Promise

actual suspend fun download(url: String): String = fetchText(url).await<JsString>().toString()

actual suspend fun downloadBytes(url: String): ByteArray {
    val bytes = fetchBytes(url).await<JsAny>()
    return ByteArray(lengthOf(bytes)) { byteAt(bytes, it) }
}

private fun fetchText(url: String): Promise<JsString> = js(
    """fetch(url).then((response) => {
        if (!response.ok) throw new Error("HTTP " + response.status);
        return response.text();
    })""",
)

private fun fetchBytes(url: String): Promise<JsAny> = js(
    """fetch(url).then((response) => {
        if (!response.ok) throw new Error("HTTP " + response.status);
        return response.arrayBuffer();
    }).then((buffer) => new Int8Array(buffer))""",
)

private fun lengthOf(bytes: JsAny): Int = js("bytes.length")

private fun byteAt(bytes: JsAny, index: Int): Byte = js("bytes[index]")
