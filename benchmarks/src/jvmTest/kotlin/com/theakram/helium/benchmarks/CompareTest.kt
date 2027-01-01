package com.theakram.helium.benchmarks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CompareTest {
    @Test
    fun comparesMediansAndShowsTheRange() {
        val before = listOf("# full a", "jvm\tparse\ttext\tns\t900", "jvm\tparse\ttext\tns\t1000", "jvm\tparse\ttext\tns\t5000")
        val after = listOf("# full b", "jvm\tparse\ttext\tns\t400", "jvm\tparse\ttext\tns\t600")
        assertEquals(
            """
            Before: # full a
            After: # full b

            target  operation  page  unit  before                after             change
            jvm     parse      text  ns    1,000 (900 to 5,000)  500 (400 to 600)  -50.0%
            """.trimIndent(),
            compare(listOf(before), listOf(after))
        )
    }

    @Test
    fun marksResultsThatOnlyOneFileHas() {
        val table = compare(
            listOf(listOf("# full a", "js\tparse\told\tns\t1")),
            listOf(listOf("# full b", "js\tparse\tnew\tns\t2"))
        )
        assertEquals(
            listOf("js parse old ns 1 (1 to 1) missing", "js parse new ns missing 2 (2 to 2)"),
            table.lines().takeLast(2).map { it.replace(Regex(" +"), " ") }
        )
    }

    @Test
    fun putsSeveralRunsTogetherAndMarksOverlaps() {
        val before = listOf(listOf("# full a", "js\tparse\tp\tns\t10"), listOf("# full a", "js\tparse\tp\tns\t30"))
        val after = listOf(listOf("# full b", "js\tparse\tp\tns\t15"))
        assertEquals(
            "js parse p ns 20 (10 to 30) 15 (15 to 15) -25.0% (overlaps)",
            compare(before, after).lines().last().replace(Regex(" +"), " ")
        )
    }

    @Test
    fun refusesToCompareQuickWithFullResults() {
        assertFailsWith<IllegalArgumentException> { compare(listOf(listOf("# quick a")), listOf(listOf("# full b"))) }
    }
}
