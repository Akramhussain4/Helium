package com.theakram.helium.demo.data

import com.theakram.helium.HTMLParser
import com.theakram.helium.demo.platform.download

class Wikipedia(private val load: suspend (url: String) -> String = ::download) {
    suspend fun article(title: String): String =
        load("https://en.wikipedia.org/api/rest_v1/page/html/${encodeTitle(title)}")

    suspend fun suggestions(text: String): List<String> =
        ask("action=opensearch&limit=7&search=${encodeTitle(text)}")
            .filter { it.name == "text" }
            .mapNotNull { it.textContent }

    suspend fun random(): String =
        ask("action=query&list=random&rnnamespace=0&rnlimit=1").firstNotNullOf { it.getAttribute("title") }

    // format=xml so we can parse it with Helium
    private suspend fun ask(query: String) =
        HTMLParser().parse(load("https://en.wikipedia.org/w/api.php?format=xml&origin=*&$query")).descendants().toList()

    companion object {
        private const val ARTICLES = "https://en.wikipedia.org/wiki/"

        // Not articles, open these in the browser
        private val NAMESPACES = setOf(
            "file", "help", "category", "special", "wikipedia", "template", "portal", "user", "talk", "draft", "module",
            "mediawiki", "media",
        )

        fun urlOf(title: String): String = ARTICLES + encodeTitle(title)

        fun articleAt(url: String): Pair<String, String?>? {
            if (!url.startsWith(ARTICLES) || '?' in url) return null
            val title = decodeTitle(url.removePrefix(ARTICLES).substringBefore('#'))
            if (title.isEmpty() || title.substringBefore(':', "").lowercase() in NAMESPACES) return null
            return title to url.substringAfter('#', "").ifEmpty { null }?.let(::decodeTitle)
        }
    }
}

private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_.~()!*,:@"

fun encodeTitle(title: String): String = buildString {
    for (byte in title.trim().replace(' ', '_').encodeToByteArray()) {
        val char = byte.toInt().toChar()
        if (byte >= 0 && char in UNRESERVED) {
            append(char)
        } else {
            append('%').append((byte.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }
}

fun decodeTitle(encoded: String): String {
    val bytes = mutableListOf<Byte>()
    var index = 0
    val source = encoded.encodeToByteArray()
    while (index < source.size) {
        val code = if (source[index] == '%'.code.toByte() && index + 2 < source.size) {
            source.decodeToString(index + 1, index + 3).toIntOrNull(16)
        } else {
            null
        }
        bytes += code?.toByte() ?: source[index]
        index += if (code == null) 1 else 3
    }
    return bytes.toByteArray().decodeToString().replace('_', ' ')
}
