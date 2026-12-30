package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theakram.helium.demo.html.Block
import com.theakram.helium.demo.html.Code
import com.theakram.helium.demo.html.Heading
import com.theakram.helium.demo.html.ListBlock
import com.theakram.helium.demo.html.Paragraph
import com.theakram.helium.demo.html.Picture
import com.theakram.helium.demo.html.Quote
import com.theakram.helium.demo.html.Rule
import com.theakram.helium.demo.html.Table
import com.theakram.helium.demo.ui.theme.LocalCodeStyle
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun BlockView(block: Block, context: BlockContext) {
    when (block) {
        is Heading -> HeadingView(block, context)
        is Paragraph -> RichText(block.node, block.text, context)
        is ListBlock -> ListView(block, context)
        is Quote -> QuoteView(block, context)
        is Code -> CodeView(block, context)
        is Picture -> PictureView(block, context)
        is Table -> TableView(block, context)
        is Rule -> RuleView(block, context)
    }
}

@Composable
internal fun BlockColumn(blocks: List<Block>, spacing: Dp, context: BlockContext) {
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        blocks.forEach { BlockView(it, context) }
    }
}

@Composable
private fun HeadingView(heading: Heading, context: BlockContext) {
    val size = when (heading.level) {
        1 -> 28
        2 -> 21
        3 -> 17
        else -> 15
    }
    val space = when (heading.level) {
        1 -> 0.dp
        2 -> 14.dp
        else -> 6.dp
    }
    RichText(
        node = heading.node,
        spans = heading.text,
        context = context,
        modifier = Modifier.padding(top = space).semantics { heading() },
        style = LocalTextStyle.current.merge(
            fontSize = size.sp,
            lineHeight = (size * 1.25f).sp,
            fontWeight = FontWeight.SemiBold,
        ),
    )
}

@Composable
private fun ListView(list: ListBlock, context: BlockContext) {
    Column(verticalArrangement = Arrangement.spacedBy(ItemSpacing)) {
        list.items.forEachIndexed { index, item ->
            Row {
                Text(
                    text = if (list.ordered) "${list.start + index}." else "•",
                    modifier = Modifier.widthIn(min = 20.dp).padding(end = 8.dp),
                )
                BlockColumn(item, ItemSpacing, context)
            }
        }
    }
}

@Composable
private fun QuoteView(quote: Quote, context: BlockContext) {
    Column(
        modifier = Modifier
            .drawBehind { drawRect(Palette.Border, size = size.copy(width = 3.dp.toPx())) }
            .padding(start = 19.dp),
        verticalArrangement = Arrangement.spacedBy(BlockSpacing),
    ) {
        quote.blocks.forEach { BlockView(it, context) }
    }
}

@Composable
private fun CodeView(code: Code, context: BlockContext) {
    RichText(
        node = code.node,
        spans = code.text,
        context = context,
        modifier = Modifier
            .fillMaxWidth()
            .background(Palette.Surface, RoundedCornerShape(4.dp))
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
        style = LocalCodeStyle.current,
        softWrap = false,
    )
}

@Composable
private fun PictureView(picture: Picture, context: BlockContext) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WebImage(picture, context)
        CompositionLocalProvider(LocalTextStyle provides smallTextStyle().merge(color = Palette.Muted)) {
            BlockColumn(picture.caption, 4.dp, context)
        }
    }
}

@Composable
private fun RuleView(rule: Rule, context: BlockContext) {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp).inspectable(rule.node, context.inspector),
        color = Palette.Border,
    )
}

@Composable
internal fun smallTextStyle() = LocalTextStyle.current.merge(fontSize = 13.sp, lineHeight = 19.sp)
