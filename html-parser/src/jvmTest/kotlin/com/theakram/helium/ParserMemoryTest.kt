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

import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

internal class ParserMemoryTest {

    @Test
    fun `a parser with limits does not keep the trees it has parsed`() {
        val parser = HTMLParser(ParserLimits(maxDepth = 100))
        val deep = "<!doctype html>" + "<div>".repeat(80) + "<br>"
        val tree = WeakReference(parser.parse(deep))
        assertSame(tree.get(), parser.document)
        parser.parse("")
        assertCollected(tree)
    }

    private fun assertCollected(reference: WeakReference<*>) {
        // Asking for a garbage collection doesn't guarantee that it has happened yet
        repeat(100) {
            System.gc()
            if (reference.get() == null) return
            Thread.sleep(20)
        }
        assertNull(reference.get())
    }
}
