package com.theakram.helium.demo.ui.search

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchStateTest {
    private val requests = mutableListOf<String>()
    private val state = SearchState()

    private fun search(vararg texts: String, suggest: suspend (String) -> List<String>) = runBlocking {
        val job = launch {
            state.loadSuggestions {
                requests += it
                suggest(it)
            }
        }
        for (text in texts) {
            state.input.setTextAndPlaceCursorAtEnd(text)
            Snapshot.sendApplyNotifications()
            delay(20)
        }
        delay(300)
        job.cancel()
    }

    @Test
    fun waitsForAPauseInTheTyping() {
        search("c", "ca", "cat ") { listOf("Cat", "Category") }
        assertEquals(listOf("cat"), requests)
        assertEquals(listOf("Cat", "Category"), state.suggestions)
    }

    @Test
    fun prefersTheChosenSuggestion() {
        search("cat") { listOf("Category", "Cat") }
        assertEquals("Cat", state.result)
        assertTrue(state.move(1))
        assertEquals("Category", state.result)
        assertTrue(state.move(-5))
        assertEquals("Cat", state.result)
    }

    @Test
    fun worksWithoutSuggestions() {
        search("cat") { error("offline") }
        assertFalse(state.move(1))
        assertEquals("cat", state.result)
        state.clear()
        assertEquals("", state.result)
    }
}
