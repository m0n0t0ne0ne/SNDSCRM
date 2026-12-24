package com.music.spotui.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.music.spotui.di.COVER_DECODE_PX
import com.music.spotui.ui.theme.SeamBlack
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/*
 * The player's background: the cover's own colours, turned upside down under it and reduced to a
 * few soft patches. The sharp cover lies on it and dissolves at its foot, so there is no edge.
 *
 * Adapted from BitChord's ArtworkMeshBackdrop.kt (https://github.com/TeamBitChord/BitChord,
 * GPL-3.0). Changed here: only the part of the cover on show counts, and what is written on it is
 * white or black by the cover, with the patches held where that ink reads.
 */

/** A cover, small: enough for what is left of it. */
internal class CoverPixels(val width: Int, val height: Int, val argb: IntArray)

/** The background worked out, [width] x [height], and what is written on it: white, or black. */
internal class Backdrop(
    val width: Int, val height: Int, val argb: IntArray,
    /** The colour of the part under the cover on the whole. */
    val field: Int,
    val whiteInk: Boolean,
    /** The same for the header, which is on the cover's top. */
    val topField: Int,
    val topWhiteInk: Boolean,
)

private const val ACROSS = 32
/** Patches each way. Few enough that nothing of the cover can be recognised. */
private const val GRID = 6
/** Averaging greys a colour: this puts it back. */
private const val VIVID = 1.12f
private const val FLOOR = .045f
/** White is written on nothing lighter than this, black on nothing darker (luminance): 4.5 to 1. */
internal const val WHITE_INK_MAX = .18f
internal const val BLACK_INK_MIN = .21f
/** Above this, black is the ink. Higher under the cover: made darker for white a colour stays itself, made lighter for black it goes grey. */
private const val LIGHT = .34f
private const val LIGHT_TOP = .20f

private fun linear(c: Float) = if (c <= .04045f) c / 12.92f else ((c + .055f) / 1.055f).pow(2.4f)
internal fun luminance(r: Float, g: Float, b: Float) = .2126f * linear(r) + .7152f * linear(g) + .0722f * linear(b)
private fun pack(c: FloatArray): Int = c.fold(0xFF) { sum, v -> (sum shl 8) or (v * 255).roundToInt().coerceIn(0, 255) }

/**
 * The background for a page [pageAspect] (height / width) tall, whose cover fills the top [seam]
 * of it, cropped to [artAspect] (height / width). [seed]: the same cover always gets the same one.
 */
internal fun backdrop(cover: CoverPixels, artAspect: Float, pageAspect: Float, seam: Float, seed: Int): Backdrop {
    // The part of the cover on show, as ContentScale.Crop leaves it.
    val coverAspect = cover.height.toFloat() / cover.width
    val showW = if (artAspect > coverAspect) coverAspect / artAspect else 1f
    val showH = if (artAspect > coverAspect) 1f else artAspect / coverAspect
    /** The mean of the shown part from ([l], [t]) to ([r], [b]), shares of it. */
    fun mean(l: Float, t: Float, r: Float, b: Float): FloatArray {
        fun px(at: Float, show: Float, size: Int) = ((.5f + (at - .5f) * show) * size).roundToInt()
        val x0 = px(l, showW, cover.width).coerceIn(0, cover.width - 1); val x1 = px(r, showW, cover.width).coerceIn(x0 + 1, cover.width)
        val y0 = px(t, showH, cover.height).coerceIn(0, cover.height - 1); val y1 = px(b, showH, cover.height).coerceIn(y0 + 1, cover.height)
        val sum = FloatArray(3)
        for (y in y0 until y1) for (x in x0 until x1) {
            val p = cover.argb[y * cover.width + x]
            sum[0] += (p shr 16 and 0xFF) / 255f; sum[1] += (p shr 8 and 0xFF) / 255f; sum[2] += (p and 0xFF) / 255f
        }
        val n = (x1 - x0) * (y1 - y0)
        return FloatArray(3) { sum[it] / n }
    }
    val g = GRID.toFloat()
    // Upside down: the first row is the cover's foot.
    val rows = Array(GRID) { row -> Array(GRID) { col -> lifted(mean(col / g, 1f - (row + 1) / g, (col + 1) / g, 1f - row / g)) } }
    // Turned sideways, all but the row the cover ends on: patches keep their neighbours, but do not
    // stand under what they were taken from, where they would look like a bad mirror.
    val random = Random(seed); val mirror = random.nextBoolean(); val shift = random.nextInt(GRID)
    val grid = Array(GRID) { row -> if (row == 0) rows[0] else Array(GRID) { x -> rows[row][((if (mirror) GRID - 1 - x else x) + shift) % GRID] } }

    val w = ACROSS
    val h = (w * pageAspect).roundToInt().coerceIn(8, 160)
    val foot = (h * seam).roundToInt().coerceIn(0, h - 1)
    var rgb = Array(w * h) { i ->
        // Behind the cover its last row is held.
        val fy = ((i / w - foot + .5f) / (h - foot) * GRID - .5f).coerceAtLeast(0f)
        val fx = ((i % w + .5f) / w * GRID - .5f).coerceAtLeast(0f)
        val y0 = fy.toInt().coerceAtMost(GRID - 1); val y1 = (y0 + 1).coerceAtMost(GRID - 1); val ty = smooth(fy - y0)
        val x0 = fx.toInt().coerceAtMost(GRID - 1); val x1 = (x0 + 1).coerceAtMost(GRID - 1); val tx = smooth(fx - x0)
        FloatArray(3) { c ->
            val top = grid[y0][x0][c] + (grid[y0][x1][c] - grid[y0][x0][c]) * tx
            val low = grid[y1][x0][c] + (grid[y1][x1][c] - grid[y1][x0][c]) * tx
            top + (low - top) * ty
        }
    }
    repeat(3) { rgb = soften(soften(rgb, w, h, 1, 0), w, h, 0, 1) }

    val white = (foot * w until h * w).map { rgb[it].luminance() }.average() <= LIGHT
    for (i in rgb.indices) rgb[i] = readable(rgb[i], white, least = .06f + .24f * (i / w + .5f) / h)
    val field = FloatArray(3) { c -> (foot * w until h * w).map { rgb[it][c] }.average().toFloat() }
    // What is right behind the header's two lines.
    val behind = mean(.16f, .055f / seam, .84f, .12f / seam)
    val topWhite = behind.luminance() <= LIGHT_TOP
    return Backdrop(w, h, IntArray(w * h) { pack(rgb[it]) }, pack(field), white, pack(readable(behind, topWhite, .12f)), topWhite)
}

private fun FloatArray.luminance() = luminance(this[0], this[1], this[2])
private fun smooth(t: Float) = t.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

private fun lifted(c: FloatArray): FloatArray {
    val max = c.max(); val min = c.min(); val light = (max + min) / 2f
    val room = 1f - kotlin.math.abs(2f * light - 1f)
    val k = if (max == min) 1f else minOf(VIVID, room / (max - min))
    return FloatArray(3) { (light.coerceAtLeast(FLOOR) + (c[it] - light) * k).coerceIn(0f, 1f) }
}

/** [c] under a thin veil ([least]), darker for white ink or lighter for black, thicker only where the ink would not read. */
private fun readable(c: FloatArray, white: Boolean, least: Float): FloatArray {
    val to = if (white) 0f else 1f
    fun mix(k: Float) = FloatArray(3) { c[it] + (to - c[it]) * k }
    fun reads(p: FloatArray) = p.luminance().let { if (white) it <= WHITE_INK_MAX else it >= BLACK_INK_MIN }
    if (reads(mix(least))) return mix(least)
    var low = least; var high = 1f
    repeat(10) { val k = (low + high) / 2; if (reads(mix(k))) high = k else low = k }
    return mix(high)
}

/** Each point the mean of itself and its neighbours along one axis; three times over, a Gaussian to the eye. */
private fun soften(from: Array<FloatArray>, w: Int, h: Int, dx: Int, dy: Int): Array<FloatArray> = Array(from.size) { i ->
    val x = i % w; val y = i / w
    val a = from[(y - dy).coerceAtLeast(0) * w + (x - dx).coerceAtLeast(0)]
    val b = from[(y + dy).coerceAtMost(h - 1) * w + (x + dx).coerceAtMost(w - 1)]
    FloatArray(3) { (a[it] + from[i][it] + b[it]) / 3f }
}

/** Covers read small, kept for the player to open on its background at once. Main thread. */
internal object SmallCovers {
    private val kept = object : LinkedHashMap<String, CoverPixels>(16, .75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CoverPixels>?) = size > 16
    }
    operator fun get(url: String): CoverPixels? = kept[url]

    fun load(context: Context, url: String, onReady: () -> Unit = {}) {
        if (url.isBlank()) return
        if (kept[url] != null) { onReady(); return }
        Glide.with(context.applicationContext).asBitmap().load(url).override(COVER_DECODE_PX, COVER_DECODE_PX).disallowHardwareConfig()
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    val px = IntArray(resource.width * resource.height)
                    resource.getPixels(px, 0, resource.width, 0, 0, resource.width, resource.height)
                    kept[url] = CoverPixels(resource.width, resource.height, px)
                    onReady()
                }
                override fun onLoadCleared(placeholder: Drawable?) {}
            })
    }
}

/** The background of one cover, ready to draw, and the inks for it. */
class Reflection internal constructor(made: Backdrop) {
    internal val image: ImageBitmap = Bitmap.createBitmap(made.argb, made.width, made.height, Bitmap.Config.ARGB_8888).asImageBitmap()
    val field = Color(made.field)
    val ink = if (made.whiteInk) Color.White else SeamBlack
    val topField = Color(made.topField)
    val topInk = if (made.topWhiteInk) Color.White else SeamBlack
}

/** The background of [cover]; the song before's until it is read, null before the first. [next] is read ahead. */
@Composable
fun rememberReflection(cover: String, next: String?, artAspect: Float, pageAspect: Float, seam: Float): Reflection? {
    val context = LocalContext.current
    var read by remember { mutableIntStateOf(0) }
    val last = remember { arrayOfNulls<Reflection>(1) }
    LaunchedEffect(cover) { SmallCovers.load(context, cover) { read++ } }
    LaunchedEffect(next) { next?.let { SmallCovers.load(context, it) } }
    return remember(cover, read, artAspect, pageAspect, seam) {
        SmallCovers[cover]?.let { Reflection(backdrop(it, artAspect, pageAspect, seam, cover.hashCode())) }?.also { last[0] = it } ?: last[0]
    }
}

/** Draws [reflection] over the page, moved up by [scrolled] pixels with it; a change of song fades. */
@Composable
fun Modifier.reflected(reflection: Reflection?, scrolled: () -> Float = { 0f }): Modifier {
    var shown by remember { mutableStateOf(reflection) }
    var before by remember { mutableStateOf<Reflection?>(null) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(reflection) {
        if (reflection === shown) return@LaunchedEffect
        before = shown
        fade.snapTo(if (before == null) 1f else 0f)
        shown = reflection
        fade.animateTo(1f, tween(450))
        before = null
    }
    return drawBehind {
        val up = scrolled()
        before?.let { page(it.image, up, 1f) }
        shown?.let { page(it.image, up, fade.value) }
    }
}

private fun DrawScope.page(image: ImageBitmap, up: Float, alpha: Float) {
    val w = size.width.roundToInt(); val h = size.height.roundToInt(); val y = -up.roundToInt()
    if (y + h > 0) drawImage(image, dstOffset = IntOffset(0, y), dstSize = IntSize(w, h), alpha = alpha, filterQuality = FilterQuality.Low)
    // Under the page its last row goes on.
    if (y < 0) drawImage(image, srcOffset = IntOffset(0, image.height - 1), srcSize = IntSize(image.width, 1),
        dstOffset = IntOffset(0, (y + h).coerceAtLeast(0)), dstSize = IntSize(w, minOf(-y, h)), alpha = alpha, filterQuality = FilterQuality.Low)
}

/** The sharp cover: a thin veil of [veil] at its top for the header, its foot and maybe its [sides] thinning out to what is under it. */
fun Modifier.dissolving(veil: Color, sides: Boolean = false): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val top = Brush.verticalGradient(0f to veil.copy(alpha = .45f), .13f to veil.copy(alpha = .32f), .25f to veil.copy(alpha = 0f))
        val foot = Brush.verticalGradient(*footStops().map { (at, a) -> at to Color.Black.copy(alpha = a) }.toTypedArray())
        val edges = Brush.horizontalGradient(0f to Color.Transparent, .16f to Color.Black, .84f to Color.Black, 1f to Color.Transparent)
        onDrawWithContent {
            drawContent()
            drawRect(top)
            drawRect(foot, blendMode = BlendMode.DstIn)
            if (sides) drawRect(edges, blendMode = BlendMode.DstIn)
        }
    }

/** How much of the cover is left on its way down: all of it to 58% of its height, then none by its foot, with no visible start or end (BitChord's curve). */
internal fun footStops(): List<Pair<Float, Float>> = (0..12).map { i ->
    val t = i / 12f
    .58f + .42f * t to 1f - t * t * t * (t * (t * 6f - 15f) + 10f)
}
