package com.theakram.helium.demo.data

import androidx.compose.ui.graphics.ImageBitmap
import com.theakram.helium.demo.platform.downloadBytes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

class ImageLoader(
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val download: suspend (url: String) -> ByteArray = ::downloadBytes,
) {
    private val images = LinkedHashMap<String, ImageBitmap>()

    fun cached(url: String): ImageBitmap? = images[url]

    suspend fun load(url: String): ImageBitmap? = cached(url) ?: try {
        val bytes = download(url)
        withContext(dispatcher) { bytes.decodeToImageBitmap() }.also { keep(url, it) }
    } catch (_: Throwable) {
        currentCoroutineContext().ensureActive()
        null
    }

    private fun keep(url: String, image: ImageBitmap) {
        if (images.size >= MAX_IMAGES) images.remove(images.keys.first())
        images[url] = image
    }
}

private const val MAX_IMAGES = 100
