package com.theakram.helium.benchmarks

import kotlin.test.Test
import kotlin.test.assertEquals

class CompareTest {
    @Test
    fun comparesMediansAndShowsTheRange() {
        val before = listOf("# Helium a", "jvm\tparse\ttext\tns\t900", "jvm\tparse\ttext\tns\t1000", "jvm\tparse\ttext\tns\t5000")
        val after = listOf("# Helium b", "jvm\tparse\ttext\tns\t400", "jvm\tparse\ttext\tns\t600")
        assertEquals(
            """
            Before: # Helium a
            After: # Helium b

            target  operation  page  unit  before                after             change
            jvm     parse      text  ns    1,000 (900 to 5,000)  500 (400 to 600)  -50.0%
            """.trimIndent(),
            compare(before, after)
        )
    }

    @Test
    fun marksResultsThatOnlyOneFileHas() {
        val table = compare(listOf("# a", "js\tparse\told\tns\t1"), listOf("# b", "js\tparse\tnew\tns\t2"))
        assertEquals(
            listOf("js parse old ns 1 (1 to 1) missing", "js parse new ns missing 2 (2 to 2)"),
            table.lines().takeLast(2).map { it.replace(Regex(" +"), " ") }
        )
    }
}
