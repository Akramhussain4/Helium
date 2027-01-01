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
package com.theakram.helium.tree

/** A list that reads [list] each time, so that it reflects changes, and that can't be cast to one that changes it. */
internal abstract class ReadOnlyView<E> : AbstractList<E>(), RandomAccess {
    protected abstract val list: List<E>

    override val size: Int
        get() = list.size

    override fun get(index: Int): E = list[index]

    // The list's own iterators, which on some platforms fail if a list that isn't empty changes meanwhile
    override fun iterator(): Iterator<E> = listIterator(0)

    override fun listIterator(): ListIterator<E> = listIterator(0)

    override fun listIterator(index: Int): ListIterator<E> = ReadOnlyIterator(list.listIterator(index))

    override fun subList(fromIndex: Int, toIndex: Int): List<E> = SubListView(list.subList(fromIndex, toIndex))

    private class SubListView<E>(override val list: List<E>) : ReadOnlyView<E>()

    private class ReadOnlyIterator<E>(iterator: ListIterator<E>) : ListIterator<E> by iterator
}
