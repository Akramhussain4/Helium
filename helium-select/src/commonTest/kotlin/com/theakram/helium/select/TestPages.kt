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
import com.theakram.helium.tree.TreeNode
import kotlin.test.assertEquals

internal fun parsePage(html: String): TreeNode = HTMLParser().parse(html)

internal fun TreeNode.byId(id: String): TreeNode = getElementById(id) ?: error("No element with ID $id")

internal val TreeNode.id: String
    get() = getAttribute("id").orEmpty()

internal fun List<TreeNode>.ids(): List<String> = map { it.id }

internal val TreeNode.documentElement: TreeNode
    get() = childElements.first()

/** Checks the IDs of everything [selector] matches, separated by spaces and in tree order. */
internal fun TreeNode.assertSelects(selector: String, ids: String) {
    assertEquals(ids, querySelectorAll(selector).ids().joinToString(" "), selector)
}
