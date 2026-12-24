package com.music.spotui.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/**
 * An image dissolving into the flat colour under it: clear in the middle, all [into] at its foot,
 * and a veil of [into] at the top for what is written there. Drawn over the image, not cut out of
 * it, so it costs two gradients.
 *
 * [fade] is the share of the height the foot's dissolve takes, [veil] how dense the top is and
 * [veilEnd] how far down it goes. [sides] also fades the left and right edges (wide screens, where
 * the image does not reach them).
 */
fun Modifier.melt(
    into: Color,
    fade: Float = .55f,
    veil: Float = .5f,
    veilEnd: Float = .22f,
    sides: Boolean = false,
): Modifier = drawWithCache {
    val foot = Brush.verticalGradient(*meltStops(fade).map { (at, a) -> at to into.copy(alpha = a) }.toTypedArray())
    val top = Brush.verticalGradient(0f to into.copy(alpha = veil), veilEnd * .55f to into.copy(alpha = veil * .55f), veilEnd to into.copy(alpha = 0f))
    val edges = Brush.horizontalGradient(0f to into, .16f to into.copy(alpha = 0f), .84f to into.copy(alpha = 0f), 1f to into)
    onDrawWithContent {
        drawContent()
        drawRect(top)
        // A pixel past the foot: no thread of image left by rounding.
        drawRect(foot, size = Size(size.width, size.height + 1f))
        if (sides) drawRect(edges)
    }
}

/** Where the foot's dissolve is (0 top .. 1 foot) and how dense there: slow at both ends, so it has no visible start. */
internal fun meltStops(fade: Float): List<Pair<Float, Float>> =
    listOf(1f to 0f, .83f to .10f, .62f to .36f, .38f to .72f, .16f to .94f, 0f to 1f)
        .map { (fromFoot, alpha) -> (1f - fromFoot * fade).coerceIn(0f, 1f) to alpha }

/** A list whose ends thin out instead of being cut: [top] and [bottom] are shares of its height. */
fun Modifier.fadingEnds(top: Float = .06f, bottom: Float = .18f): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val mask = Brush.verticalGradient(0f to Color.Transparent, top to Color.Black, 1f - bottom to Color.Black, 1f to Color.Transparent)
        onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
    }

/** An image that fades away towards its left ([toRight] false) or its right edge. */
fun Modifier.fadingSide(toRight: Boolean, clear: Float): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val mask = if (toRight) Brush.horizontalGradient(clear to Color.Black, 1f to Color.Transparent)
            else Brush.horizontalGradient(0f to Color.Transparent, 1f - clear to Color.Black)
        onDrawWithContent { drawContent(); drawRect(mask, blendMode = BlendMode.DstIn) }
    }
