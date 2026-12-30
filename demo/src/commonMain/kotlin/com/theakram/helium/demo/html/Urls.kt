package com.theakram.helium.demo.html

internal fun resolveUrl(base: String?, href: String): String? {
    val url = href.filterNot { it == '\n' || it == '\r' || it == '\t' }.trim()
    val scheme = SCHEME.find(url)?.groupValues?.get(1)?.lowercase()
    if (scheme != null) return url.takeIf { scheme in FOLLOWED_SCHEMES }
    if (url.startsWith("//")) return "https:$url"
    if (url.isEmpty() || base == null) return null

    val absoluteBase = if (base.startsWith("//")) "https:$base" else base
    val origin = ORIGIN.find(absoluteBase)?.value ?: return null
    if (url.startsWith("/")) return origin + url
    val page = absoluteBase.substringBefore('?').substringBefore('#')
    if (url.startsWith("?")) return page + url
    val folder = page.removePrefix(origin).substringBeforeLast('/', "")
    return "$origin$folder/${url.removePrefix("./")}"
}

private val FOLLOWED_SCHEMES = setOf("http", "https", "mailto", "tel")
private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
private val ORIGIN = Regex("^https?://[^/?#]+")
