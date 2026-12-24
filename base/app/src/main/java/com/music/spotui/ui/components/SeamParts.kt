package com.music.spotui.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppSans
import com.music.spotui.ui.theme.AppSansTitle
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.SeamColors
import kotlin.math.roundToInt

/** Thickness of a progress line at rest. */
val SeamLine = 2.dp
/** Side margins of the airy pages. */
val PageMargin = 24.dp

/**
 * The seek bar: a hairline the full width of the screen, so the longest track there is to drag,
 * thicker under the finger. The elapsed time travels under it with the playhead, the length waits at
 * the right. [clock] turns a fraction into the time shown.
 */
@Composable
fun SeamSeekBar(
    fraction: () -> Float,
    clock: (Float) -> String,
    total: String,
    colors: SeamColors,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
    onTotalClick: (() -> Unit)? = null,
) {
    val description = stringResource(R.string.playback_seek_description)
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val nowStyle = remember(colors) {
        TextStyle(fontFamily = AppSans, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = colors.ink, fontFeatureSettings = "tnum")
    }
    val totalStyle = remember(colors) { nowStyle.copy(fontWeight = FontWeight.Normal, color = colors.soft) }
    val drag by rememberUpdatedState(onDrag)
    val release by rememberUpdatedState(onRelease)
    val totalClick by rememberUpdatedState(onTotalClick)
    // Whole percents, read only in semantics: playback ticks recompose nothing.
    val percent = remember(fraction) {
        derivedStateOf { fraction().let { if (it.isFinite()) (it.coerceIn(0f, 1f) * 100f).roundToInt() / 100f else 0f } }
    }
    val currentClock by rememberUpdatedState(clock)
    var width by remember { mutableFloatStateOf(1f) }
    var held by remember { mutableStateOf(false) }
    val thick = androidx.compose.animation.core.animateDpAsState(if (held) 8.dp else SeamLine, tween(150), label = "seekLine")
    Canvas(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            // Its own layer: a tick re-records the line, not the cover above it.
            .graphicsLayer()
            .semantics {
                contentDescription = description
                stateDescription = currentClock(percent.value)
                progressBarRangeInfo = ProgressBarRangeInfo(percent.value, 0f..1f)
                setProgress { requested ->
                    if (!requested.isFinite()) return@setProgress false
                    drag(requested.coerceIn(0f, 1f)); release(); true
                }
            }
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { held = true; tryAwaitRelease(); held = false }) { o ->
                    val onTotal = totalClick
                    if (onTotal != null && o.y > 18.dp.toPx() && o.x > width - 88.dp.toPx()) onTotal()
                    else { drag((o.x / width).coerceIn(0f, 1f)); release() }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> held = true; drag((o.x / width).coerceIn(0f, 1f)) },
                    onDragEnd = { held = false; release() },
                    onDragCancel = { held = false; release() },
                ) { change, _ -> change.consume(); held = true; drag((change.position.x / width).coerceIn(0f, 1f)) }
            },
    ) {
        val f = fraction().let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
        val h = thick.value.toPx()
        // Grows both ways from where it lies.
        val y = 11.dp.toPx() - h / 2
        drawRect(colors.track, Offset(0f, y), Size(size.width, h))
        drawRect(colors.ink, Offset(0f, y), Size(size.width * f, h))
        val margin = PageMargin.toPx()
        val top = 19.dp.toPx()
        val time = measurer.measure(clock(f), nowStyle, maxLines = 1)
        // From margin to margin: never cut by the screen's edge.
        val x = margin + (size.width - margin * 2 - time.size.width) * f
        drawText(time, topLeft = Offset(x, top))
        val end = measurer.measure(total, totalStyle, maxLines = 1)
        val endX = size.width - margin - end.size.width
        // Makes way for the time played.
        val room = ((endX - (x + time.size.width)) / 24.dp.toPx()).coerceIn(0f, 1f)
        if (room > 0f) drawText(end, topLeft = Offset(endX, top), alpha = room * colors.soft.alpha)
    }
}

/** A song's title: large and light, over two lines when it needs them. It never scrolls; it shrinks only when even that won't do. */
@Composable
fun SeamTitle(text: String, color: Color, modifier: Modifier = Modifier) {
    var size by remember(text) { mutableFloatStateOf(29f) }
    var ready by remember(text) { mutableStateOf(false) }
    Text(
        text = text, color = color, fontFamily = AppSansTitle,
        fontSize = size.sp, lineHeight = (size * 1.15f).sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        // Not drawn until its size is settled: no flash of the too-big text.
        modifier = modifier.drawWithContent { if (ready) drawContent() },
        onTextLayout = {
            if (it.hasVisualOverflow && size > 21f) size = (size * .92f).coerceAtLeast(21f) else ready = true
        },
    )
}

/** A filter: a word, the chosen one brighter and a little heavier. */
@Composable
fun SeamChip(label: String, selected: Boolean, modifier: Modifier = Modifier, quiet: Color = AppMuted, onClick: () -> Unit) {
    val ink by animateColorAsState(if (selected) AppText else quiet, tween(160), label = "chip")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .height(48.dp)
            .padding(horizontal = 11.dp),
    ) { Text(label, color = ink, fontSize = 16.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal, maxLines = 1) }
}

/** The song playing, as a share of its length. For draw lambdas. */
fun playedFraction(): Float {
    val d = SongPlayer.getDuration()
    return if (d > 0) (SongPlayer.getCurrentPosition().toFloat() / d).coerceIn(0f, 1f) else 0f
}

/** A row of the song playing: a hairline along its foot, filled as it plays. */
@Composable
fun Modifier.playingRow(playing: Boolean): Modifier {
    val frame = rememberFrameClock(playing && !com.music.spotui.ui.navigation.PlayerSheet.open.value, fps = 2)
    val ink = AppText
    return this.graphicsLayer().drawBehind {
        frame.value
        val h = SeamLine.toPx()
        drawRect(ink.copy(alpha = .22f), Offset(0f, size.height - h), Size(size.width, h))
        drawRect(ink, Offset(0f, size.height - h), Size(size.width * playedFraction(), h))
    }
}

/**
 * A whole list as one line, a block per song as long as the song: the songs before the one playing
 * are filled, that one fills as it plays. Many songs share a block rather than thin out to nothing.
 */
@Composable
fun ListStripe(durationsMs: List<Int>, current: Int, playing: Boolean, colors: SeamColors, modifier: Modifier = Modifier) {
    val frame = rememberFrameClock(playing && current >= 0, fps = 2)
    val blocks = remember(durationsMs) { stripeBlocks(durationsMs) }
    Canvas(modifier.fillMaxWidth().height(3.dp).graphicsLayer()) {
        frame.value
        if (blocks.isEmpty()) return@Canvas
        val gap = 2.dp.toPx()
        val room = size.width - gap * (blocks.size - 1)
        val total = blocks.sumOf { it.weight.toDouble() }.toFloat()
        var x = 0f
        for (b in blocks) {
            val w = room * b.weight / total
            drawRect(colors.track, Offset(x, 0f), Size(w, size.height))
            val done = when {
                current < 0 || current < b.first -> 0f
                current > b.last -> 1f
                else -> (current - b.first + playedFraction()) / (b.last - b.first + 1)
            }
            if (done > 0f) drawRect(colors.ink, Offset(x, 0f), Size(w * done, size.height))
            x += w + gap
        }
    }
}

/** Songs [first]..[last] of a list, drawn as one block of [ListStripe]. */
internal data class StripeBlock(val first: Int, val last: Int, val weight: Float)

internal fun stripeBlocks(durationsMs: List<Int>, most: Int = 48): List<StripeBlock> {
    if (durationsMs.isEmpty()) return emptyList()
    // A length Spotify did not give counts as an ordinary song.
    val known = durationsMs.filter { it > 0 }
    val usual = if (known.isEmpty()) 1f else known.average().toFloat()
    val per = (durationsMs.size + most - 1) / most
    return durationsMs.indices.chunked(per).map { ix ->
        StripeBlock(ix.first(), ix.last(), ix.sumOf { i -> (durationsMs[i].takeIf { it > 0 }?.toFloat() ?: usual).toDouble() }.toFloat())
    }
}
