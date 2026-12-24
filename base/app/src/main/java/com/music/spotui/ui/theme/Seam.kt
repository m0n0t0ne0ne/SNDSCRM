package com.music.spotui.ui.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.music.spotui.di.Graph
import com.music.spotui.di.Palette
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Seam: the look is made from the playing cover. The player is the cover, dissolving into its own
 * colours turned upside down (Reflection.kt); what is written there is one ink, black or white.
 * The bottom bar is frosted glass of the same colour, darker, over the page. The other pages are near-black with a
 * breath of it, and a bright accent of it.
 */

/** Text and icons on a light field. */
val SeamBlack = Color(0xFF120E0C)

/** Black or white, whichever reads on [field]. .18 is where the two contrast equally. */
fun inkOn(field: Color): Color = if (field.luminance() > .18f) SeamBlack else Color.White

/** The field, darkened until white reads on it well: sheets in the cover's colour, whose text is white. */
fun shadeOf(field: Color): Color {
    var c = field
    while (c.luminance() > .06f) c = lerp(c, Color.Black, .12f)
    return c
}

/** How much of the bottom bar's glass is its own colour; the rest is the page, blurred. */
internal const val GLASS_TINT = .72f

/** The same for sheets: denser and over a darkened page, as they carry small text. */
internal const val SHEET_TINT = .80f
internal const val SHEET_SHADE = .32f

/** The bottom bar's glass: the field, dark enough for white to read whatever passes under it. */
fun glassOf(field: Color): Color {
    var c = field
    while (c.luminance() > .040f) c = lerp(c, Color.Black, .06f)
    return c
}

/** The progress line on the glass: the field, bright enough to stand out from the page above it. */
fun glassLine(field: Color): Color {
    var c = field
    while (c.luminance() < .62f) c = lerp(c, Color.White, .06f)
    return c
}

/** How much of the ink the part still to play has, on the glass. */
internal const val GLASS_TRACK = .18f

internal fun contrast(a: Color, b: Color): Float {
    val x = a.luminance() + .05f; val y = b.luminance() + .05f
    return maxOf(x, y) / minOf(x, y)
}

/** [ink] held back to [alpha], or as far as it still reads (3:1, for large text and icons) on [field]. */
fun quietInk(field: Color, ink: Color, alpha: Float = .60f): Color {
    var a = alpha
    while (a < 1f && contrast(ink.copy(alpha = a).compositeOver(field), field) < 3f) a += .04f
    return ink.copy(alpha = a.coerceAtMost(1f))
}

/** The unfilled part of a line: the field a third of the way to its ink. */
fun trackOn(field: Color, ink: Color = inkOn(field)): Color = lerp(field, ink, .30f)

/** A bright version of the field, light enough for black text on it and for itself on the dark pages. */
fun accentFrom(field: Color): Color {
    val hsl = rgbToHsl(field.red, field.green, field.blue)
    // A grey cover has no hue to brighten: warm white.
    if (hsl[1] < .10f) return Color(0xFFEDE8E1)
    val sat = hsl[1].coerceIn(.45f, .95f)
    var light = hsl[2].coerceIn(.58f, .80f)
    var out = Color.hsl(hsl[0], sat, light)
    // Blues and violets are dark for their lightness: lifted until they read (about 8:1 on the page).
    while (out.luminance() < .36f && light < .92f) { light += .02f; out = Color.hsl(hsl[0], sat, light) }
    return out
}

/** Hue (0..360), saturation and lightness (0..1). */
internal fun rgbToHsl(r: Float, g: Float, b: Float): FloatArray {
    val max = maxOf(r, g, b); val min = minOf(r, g, b); val d = max - min
    val l = (max + min) / 2f
    if (d == 0f) return floatArrayOf(0f, 0f, l)
    val s = d / (1f - kotlin.math.abs(2f * l - 1f))
    val h = when (max) { r -> ((g - b) / d).mod(6f); g -> (b - r) / d + 2f; else -> (r - g) / d + 4f } * 60f
    return floatArrayOf(h, s.coerceIn(0f, 1f), l)
}

/** One colour of a cover and how many of its pixels have it. */
data class Swatch(val rgb: Int, val pixels: Int)

/**
 * The colour a cover is remembered by: the one that covers much of it, with a strong preference
 * for real colour over grey, and against the near-black and near-white of borders and lettering.
 */
fun pickField(swatches: List<Swatch>): Color? {
    val total = swatches.sumOf { it.pixels }.toFloat()
    if (total <= 0f) return null
    return swatches.maxByOrNull { s ->
        val c = Color(s.rgb or (0xFF shl 24))
        val (_, sat, light) = rgbToHsl(c.red, c.green, c.blue)
        // Saturation says little of a very dark or very light colour: weighed by how visible it is.
        val chroma = sat * (1f - kotlin.math.abs(2f * light - 1f))
        val edge = if (light < .08f || light > .94f) .45f else 1f
        kotlin.math.sqrt(s.pixels / total) * (.25f + chroma) * edge
    }?.let { Color(it.rgb or (0xFF shl 24)) }
}

/** The look's colours for the song playing. */
object Seam {
    /** Nothing playing, or a cover not read yet. */
    val IDLE = Color(0xFF242126)

    /** The playing cover's colour. */
    var field by mutableStateOf(IDLE)
        internal set

    /** Read once per song. */
    var accent by mutableStateOf(Color(0xFFEDE8E1))
        private set

    private const val PREFS = "seam"
    private const val KEY_COVER_ACCENT = "accent_from_cover"

    /** Settings, accent: "From cover" (the default), or one of the fixed colours. */
    var accentFromCover by mutableStateOf(
        runCatching { Graph.app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_COVER_ACCENT, true) }.getOrDefault(true))
        private set

    fun setAccentFromCover(context: Context, value: Boolean) {
        accentFromCover = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_COVER_ACCENT, value).apply()
    }

    internal fun show(color: Color) {
        field = color
        accent = accentFrom(color)
    }

    /** The bottom bar is light: dark navigation icons. */
    var darkNavIcons by mutableStateOf(false)
    /** The open player answers for both bars itself, whatever is under it. null: closed. */
    var playerStatusIcons by mutableStateOf<Boolean?>(null)
    var playerNavIcons by mutableStateOf<Boolean?>(null)
}

/** Follows the playing cover. Once, at the root of the app. */
@Composable
fun SeamFollowsCover() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        snapshotFlow { Graph.currentSongState.coverUri.value }.distinctUntilChanged().collect { cover ->
            com.music.spotui.ui.components.SmallCovers.load(context, cover)
            if (cover.isBlank()) Seam.show(Seam.IDLE)
            // A late answer for the song before is dropped.
            else Palette().extractFieldFromCover(context, cover) { if (Graph.currentSongState.coverUri.value == cover) Seam.show(it) }
        }
    }
}

/** A field, its ink and the shades made from both. */
@Immutable
data class SeamColors(val field: Color, val ink: Color = inkOn(field)) {
    val track: Color
        get() = trackOn(this.field, ink)
    /** Secondary text: still readable at small sizes on a mid-tone field. */
    val soft: Color get() = ink.copy(alpha = .84f)
    /** What is off, or still to come. */
    val quiet: Color by lazy(LazyThreadSafetyMode.NONE) { quietInk(this.field, ink) }
}
