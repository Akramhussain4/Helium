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

package com.theakram.helium.treebuilder

import com.theakram.helium.tree.Namespaces
import com.theakram.helium.tree.TreeNode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Compares where the stack of open elements says the last element of each kind is with going through the stack. */
internal class StackOfOpenElementsTest {

    private val names = listOf(
        Namespaces.HTML to "div", Namespaces.HTML to "p", Namespaces.HTML to "li", Namespaces.HTML to "table",
        Namespaces.HTML to "b", Namespaces.HTML to "a", Namespaces.HTML to "form", Namespaces.HTML to "x",
        Namespaces.SVG to "g", Namespaces.SVG to "title", Namespaces.SVG to "foreignObject", Namespaces.MATHML to "mi",
        Namespaces.MATHML to "title", null to "x"
    )

    private fun randomElement(random: Random): TreeNode =
        names[random.nextInt(names.size)].let { (namespace, name) -> TreeNode.createElement(name, namespace) }

    private fun assertRanksMatch(stack: StackOfOpenElements, removed: TreeNode?) {
        val elements = stack.asList()
        val ranks = stack.ranks
        fun isHtml(element: TreeNode) = element.namespace == Namespaces.HTML

        for ((namespace, name) in names) {
            val index = elements.indexOfLast { it.localName == name && isHtml(it) == (namespace == Namespaces.HTML) }
            if (namespace == Namespaces.HTML) {
                assertEquals(index, stack.indexOfRank(ranks.lastHtml(name)))
                assertEquals(elements.count { it.localName == name && isHtml(it) }, ranks.countOfHtml(name))
            } else {
                assertEquals(index, stack.indexOfRank(ranks.lastForeign(name)))
                if (index != -1) {
                    val foreignCount = elements.drop(index).count { !isHtml(it) }
                    assertEquals(foreignCount, ranks.countOfForeignFrom(stack.rankAt(index)))
                }
            }
        }

        val isSpecial = TreeConstructionConstants::isSpecialElement
        assertEquals(elements.indexOfLast(isSpecial), stack.indexOfRank(ranks.lastSpecial()))
        assertEquals(
            elements.indexOfLast { isSpecial(it) && !(isHtml(it) && it.localName in setOf("address", "div", "p")) },
            stack.indexOfRank(ranks.lastSpecialExceptAddressDivOrP())
        )
        assertEquals(
            elements.indexOfLast { isSpecial(it) && !isHtml(it) },
            stack.indexOfRank(ranks.lastForeignSpecial())
        )

        elements.forEachIndexed { index, element -> assertEquals(index, stack.indexOf(element)) }
        if (removed != null) assertEquals(-1, stack.indexOf(removed))
    }

    @Test
    fun `the last element of each kind is found after any changes to the stack`() {
        val random = Random(1)
        repeat(300) { round ->
            val stack = StackOfOpenElements()
            // Every tenth stack is about as deep as where it starts to find elements in a map
            if (round % 10 == 9) repeat(OpenElementRanks.FIRST_RANK_LOOKED_UP) { stack.push(randomElement(random)) }
            repeat(60) {
                var removed: TreeNode? = null
                val index = if (stack.isEmpty()) -1 else random.nextInt(stack.size)
                when (if (index == -1) 0 else random.nextInt(10)) {
                    in 0..4 -> stack.push(randomElement(random))
                    5 -> removed = stack.pop()
                    6 -> removed = stack[index].also { stack.removeAt(index) }
                    7 -> removed = stack[index].also { stack.remove(it) }
                    8 -> removed = stack[index].also { stack.replaceAt(index, randomElement(random)) }
                    else -> {
                        val belowIndex = random.nextInt(index, stack.size)
                        val expected = stack.asList().toMutableList()
                        val element = randomElement(random)
                        removed = expected[index]
                        expected.add(belowIndex + 1, element)
                        expected.removeAt(index)
                        stack.removeAtAndInsertBelow(index, belowIndex, element)
                        assertEquals<List<TreeNode>>(expected, stack.asList())
                    }
                }
                assertRanksMatch(stack, removed)
            }
        }
    }
}
