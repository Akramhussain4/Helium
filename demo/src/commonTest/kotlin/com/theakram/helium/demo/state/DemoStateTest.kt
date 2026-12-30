package com.theakram.helium.demo.state

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.theakram.helium.demo.data.Sample
import com.theakram.helium.demo.data.Wikipedia
import com.theakram.helium.demo.html.Heading
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DemoStateTest {
    private val requests = mutableListOf<String>()
    private val visited = mutableListOf<String>()
    private var answer: suspend (String) -> String = { url ->
        "<title>${url.substringAfterLast('/')}</title><p>text</p><h2 id=Life>Life</h2>a"
    }
    private val state = DemoState(
        scope = CoroutineScope(Dispatchers.Unconfined),
        wikipedia = Wikipedia { url ->
            requests += url
            answer(url)
        },
        dispatcher = Dispatchers.Unconfined,
        onVisit = { visited += it },
    )
    private val inspector = state.inspector
    private val document get() = state.visit.page.document

    private fun type(html: String) {
        state.visit.editor.setTextAndPlaceCursorAtEnd(html)
        state.onHtmlEdited()
    }

    @Test
    fun opensArticles() {
        state.open("Hot air balloon")
        assertEquals("https://en.wikipedia.org/api/rest_v1/page/html/Hot_air_balloon", requests.single())
        assertEquals("Hot air balloon", state.articleTitle)
        assertEquals("Hot_air_balloon", state.visit.page.title)
        assertNull(state.loadingTitle)
        assertEquals(listOf("Hot air balloon"), visited)
    }

    @Test
    fun startsWithoutANewVisit() {
        state.start("A")
        assertEquals("A", state.visit.address)
        assertEquals(emptyList(), visited)
    }

    @Test
    fun followsLinks() {
        state.open("A")
        assertTrue(state.follow("https://en.wikipedia.org/wiki/Bj%C3%B6rk#Life"))
        assertEquals("Björk", state.visit.address)
        assertEquals("h2", inspector.pageTarget?.node?.name)
        assertTrue(state.follow("#Life"))
        assertEquals(2, requests.size)
        assertFalse(state.follow("https://en.wikipedia.org/wiki/File:A.jpg"))
        assertFalse(state.follow("https://en.wikipedia.org/wiki/B?action=edit"))
        assertFalse(state.follow("https://example.com"))
    }

    @Test
    fun showsTheLatestPageThatWasAskedFor() {
        val slow = CompletableDeferred<String>()
        val normal = answer
        answer = { url -> if (url.endsWith("Slow")) slow.await() else normal(url) }
        state.open("Slow")
        assertEquals("Slow", state.loadingTitle)
        state.open("Fast")
        slow.complete("<p>late")
        assertEquals("Fast", state.visit.address)
        assertNull(state.loadingTitle)
    }

    @Test
    fun keepsThePageWhenLoadingFails() {
        state.open("A")
        answer = { error("HTTP 404") }
        state.open("Nothing")
        assertEquals("Wikipedia has no article called Nothing.", state.message)
        assertEquals("A", state.visit.address)
        answer = { error("offline") }
        state.openRandom()
        assertTrue("connection" in state.message.orEmpty())
        assertNull(state.loadingTitle)
    }

    @Test
    fun opensARandomArticle() {
        val normal = answer
        val random = """<?xml version="1.0"?><api><query><random>""" +
            """<page id="1" ns="0" title="A &amp; B" /></random></query></api>"""
        answer = { url -> if ("random" in url) random else normal(url) }
        state.openRandom()
        assertEquals("A & B", state.visit.address)
        assertTrue(requests.last().endsWith("/A_%26_B"))
    }

    @Test
    fun keepsTheSelectionWhileTyping() {
        state.switchTo(Sample.Yours)
        assertNull(state.articleTitle)
        inspector.selectInTree(document.descendants().first { it.name == "h1" })
        type(state.visit.editor.text.toString().replace("Compose", "Kotlin"))
        assertSame(document.descendants().first { it.name == "h1" }, inspector.selected)
        assertEquals("Hello, Kotlin", (state.visit.page.blocks.first() as Heading).text.single().text)
    }

    @Test
    fun goesBackToPagesAsTheyWere() {
        state.switchTo(Sample.Yours)
        type("<p>mine")
        state.open("A")
        val article = state.visit
        state.switchTo(Sample.Yours)
        assertEquals("<p>mine", state.visit.editor.text.toString())
        state.switchTo(null)
        assertSame(article, state.visit)
        assertEquals(1, requests.size)
        assertEquals(listOf(Sample.Yours.address, "A", Sample.Yours.address, "A"), visited)
    }

    @Test
    fun hasNothingToShowUntilTheFirstPage() {
        val first = CompletableDeferred<String>()
        answer = { first.await() }
        state.start("A")
        assertTrue(state.isStarting)
        first.completeExceptionally(IllegalStateException("offline"))
        assertFalse(state.isStarting)
        assertEquals(Sample.Yours, state.currentSample)
    }

    @Test
    fun keepsWhatWasTypedAfterAFailedStart() {
        val normal = answer
        answer = { error("offline") }
        state.start("A")
        type("<p>mine")
        answer = normal
        state.open("A")
        state.switchTo(Sample.Yours)
        assertEquals("<p>mine", state.visit.editor.text.toString())
    }

    @Test
    fun startsOverAfterPastingTooMuch() {
        state.switchTo(Sample.Yours)
        type("<p>" + "long ".repeat(10_000))
        assertFalse(state.visit.page.isEditable)
        state.startOver()
        assertEquals(Sample.Yours.html, state.visit.editor.text.toString())
        assertTrue(state.visit.page.isEditable)
    }

    @Test
    fun showsANodeInTheTreeEvenIfItWasCollapsed() {
        val list = document.descendants().first { it.name == "ul" }
        inspector.toggle(list)
        inspector.selectOnPage(list.descendants().first { it.name == "li" })
        assertFalse(list in inspector.collapsed)
        assertSame(inspector.selected, inspector.treeTarget?.node)
    }

    @Test
    fun keepsThePageThatIsTooLongToEdit() {
        val html = "<p>" + "long ".repeat(10_000)
        answer = { html }
        state.open("A")
        state.onHtmlEdited()
        assertEquals("", state.visit.editor.text.toString())
        assertEquals(html, state.visit.page.html)
    }

    @Test
    fun marksOnlyTheNodeUnderThePointer() {
        val (first, second) = document.descendants().filter { it.name == "li" }.take(2).toList()
        inspector.hoverOnPage(first)
        assertSame(first, inspector.treeTarget?.node)
        inspector.hoverInTree(second)
        inspector.leave(first)
        assertSame(second, inspector.hovered)
        inspector.leave(second)
        assertNull(inspector.hovered)
    }
}
