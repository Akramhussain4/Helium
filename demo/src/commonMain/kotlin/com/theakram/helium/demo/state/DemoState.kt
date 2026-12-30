package com.theakram.helium.demo.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.theakram.helium.demo.data.ImageLoader
import com.theakram.helium.demo.data.Sample
import com.theakram.helium.demo.data.Wikipedia
import com.theakram.helium.demo.data.decodeTitle
import com.theakram.helium.demo.html.nodeAt
import com.theakram.helium.demo.html.parsePage
import com.theakram.helium.demo.html.pathOf
import com.theakram.helium.demo.platform.writeClipboard
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val FIRST_ARTICLE = "Helium"

class DemoState(
    private val scope: CoroutineScope,
    val wikipedia: Wikipedia = Wikipedia(),
    val images: ImageLoader = ImageLoader(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val onVisit: (address: String) -> Unit = {},
) {
    val inspector = Inspector()

    var visit by mutableStateOf(newVisit(Sample.Yours))
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var loadingTitle by mutableStateOf<String?>(null)
        private set

    private var hasOpened by mutableStateOf(false)
    private var loading: Job? = null

    // null is Wikipedia
    private val lastVisits = mutableMapOf<Sample?, Visit>(Sample.Yours to visit)

    val isStarting: Boolean get() = !hasOpened && loadingTitle != null

    val currentSample: Sample? get() = if (loadingTitle == null) visit.sample else null

    val articleTitle: String? get() = visit.address.takeIf { visit.sample == null }
    val sourceUrl: String? get() = articleTitle?.let(Wikipedia::urlOf)

    fun start(address: String) = load(address) { show(it) }

    fun open(address: String, fragment: String? = null) = load(address) {
        show(it)
        if (fragment != null) showFragment(fragment)
        onVisit(address)
    }

    fun openRandom() = launchLoad("a random article") {
        val title = wikipedia.random()
        show(loadArticle(title))
        onVisit(title)
    }

    fun switchTo(sample: Sample?) {
        val last = lastVisits[sample] ?: return open(sample?.address ?: FIRST_ARTICLE)
        stopLoading()
        show(last)
        onVisit(last.address)
    }

    fun startOver() {
        visit.sample?.let { show(newVisit(it)) }
    }

    // Returns false if the link has to be opened in the browser
    fun follow(url: String): Boolean {
        val (title, fragment) = if (url.startsWith("#")) {
            visit.address to decodeTitle(url.drop(1))
        } else {
            Wikipedia.articleAt(url) ?: return false
        }
        if (title == visit.address) showFragment(fragment) else open(title, fragment)
        return true
    }

    fun onHtmlEdited() {
        val html = visit.editor.text.toString()
        if (!visit.page.isEditable || html == visit.page.html) return
        val path = inspector.selected?.let(::pathOf)
        val page = parsePage(html)
        visit.page = page
        inspector.reset(selected = path?.let { nodeAt(page.document, it) })
        message = null
    }

    suspend fun copy(text: String): Boolean = try {
        writeClipboard(text)
        true
    } catch (_: Throwable) {
        currentCoroutineContext().ensureActive()
        message = "Couldn't copy it. Check that the clipboard is allowed and try again."
        false
    }

    private fun load(address: String, onLoaded: (Visit) -> Unit) {
        val sample = Sample.at(address) ?: return launchLoad(address) { onLoaded(loadArticle(address)) }
        stopLoading()
        onLoaded(lastVisits[sample] ?: newVisit(sample))
    }

    private suspend fun loadArticle(title: String): Visit {
        val html = wikipedia.article(title)
        return Visit(title, withContext(dispatcher) { parsePage(html) })
    }

    private fun launchLoad(title: String, action: suspend () -> Unit) {
        stopLoading()
        message = null
        loadingTitle = title
        loading = scope.launch {
            try {
                action()
            } catch (e: Throwable) {
                currentCoroutineContext().ensureActive()
                message = if ("404" in e.message.orEmpty()) {
                    "Wikipedia has no article called $title."
                } else {
                    "Couldn't reach Wikipedia. Check your connection and try again."
                }
            }
            loadingTitle = null
        }
    }

    private fun stopLoading() {
        loading?.cancel()
        loadingTitle = null
    }

    private fun show(visit: Visit) {
        this.visit = visit
        lastVisits[visit.sample] = visit
        hasOpened = true
        message = null
        // Wikipedia's <head> is long and not very interesting
        val head = visit.page.document.findChildElement("html")?.findChildElement("head")
        inspector.reset(collapsed = if (visit.page.isEditable) emptySet() else setOfNotNull(head))
    }

    private fun showFragment(fragment: String?) {
        val document = visit.page.document
        val node = fragment?.let { document.getElementById(it.replace(' ', '_')) }
            ?: document.descendants().firstOrNull { it.name == "body" }
        node?.let(inspector::showOnPage)
    }
}

private fun newVisit(sample: Sample) = Visit(sample.address, parsePage(sample.html))
