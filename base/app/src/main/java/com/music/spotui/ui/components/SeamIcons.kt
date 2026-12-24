package com.music.spotui.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** The player's glyphs, drawn for this app in one thin round line, the weight of the lettering. */
object SeamIcons {
    private const val THIN = 1.35f

    private class Part(val build: PathBuilder.() -> Unit, val width: Float, val solid: Boolean)

    private fun line(width: Float = THIN, build: PathBuilder.() -> Unit) = Part(build, width, false)

    private fun icon(name: String, vararg parts: Part): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            val ink = SolidColor(Color.Black)
            for (p in parts) path(
                fill = if (p.solid) ink else null, stroke = ink, strokeLineWidth = p.width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = p.build,
            )
        }.build()

    /** Drawn as in the mock-up, from its path data. */
    private fun drawn(name: String, data: String, solid: Boolean = false, more: String? = null): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            val ink = SolidColor(Color.Black)
            fun add(d: String, filled: Boolean, width: Float) = addPath(
                addPathNodes(d), fill = if (filled) ink else null, stroke = ink, strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
            add(data, solid, if (solid) 1f else THIN)
            more?.let { add(it, solid, if (solid) .3f else THIN) }
        }.build()

    val play = drawn("play", "M7 4.5v15L19.5 12z", solid = true)
    val pause = icon("pause", line(2f) { moveTo(8.6f, 5.5f); verticalLineTo(18.5f); moveTo(15.4f, 5.5f); verticalLineTo(18.5f) })
    val previous = drawn("previous", "M19 5v14L8 12zM5 5v14", solid = true)
    val next = drawn("next", "M5 5v14l11-7zM19 5v14", solid = true)

    private const val CROSSING = "M3 7h3c5 0 7 10 12 10h3M3 17h3c1.8 0 3-1.2 4-2.8M14 9.5C15 8 16.3 7 18 7h3M18.5 4 21.5 7l-3 3M18.5 14l3 3-3 3"
    val shuffle = drawn("shuffle", CROSSING)

    private const val LOOP = "M4 12V9a3 3 0 0 1 3-3h13M20 12v3a3 3 0 0 1-3 3H4M17 3l3 3-3 3M7 15l-3 3 3 3"
    val repeat = drawn("repeat", LOOP)
    /** This song for good. */
    val repeatOne = drawn("repeatOne", LOOP, more = "M10.9 10.4l1.6-.9v5")
    /** One more time: "1x". */
    val repeatOnce = drawn("repeatOnce", LOOP, more = "M8.3 10.4l1.4-.8v4.8M12.6 10.8l3 3M15.6 10.8l-3 3")

    // Where the sound comes out.
    val phone = drawn("phone", "M8.5 3h7A1.5 1.5 0 0 1 17 4.5v15a1.5 1.5 0 0 1-1.5 1.5h-7A1.5 1.5 0 0 1 7 19.5v-15A1.5 1.5 0 0 1 8.5 3zM11 18.2h2")
    val headphones = drawn("headphones", "M4 16v-3.5a8 8 0 0 1 16 0V16M4 14.5h2A1.5 1.5 0 0 1 7.5 16v3A1.5 1.5 0 0 1 6 20.500H5.500A1.5 1.5 0 0 1 4 19zM20 14.5h-2a1.500 1.500 0 0 0-1.500 1.500v3a1.500 1.500 0 0 0 1.500 1.500h.500A1.500 1.500 0 0 0 20 19z")
    val earbuds = drawn("earbuds", "M9.500 11.500V19a1.500 1.500 0 0 1-3 0v-6.700A4 4 0 1 1 9.500 11.500M14.500 11.500V19a1.500 1.500 0 0 0 3 0v-6.700A4 4 0 1 0 14.500 11.500")
    val speaker = drawn("speaker", "M7.500 3h9A1.500 1.500 0 0 1 18 4.500v15a1.500 1.500 0 0 1-1.500 1.500h-9A1.500 1.500 0 0 1 6 19.500v-15A1.500 1.500 0 0 1 7.500 3zM12 11a3.500 3.500 0 1 0 0 7 3.500 3.500 0 0 0 0-7zM12 6.500h.01")
    val car = drawn("car", "M4 17v-4.500l2-5.500A1.500 1.500 0 0 1 7.400 6h9.200A1.500 1.500 0 0 1 18 7l2 5.500V17zM4.300 12h15.400M5.500 17v2M18.500 17v2M7.500 14.500h.01M16.500 14.500h.01")
    val tv = drawn("tv", "M4.500 5h15A1.500 1.500 0 0 1 21 6.500v9a1.500 1.500 0 0 1-1.500 1.500h-15A1.500 1.500 0 0 1 3 15.500v-9A1.500 1.500 0 0 1 4.500 5zM8.500 20h7")
    val computer = drawn("computer", "M6 5h12a1 1 0 0 1 1 1v9H5V6a1 1 0 0 1 1-1zM2.500 18.500h19")
    val usb = drawn("usb", "M12 20.500V4M9.500 6.500 12 3.500l2.500 3M12 16.500l-4.500-3V10.500M12 14l4.500-3V8.500M7.500 9.500h.01M16.500 7.500h.01")
    val bluetooth = drawn("bluetooth", "M7 8l10 8-5 4.500v-17L17 8 7 16")

    /** Sleep timer: a moon. */
    val sleep = drawn("sleep", "M20 14.2A8.3 8.3 0 1 1 9.8 4a6.600 6.600 0 0 0 10.2 10.2z")
    val share = drawn("share", "M12 15V3M7.5 7 12 3l4.5 4M5 12v8h14v-8")
    val queue = drawn("queue", "M4 6h16M4 12h16M4 18h9")
    val more = icon("more", line(2.6f) { moveTo(12f, 5f); lineTo(12.01f, 5f); moveTo(12f, 12f); lineTo(12.01f, 12f); moveTo(12f, 19f); lineTo(12.01f, 19f) })
    val back = drawn("back", "m15 5-7 7 7 7")
    val down = drawn("down", "m5 9 7 7 7-7")
    val plus = drawn("plus", "M12 5v14M5 12h14")
    val check = drawn("check", "m5 13 4.5 4.5L19 7")
}
