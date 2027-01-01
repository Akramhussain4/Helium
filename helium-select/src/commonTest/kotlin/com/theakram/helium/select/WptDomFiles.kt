/*
 * MIT License
 *
 * Copyright (c) 2023-2026 Mohammed Akram Hussain
 * Website: https://theakram.com
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.theakram.helium.select

import com.theakram.helium.HTMLParser
import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlin.test.assertEquals
import kotlin.test.fail

/** The text of a file copied from web-platform-tests' dom/nodes directory. */
internal fun readWptDomFile(name: String): String =
    SystemFileSystem.source(Path(TEST_RESOURCES_DIR, "wpt/dom/nodes/$name")).buffered().use { it.readString() }

internal val namesOfRunCases = mutableSetOf<String>()

internal class WptCases {
    private val failures = mutableListOf<String>()
    private var count = 0

    /** Runs an official subtest. Its failure is reported with the others when all have run. */
    fun case(name: String, test: () -> Unit) {
        count++
        namesOfRunCases += name
        val reason = wptDifferences[name]
        try {
            test()
            if (reason != null) failures += "$name\n    passes, but is listed as a difference"
        } catch (e: Throwable) {
            // assertFailsWith() gives its error a cause if the test threw another exception than the expected one
            val isFailedAssertion = e is AssertionError && e.cause == null
            if (reason == null || !isFailedAssertion) failures += "$name\n    $e"
        }
    }

    fun finish(expectedCount: Int) {
        if (failures.isNotEmpty()) fail("${failures.size} of $count cases failed:\n${failures.joinToString("\n")}")
        assertEquals(expectedCount, count, "Number of cases")
    }
}

internal fun runCases(expectedCount: Int, cases: WptCases.() -> Unit) {
    WptCases().apply(cases).finish(expectedCount)
}

/** Does what setting innerHTML does. */
internal fun TreeNode.setInnerHtml(html: String) {
    children.toList().forEach { removeChild(it) }
    appendChild(HTMLParser().parseFragment(html, this))
}

/** Does what cloneNode(true) does, for elements, text and comments. */
internal fun TreeNode.deepCopy(): TreeNode {
    val copy = when (type) {
        NodeType.ELEMENT -> TreeNode.createElement(localName!!, namespace, prefix, attributes.toList())
        NodeType.TEXT -> TreeNode.createText(data.orEmpty())
        NodeType.COMMENT -> TreeNode.createComment(data.orEmpty())
        else -> error("Can't copy $this")
    }
    children.forEach { copy.appendChild(it.deepCopy()) }
    return copy
}
