package com.theakram.helium.demo.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object DemoIcons {
    val Search: ImageVector = strokedIcon(
        name = "Search",
        size = 14.dp,
        viewport = 14f,
        path = "M0.8 6.1a5.3 5.3 0 1 1 10.6 0a5.3 5.3 0 1 1 -10.6 0M10 10L14 14",
        strokeWidth = 1.6f,
    )

    val Shuffle: ImageVector = strokedIcon(
        name = "Shuffle",
        size = 16.dp,
        viewport = 24f,
        path = "M2 18H4C6 18 7 17 8 15.5L13 8.5C14 7 15 6 17 6H22M18.5 2.5L22 6L18.5 9.5" +
            "M2 6H4C6 6 7 7 8 8.5M13 15.5C14 17 15 18 17 18H22M18.5 14.5L22 18L18.5 21.5",
        strokeWidth = 2.3f,
    )

    val Expanded: ImageVector = ImageVector.Builder("Expanded", 8.dp, 8.dp, viewportWidth = 8f, viewportHeight = 8f)
        .addPath(addPathNodes("M0 1.6H8L4 6.8Z"), fill = SolidColor(Color.Black))
        .build()
}

private fun strokedIcon(name: String, size: Dp, viewport: Float, path: String, strokeWidth: Float): ImageVector =
    ImageVector.Builder(name, size, size, viewport, viewport)
        .addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()
