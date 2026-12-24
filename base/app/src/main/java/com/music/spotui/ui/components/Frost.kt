package com.music.spotui.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.GLASS_TINT
import kotlin.math.ceil

/** The pages, kept as a layer so the bar over them can show them again, blurred. */
@Stable
class Frost internal constructor(internal val page: GraphicsLayer) {
    internal var at by mutableStateOf(Offset.Zero)
    internal var recorded by mutableStateOf(false)
}

/** The pages, for the sheets that open over them. */
val LocalFrost = staticCompositionLocalOf<Frost?> { null }

@Composable
fun rememberFrost(): Frost {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Frost(layer) }
}

/** What is seen through the glass. */
fun Modifier.frostSource(frost: Frost): Modifier = this
    .onGloballyPositioned { frost.at = it.positionOnScreen() }
    .drawWithContent {
        frost.page.record { this@drawWithContent.drawContent() }
        if (!frost.recorded) frost.recorded = true
        drawLayer(frost.page)
    }

/**
 * Frosted glass of [tint] over [frost]. Plain [tint] when [clear] is false, and before Android 12,
 * which cannot blur. [density] is how much of the glass is the tint, [shade] how much the page is
 * darkened first. Placed on the screen, not in its window: a sheet is a window of its own.
 */
@Composable
fun Modifier.frosted(frost: Frost?, tint: Color, clear: Boolean, density: Float = GLASS_TINT, shade: Float = 0f): Modifier {
    if (frost == null || !clear || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return drawBehind { drawRect(tint) }
    val glass = rememberGraphicsLayer()
    val radius = with(LocalDensity.current) { 22.dp.toPx() }
    remember(glass, radius) {
        val vivid = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.5f) })
        glass.renderEffect = RenderEffect.createColorFilterEffect(
            vivid, RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP),
        ).asComposeRenderEffect()
        glass
    }
    var at by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { at = it.positionOnScreen() }
        .drawBehind {
            if (frost.recorded) {
                // A little more of the page than the glass covers, so what nears its edge shows in it.
                val more = ceil(radius * 2)
                val from = frost.at - at
                // Below too, but not past the page's own foot: nothing there to show.
                val below = (from.y + frost.page.size.height - size.height).coerceIn(0f, more)
                glass.record(size = IntSize(ceil(size.width).toInt(), ceil(size.height + more + below).toInt())) {
                    drawRect(AppBackground)
                    translate(from.x, from.y + more) { drawLayer(frost.page) }
                }
                clipRect { translate(0f, -more) { drawLayer(glass) } }
                if (shade > 0f) drawRect(Color.Black, alpha = shade)
                drawRect(tint, alpha = density)
            } else drawRect(tint)
        }
}
