package com.theakram.helium.demo.platform

import kotlinx.coroutines.future.await
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

private val client: HttpClient by lazy {
    HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
}

actual suspend fun download(url: String): String = downloadBytes(url).decodeToString()

actual suspend fun downloadBytes(url: String): ByteArray {
    // Wikipedia rejects requests without a User-Agent
    val request = HttpRequest.newBuilder(URI(url)).header("User-Agent", "HeliumDemo/1.0").build()
    val response = client.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).await()
    check(response.statusCode() == 200) { "HTTP ${response.statusCode()}" }
    return response.body()
}
