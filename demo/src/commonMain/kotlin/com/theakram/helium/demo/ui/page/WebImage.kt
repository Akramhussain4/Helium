package com.theakram.helium.demo.ui.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.theakram.helium.demo.html.Picture
import com.theakram.helium.demo.ui.theme.Palette

@Composable
internal fun WebImage(picture: Picture, context: BlockContext) {
    var bitmap by remember(picture.url) { mutableStateOf(context.images.cached(picture.url)) }
    var failed by remember(picture.url) { mutableStateOf(false) }
    LaunchedEffect(picture.url) {
        if (bitmap == null) {
            bitmap = context.images.load(picture.url)
            failed = bitmap == null
        }
    }

    val image = bitmap
    val modifier = Modifier.inspectable(picture.node, context.inspector)
    if (image != null) {
        val width = if (picture.width > 0) picture.width else image.width
        val height = if (picture.height > 0) picture.height else image.height
        Image(image, picture.alt, Modifier.imageSize(width, height).then(modifier))
    } else if (failed) {
        // Mostly SVGs, which Compose can't decode
        if (picture.alt.isNotEmpty()) Text(picture.alt, modifier, color = Palette.Muted)
    } else if (picture.width > 0 && picture.height > 0) {
        Box(
            Modifier
                .imageSize(picture.width, picture.height)
                .then(modifier)
                .background(Palette.Surface)
                .semantics { contentDescription = picture.alt },
        )
    }
}

private fun Modifier.imageSize(width: Int, height: Int): Modifier =
    widthIn(max = width.dp).fillMaxWidth().aspectRatio((width.toFloat() / height).coerceIn(0.05f, 20f))
