package com.theakram.helium.demo.ui

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.theakram.helium.demo.data.ImageLoader
import com.theakram.helium.demo.data.Sample
import com.theakram.helium.demo.data.Wikipedia
import com.theakram.helium.demo.state.DemoState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppTest {
    private fun draw(state: DemoState) {
        for ((width, height) in listOf(375 to 667, 1280 to 800)) {
            val scene = ImageComposeScene(width, height, Density(1f)) { App(state) }
            try {
                scene.render()
                scene.render(1_000_000_000)
            } finally {
                scene.close()
            }
        }
    }

    private fun newState(wikipedia: Wikipedia = Wikipedia { error("offline") }) = DemoState(
        scope = CoroutineScope(Dispatchers.Unconfined),
        wikipedia = wikipedia,
        images = ImageLoader { error("offline") },
        dispatcher = Dispatchers.Unconfined,
    )

    private fun draw(html: String) = draw(newState().apply { type(html) })

    private fun DemoState.type(html: String) {
        visit.editor.setTextAndPlaceCursorAtEnd(html)
        onHtmlEdited()
    }

    @Test
    fun drawsTheSamples() = Sample.entries.forEach { sample -> draw(newState().apply { switchTo(sample) }) }

    @Test
    fun drawsWhileLoading() {
        val state = newState(Wikipedia { awaitCancellation() })
        state.start("A")
        draw(state)
        state.switchTo(Sample.Yours)
        state.open("A")
        draw(state)
    }

    @Test
    fun drawsALongList() = draw("<ol start=5>" + "<li>a <b>b</b>".repeat(1_000))

    @Test
    fun drawsNestedContainers() {
        draw("<blockquote>a".repeat(200))
        draw("<ul><li>a".repeat(200))
        draw("<table><tr><td>a<td>b<tr><td>c<td>".repeat(60))
    }

    @Test
    fun drawsImagesAndCaptions() = draw(
        "<base href='//en.wikipedia.org/wiki/'><table><tr><td colspan=2><img src='x.png' width=200 height=100>" +
            "<tr><th>a<td>b</table><p>c<figure><img src='y.png'><figcaption>d</figure>",
    )

    @Test
    fun drawsAVeryWideTable() = draw("<table>" + ("<tr>" + "<td>a".repeat(900)).repeat(2) + "</table>")

    @Test
    fun drawsWithoutHtml() = draw("")

    @Test
    fun drawsDeeplyNestedHtml() = draw("<div>".repeat(3_900))

    @Test
    fun drawsOneLongTag() = draw("<p title='" + "x".repeat(19_000))

    @Test
    fun drawsHtmlThatIsTooLongToEdit() = draw("<p>" + "<".repeat(100_000))

    @Test
    fun drawsManyMistakes() = draw("</b>&amp".repeat(2_400))

    @Test
    fun suggestsTheHeliumItUses() {
        val versions = File("gradle/libs.versions.toml").readText()
        val version = Regex("^helium = \"(.+)\"", RegexOption.MULTILINE).find(versions)!!.groupValues[1]
        assertTrue("helium:$version\"" in DEPENDENCY)
    }

    // Has to stay on one thread, like the real app
    private fun use(state: DemoState, action: suspend (pass: suspend () -> Unit) -> Unit) = runBlocking {
        val scene = ImageComposeScene(1280, 800, Density(1f), coroutineContext) { App(state) }
        var time = 0L
        try {
            action {
                repeat(20) {
                    scene.render(time)
                    time += 16_000_000
                    delay(10)
                }
            }
        } finally {
            scene.close()
        }
    }

    @Test
    fun readsWhatIsTypedInTheEditor() {
        val state = newState()
        use(state) { pass ->
            pass()
            state.visit.editor.setTextAndPlaceCursorAtEnd("<title>New</title><p>text")
            pass()
            assertEquals("New", state.visit.page.title)
        }
    }

    @Test
    fun staysWhereTheTreeIsWhenANodeIsCollapsed() {
        val state = newState(Wikipedia { "<div id=a><p>a</div>" + "<p>b".repeat(200) })
        state.open("A")
        val document = state.visit.page.document
        val tree = state.visit.treeScroll
        use(state) { pass ->
            state.inspector.selectOnPage(document.descendants().last())
            pass()
            assertTrue(tree.firstVisibleItemIndex > 100)
            tree.scrollToItem(0)
            pass()
            state.inspector.toggle(document.getElementById("a")!!)
            pass()
            assertEquals(0, tree.firstVisibleItemIndex)
        }
    }

    @Test
    fun loadsAnotherImageWhenItsAddressChanges() {
        val requests = mutableListOf<String>()
        val scene = ImageComposeScene(2, 2)
        val png = scene.render().encodeToData()!!.bytes
        scene.close()
        val state = DemoState(
            scope = CoroutineScope(Dispatchers.Unconfined),
            images = ImageLoader(Dispatchers.Unconfined) { url ->
                requests += url
                png
            },
        )
        use(state) { pass ->
            for (name in listOf("a", "b")) {
                state.type("<img src='https://example.com/$name.png' width=50 height=50>")
                pass()
            }
        }
        assertEquals(listOf("https://example.com/a.png", "https://example.com/b.png"), requests)
    }
}
