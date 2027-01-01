package com.theakram.helium.benchmarks

private const val PAGE_LENGTH = 60_000

/** Sample pages by name. They are generated here, so they have no other source or license. */
internal val pages: Map<String, () -> String> = mapOf(
    "text" to ::textPage,
    "international" to ::internationalPage,
    "attributes" to ::attributesPage,
    "references" to ::referencesPage,
    "nested" to ::nestedPage,
    "tables" to ::tablesPage,
    "scripts" to ::scriptsPage,
    "foreign" to ::foreignPage,
    "malformed" to ::malformedPage
)

private val englishWords = ("the of and to in is that for it as was with be by on not he his but at are this have from " +
        "which one you were all her she there would their we him been has when who will no more if out so what up said " +
        "about other into than its time only could new them man some these then two first may any like now my such " +
        "make over our even most state after also made many before must through years where much your way down should " +
        "because long each just people those how too little good world still own see men work life being under never")
    .split(" ")

private val internationalWords = ("κόσμος γλώσσα ημέρα θάλασσα привет книга город время 世界 言語 時間 文字 こんにちは " +
        "ありがとう 한국어 시간 사람 שלום עולם مرحبا كتاب élève garçon über straße mañana 😀 👩‍💻").split(" ")

/** kotlin.random.Random may give other numbers in another Kotlin version, which would change the pages. */
private class Numbers {
    private var state = 20270101

    fun next(until: Int): Int {
        state = state * 1103515245 + 12345
        return (state ushr 16) % until
    }
}

private fun Numbers.words(count: Int, from: List<String> = englishWords): String =
    List(count) { from[next(from.size)] }.joinToString(" ")

private fun page(head: String = "", section: StringBuilder.(Numbers) -> Unit): String {
    val numbers = Numbers()
    return buildString {
        append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n<title>Sample</title>\n")
        append(head)
        append("</head>\n<body>\n")
        while (length < PAGE_LENGTH) section(numbers)
        append("</body>\n</html>\n")
    }
}

private fun textPage() = page { numbers ->
    append("<h2>").append(numbers.words(5)).append("</h2>\n")
    repeat(4) {
        append("<p>").append(numbers.words(60)).append(" <em>").append(numbers.words(3)).append("</em> ")
        append(numbers.words(40)).append(".</p>\n")
    }
}

private fun internationalPage() = page { numbers ->
    append("<p>").append(numbers.words(50, internationalWords)).append(" <b>")
    append(numbers.words(2, internationalWords)).append("</b></p>\n")
}

private fun attributesPage() = page { numbers ->
    val id = numbers.next(10_000)
    append("<div id=\"item-$id\" class=\"card card-${numbers.next(9)} is-active\" data-id=\"$id\" ")
    append("data-label='${numbers.words(3)}' style=\"width: ${numbers.next(100)}%; color: #333\" hidden>")
    append("<a href=\"https://example.com/items/$id?sort=name\" title=\"${numbers.words(4)}\" rel=nofollow ")
    append("target=_blank aria-label=\"${numbers.words(2)}\">Item</a>")
    append("<img src=\"/images/$id.png\" alt=\"${numbers.words(3)}\" width=320 height=200 loading=lazy>")
    append("<input type=checkbox name=\"choice-$id\" value=\"$id\" checked disabled></div>\n")
}

private val references = listOf(
    "&amp;", "&lt;", "&gt;", "&quot;", "&nbsp;", "&copy;", "&eacute;", "&mdash;", "&hellip;", "&rarr;", "&notin;",
    "&CounterClockwiseContourIntegral;", "&NotEqualTilde;", "&#233;", "&#8364;", "&#x1F600;", "&#xe9;"
)

private fun referencesPage() = page { numbers ->
    append("<p title=\"").append(numbers.words(2)).append(" &amp; ").append(numbers.words(2)).append(" &quot;\">")
    repeat(20) {
        append(numbers.words(1)).append(' ').append(references[numbers.next(references.size)]).append(' ')
    }
    append("</p>\n")
}

private fun nestedPage() = page { numbers ->
    val depth = 60
    repeat(depth) { append("<div><section><ul><li>") }
    append("<b><i><span>").append(numbers.words(5)).append("</span></i></b>")
    repeat(depth) { append("</li></ul></section></div>\n") }
}

private fun tablesPage() = page { numbers ->
    append("<table>\n<caption>").append(numbers.words(3)).append("</caption>\n<colgroup><col><col span=2></colgroup>\n")
    append("<thead>\n<tr><th>Name</th><th>Count</th><th>Note</th></tr>\n</thead>\n<tbody>\n")
    repeat(10) {
        append("<tr><td>").append(numbers.words(1)).append("</td><td>").append(numbers.next(1000))
        append("</td><td>").append(numbers.words(3)).append("</td></tr>\n")
    }
    // The end tags of cells and rows are optional
    repeat(10) {
        append("<tr><td>").append(numbers.words(1)).append("<td>").append(numbers.next(1000))
        append("<td>").append(numbers.words(3)).append('\n')
    }
    append("</tbody>\n</table>\n")
}

private fun scriptsPage() = page(
    head = "<style>\nbody > p { margin: 0 }\na::before { content: \"<\" }\n</style>\n"
) { numbers ->
    val name = "value${numbers.next(1000)}"
    append("<script>\nfunction $name(a, b) {\n")
    repeat(10) {
        append("  if (a < ${numbers.next(100)} && b > ${numbers.next(100)}) { a += \"<b>${numbers.words(2)}<\\/b>\"; }\n")
    }
    append("  return a;\n}\n</script>\n<script type=\"application/json\">{\"$name\": \"${numbers.words(8)}\"}</script>\n")
    append("<style>\n.$name > a { width: ${numbers.next(100)}px }\n</style>\n<p>").append(numbers.words(5)).append("</p>\n")
}

/** SVG, MathML, templates and selects, with CRLF line endings. */
private fun foreignPage() = page { numbers ->
    append("<svg viewBox=\"0 0 24 24\" xmlns:xlink=\"http://www.w3.org/1999/xlink\">\r\n<title>${numbers.words(2)}</title>\r\n")
    append("<linearGradient id=g gradientUnits=userSpaceOnUse><stop offset=0 /></linearGradient>\r\n")
    repeat(3) { append("<path d=\"M${numbers.next(24)} ${numbers.next(24)}h${numbers.next(24)}z\" fill=\"url(#g)\"/>\r\n") }
    append("<foreignObject><p>${numbers.words(4)}</p></foreignObject></svg>\r\n")
    append("<math><mrow><mi>x</mi><mo>+</mo><mn>${numbers.next(100)}</mn></mrow></math>\r\n")
    append("<template><tr><td>${numbers.words(3)}</td></tr></template>\r\n")
    append("<form><select name=a><option>${numbers.words(1)}<option selected>${numbers.words(1)}</select></form>\r\n")
}

private fun malformedPage() = page { numbers ->
    append("<p><b>${numbers.words(3)}<i>${numbers.words(3)}</b>${numbers.words(3)}</i>\n")
    append("<div class=a class=b id=\"x\"title=y>&copy ${numbers.words(2)} &unknown; </span></div>\n")
    append("<table><tr>${numbers.words(3)}<td>${numbers.words(2)}</table>\n")
    append("<a href=#1>${numbers.words(2)}<a href=#2>${numbers.words(2)}</a></br><!-- a --!>\n")
}
