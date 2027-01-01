package com.theakram.helium.benchmarks

import java.io.File
import java.util.Locale

fun main(args: Array<String>) {
    println(compare(File(args[0]).readLines(), File(args[1]).readLines()))
}

/** A table of the medians in two result files, with the lowest and highest value of each. */
internal fun compare(before: List<String>, after: List<String>): String {
    val old = readResults(before)
    val new = readResults(after)
    val rows = (old.keys + new.keys).map { key ->
        val oldValues = old[key]
        val newValues = new[key]
        val change = if (oldValues == null || newValues == null) "" else {
            String.format(Locale.ROOT, "%+.1f%%", (median(newValues) / median(oldValues) - 1) * 100)
        }
        key.split("\t") + listOf(describe(oldValues), describe(newValues), change)
    }
    val table = listOf(listOf("target", "operation", "page", "unit", "before", "after", "change")) + rows
    val widths = table[0].indices.map { column -> table.maxOf { it[column].length } }
    val titles = listOf("Before: ${before.first()}", "After: ${after.first()}", "")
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
