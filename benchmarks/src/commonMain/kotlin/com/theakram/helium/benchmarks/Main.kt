package com.theakram.helium.benchmarks

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.TreeNode
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** Every result is stored here, so that the compiler can't leave out the work that made it. */
@Volatile
internal var sink: Any? = null

/** The bytes this thread has allocated so far, or -1 where that can't be measured. */
internal expect fun allocatedBytes(): Long

fun main(args: Array<String>) {
    when (val operation = args[0]) {
        "pages" -> pages.keys.forEach(::println)
        "parse", "serialize", "parse-serialize" -> measurePage(operation, args[1], quick = args[2] == "quick")
        "first" -> timeFirstUse()
        "first-allocation" -> measureFirstAllocation()
        else -> error("Unknown operation $operation")
    }
}

private fun measurePage(operation: String, name: String, quick: Boolean) {
    val html = pages.getValue(name)()
    // Reading all of the page also makes V8 join the pieces it was built from, which the first parse would do otherwise
    val page = "$name@${html.hashCode().toHexString()}"
    val run: () -> Any? = when (operation) {
        "parse" -> ({ HTMLParser().parse(html) })
        "serialize" -> {
            val document = HTMLParser().parse(html);
            { serialize(document) }
        }
        // Includes work that parsing puts off until a tree is first read, which the other two leave out
        else -> ({ serialize(HTMLParser().parse(html)) })
    }
    val result = if (quick) {
        measure(warmUp = 100.milliseconds, rounds = 3, roundTime = 20.milliseconds, run)
    } else {
        measure(warmUp = 1500.milliseconds, rounds = 5, roundTime = 100.milliseconds, run)
    }
    println("$operation\t$page\tns\t${result.nanoseconds}")
    if (result.bytes >= 0) println("$operation\t$page\tbytes\t${result.bytes}")
}

private fun serialize(document: TreeNode): String {
    val html = document.outerHtml()
    // V8 only joins the pieces of a string when it is read
    check(html[html.length - 1] == '>')
    return html
}

internal class Measurement(val nanoseconds: Long, val bytes: Long)

/** The medians of several rounds, per call of [run]. */
internal fun measure(warmUp: Duration, rounds: Int, roundTime: Duration, run: () -> Any?): Measurement {
    measureRound(warmUp, run)
    val results = List(rounds) { measureRound(roundTime, run) }
    return Measurement(
        nanoseconds = results.map { it.nanoseconds }.sorted()[rounds / 2],
        bytes = results.map { it.bytes }.sorted()[rounds / 2]
    )
}

private fun measureRound(time: Duration, run: () -> Any?): Measurement {
    var count = 0
    val bytesBefore = allocatedBytes()
    val start = TimeSource.Monotonic.markNow()
    var elapsed: Duration
    do {
        sink = run()
        count++
        elapsed = start.elapsedNow()
    } while (elapsed < time)
    val bytes = if (bytesBefore < 0) -1 else (allocatedBytes() - bytesBefore) / count
    return Measurement(elapsed.inWholeNanoseconds / count, bytes)
}

private const val FIRST_PAGE = "<p>x"
private const val FIRST_REFERENCE = "<p>&eacute;"

private fun timeFirstUse() {
    TimeSource.Monotonic.markNow().elapsedNow()
    val start = TimeSource.Monotonic.markNow()
    sink = HTMLParser().parse(FIRST_PAGE)
    val parsed = start.elapsedNow()
    sink = HTMLParser().parse(FIRST_REFERENCE)
    val decoded = start.elapsedNow()
    println("first-parse\t-\tns\t${parsed.inWholeNanoseconds}")
    println("first-reference\t-\tns\t${(decoded - parsed).inWholeNanoseconds}")
}

/** Separate from the times, since reading the counter loads classes that parsing also uses. */
private fun measureFirstAllocation() {
    allocatedBytes()
    val start = allocatedBytes()
    sink = HTMLParser().parse(FIRST_PAGE)
    val parsed = allocatedBytes()
    sink = HTMLParser().parse(FIRST_REFERENCE)
    val decoded = allocatedBytes()
    println("first-parse\t-\tbytes\t${parsed - start}")
    println("first-reference\t-\tbytes\t${decoded - parsed}")
}
