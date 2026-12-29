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

package com.theakram.helium

import com.theakram.helium.tree.NodeType
import com.theakram.helium.tree.TreeNode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class InputMemoryTest {

    /** The first text, comment or attribute value in the tree. */
    private fun firstString(node: TreeNode): String? =
        if (node.type == NodeType.TEXT || node.type == NodeType.COMMENT) node.data
        else node.attributes.firstOrNull()?.value ?: node.children.firstNotNullOfOrNull(::firstString)

    /** The size of the heap in MB after a garbage collection. */
    private fun heapSize(): Double = js(
        """(function () {
            require('v8').setFlagsFromString('--expose-gc');
            var gc = require('vm').runInNewContext('gc');
            gc();
            gc();
            return process.memoryUsage().heapUsed / 1048576;
        })()"""
    ) as Double

    @Test
    fun `strings kept from a tree do not keep its input`() {
        // V8 can make a part of a string a view of all of it
        for ((start, end) in listOf(
            "<p>" to "</p>", "<title>" to "</title>", "<pre>\n" to "</pre>", "<script>" to "</script>",
            "<table>\n" to "</table>", "<!--" to "-->", "<a href='" to "'></a>", "<a href=" to "></a>"
        )) {
            val before = heapSize()
            val kept = List(20) { index ->
                firstString(HTMLParser().parse("${start}string_${index}_of_the_input$end<br>" + "x".repeat(1_000_000)))
            }
            val growth = heapSize() - before
            assertTrue(growth < 10, "20 strings after $start keep $growth MB")
            // Only now, since comparing a string can make V8 copy it
            assertEquals(List(20) { "string_${it}_of_the_input" }, kept.map { it?.trim() })
        }
    }
}
