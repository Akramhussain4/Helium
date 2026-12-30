package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theakram.helium.demo.data.ImageLoader
import com.theakram.helium.demo.html.ParsedPage
import com.theakram.helium.demo.state.Inspector
import com.theakram.helium.demo.ui.theme.Palette

internal class BlockContext(val inspector: Inspector, val images: ImageLoader, val onLink: (String) -> Unit)

@Composable
fun PageView(
    page: ParsedPage,
    scroll: LazyListState,
    inspector: Inspector,
    images: ImageLoader,
    onLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = remember(page) { page.blocks.flatMap { it.split() } }
    val context = remember(inspector, images, onLink) { BlockContext(inspector, images, onLink) }
    val target = inspector.pageTarget
    LaunchedEffect(target, scroll) {
        val index = parts.indexOfNode(target?.node ?: return@LaunchedEffect)
        val visible = scroll.layoutInfo.visibleItemsInfo.filter { it.offset >= 0 }.map { it.index }
        if (index >= 0 && index !in visible) scroll.animateScrollToItem(index)
    }
    val style = LocalTextStyle.current.merge(fontSize = 15.sp, lineHeight = 24.sp, color = Palette.Text)
    CompositionLocalProvider(LocalTextStyle provides style) {
        BoxWithConstraints(modifier) {
            val edge = if (maxWidth > 500.dp) 24.dp else 16.dp
            // Keep lines at a readable length
            val side = maxOf(edge, (maxWidth - 720.dp) / 2)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = scroll,
                contentPadding = PaddingValues(horizontal = side, vertical = edge),
            ) {
                items(parts, contentType = { it.block::class }) { part ->
                    Box(Modifier.padding(bottom = part.space)) { BlockView(part.block, context) }
                }
            }
        }
    }
}
