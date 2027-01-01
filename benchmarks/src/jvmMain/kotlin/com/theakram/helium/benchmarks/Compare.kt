package com.theakram.helium.benchmarks

import java.io.File
import java.util.Locale

fun main(args: Array<String>) {
    val (before, after) = args.map { files -> files.split(File.pathSeparator).map { File(it).readLines() } }
    println(compare(before, after))
}

/** A table of the medians of two groups of result files, with the lowest and highest value of each. */
internal fun compare(before: List<List<String>>, after: List<List<String>>): String {
    val runs = (before + after).map { it.first() }
    require(runs.map { it.split(" ")[1] }.distinct().size == 1) { "Quick and full results can't be compared: $runs" }
    val old = readResults(before.flatten())
    val new = readResults(after.flatten())
    val rows = (old.keys + new.keys).map { key ->
        val oldValues = old[key]
        val newValues = new[key]
        val change = if (oldValues == null || newValues == null) "" else {
            val overlap = oldValues.min() <= newValues.max() && newValues.min() <= oldValues.max()
            String.format(Locale.ROOT, "%+.1f%%", (median(newValues) / median(oldValues) - 1) * 100) +
                    if (overlap) " (overlaps)" else ""
        }
        key.split("\t") + listOf(describe(oldValues), describe(newValues), change)
    }
    val table = listOf(listOf("target", "operation", "page", "unit", "before", "after", "change")) + rows
    val widths = table[0].indices.map { column -> table.maxOf { it[column].length } }
    val titles = listOf("Before: ${before.joinToString { it.first() }}", "After: ${after.joinToString { it.first() }}", "")
    return (titles + table.map { row ->
        row.mapIndexed { column, text -> text.padEnd(widths[column]) }.joinToString("  ").trimEnd()
    }).joinToString("\n")
}

/** The values for each target, operation, page and unit. */
private fun readResults(lines: List<String>): Map<String, List<Double>> =
    lines.filter { it.isNotBlank() && !it.startsWith("#") }
        .groupBy({ it.substringBeforeLast("\t") }, { it.substringAfterLast("\t").toDouble() })

private fun median(values: List<Double>): Double {
    val sorted = values.sorted()
    return (sorted[(sorted.size - 1) / 2] + sorted[sorted.size / 2]) / 2
}

private fun describe(values: List<Double>?): String =
    if (values == null) "missing" else {
        String.format(Locale.ROOT, "%,.0f (%,.0f to %,.0f)", median(values), values.min(), values.max())
    }
