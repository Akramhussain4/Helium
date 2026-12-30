package com.theakram.helium.demo.ui.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlin.time.Duration.Companion.milliseconds

internal class SearchState {
    val input = TextFieldState()

    var suggestions by mutableStateOf(emptyList<String>())
        private set

    var selectedIndex by mutableIntStateOf(-1)
        private set

    private val query: String get() = input.text.toString().replace('\n', ' ').trim()

    val result: String
        get() = suggestions.getOrNull(selectedIndex)
            ?: suggestions.firstOrNull { it.equals(query, ignoreCase = true) }
            ?: query

    suspend fun loadSuggestions(suggest: suspend (String) -> List<String>) {
        snapshotFlow { query }.collectLatest { text ->
            selectedIndex = -1
            if (text.isEmpty()) {
                suggestions = emptyList()
                return@collectLatest
            }
            delay(150.milliseconds)
            suggestions = try {
                suggest(text)
            } catch (_: Throwable) {
                currentCoroutineContext().ensureActive()
                emptyList()
            }
        }
    }

    fun move(step: Int): Boolean {
        if (suggestions.isEmpty()) return false
        selectedIndex = (selectedIndex + step).coerceIn(-1, suggestions.lastIndex)
        return true
    }

    fun hideSuggestions() {
        suggestions = emptyList()
    }

    fun clear() {
        input.clearText()
        hideSuggestions()
    }
}
