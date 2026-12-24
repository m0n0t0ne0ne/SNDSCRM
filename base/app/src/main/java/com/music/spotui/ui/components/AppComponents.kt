package com.music.spotui.ui.components

import com.music.spotui.ui.theme.tone
import com.music.spotui.ui.theme.AppText

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.basicMarquee
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.CrossFade
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import app.myspoti.engine.R
import com.music.spotui.data.preferences.addLikedSongId
import com.music.spotui.data.preferences.isSongLiked
import com.music.spotui.data.preferences.removeLikedSongId
import com.music.spotui.di.Palette
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.GridBackground
import com.music.spotui.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

/**
 * Loading placeholder, as in the official app: static grey shapes of the page to
 * come, no spinner. Shown only if loading lasts (cached pages appear without it),
 * and never animated (no frames spent while waiting).
 */
@Composable
fun Loader(kind: SkeletonKind = SkeletonKind.List) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); visible = true }
    Column(
        Modifier
            .fillMaxSize()
            .background(Color(AppBackground.toArgb()))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (!visible) return@Column
        val tile = tone(0xFF242424)
        val line = tone(0xFF2A2A2A)
        when (kind) {
            SkeletonKind.Home -> {
                repeat(4) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(2) { Box(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(6.dp)).background(tile)) }
                    }
                }
                repeat(2) {
                    Box(Modifier.padding(top = 24.dp, bottom = 12.dp).width(180.dp).height(18.dp).clip(RoundedCornerShape(6.dp)).background(line))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(3) { Box(Modifier.size(140.dp).clip(RoundedCornerShape(6.dp)).background(tile)) }
                    }
                }
            }
            SkeletonKind.Header -> {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 24.dp, bottom = 20.dp).size(220.dp).clip(RoundedCornerShape(6.dp)).background(tile))
                Box(Modifier.width(200.dp).height(22.dp).clip(RoundedCornerShape(6.dp)).background(line))
                Box(Modifier.padding(top = 10.dp, bottom = 20.dp).width(120.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(line))
                SkeletonRows(tile, line, 6)
            }
            SkeletonKind.List -> SkeletonRows(tile, line, 9)
        }
    }
}

enum class SkeletonKind { List, Home, Header }

/**
 * Rows of grey shapes for a list that is loading, inside a page already drawn (a search, a
 * profile's lists): the same static placeholder as [Loader], without taking the whole screen.
 * [round] draws circles (people) instead of covers.
 */
@Composable
fun SkeletonList(count: Int = 6, round: Boolean = false, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); visible = true }
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (!visible) return@Column
        if (round) repeat(count) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape).background(tone(0xFF242424)))
                Box(Modifier.padding(start = 12.dp).width(150.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(tone(0xFF2A2A2A)))
            }
        } else SkeletonRows(tone(0xFF242424), tone(0xFF2A2A2A), count)
    }
}

/** Lyrics loading: lines of grey bars of varied widths, in the lyrics' own colour. */
@Composable
fun SkeletonLyrics(color: Color, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); visible = true }
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
        if (!visible) return@Column
        for (w in floatArrayOf(0.85f, 0.6f, 0.75f, 0.5f, 0.9f, 0.65f, 0.7f, 0.45f)) {
            Box(Modifier.padding(vertical = 9.dp).fillMaxWidth(w).height(22.dp).clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.18f)))
        }
    }
}

@Composable
private fun SkeletonRows(tile: Color, line: Color, count: Int) {
    repeat(count) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)).background(tile))
            Column(Modifier.padding(start = 12.dp)) {
                Box(Modifier.width(170.dp).height(14.dp).clip(RoundedCornerShape(6.dp)).background(line))
                Box(Modifier.padding(top = 8.dp).width(110.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(line))
            }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun MiniPlayer(colors: com.music.spotui.ui.theme.SeamColors, line: Color) {
    val vm : PlayerViewModel = viewModel()
    val songTitle = vm.currentSongTitle.value
    val songSinger = vm.currentSongSinger.value
    val songCoverUri = vm.currentSongCoverUri.value
    val songPlayingState = vm.currentSongPlayingState.value
    val songId = vm.currentSongId.value
    val np by SongPlayer.nowPlaying
    val context = LocalContext.current
    // A29: where the sound goes when it is not this phone's speaker. rememberAudioRoute
    // follows devices coming and going, so plugging a headset or getting in the car
    // updates the label without the screen reopening.
    val route = rememberAudioRoute()
    val routeLabel = route.label()

    // The colours other screens ask for, read ahead: they open already tinted.
    LaunchedEffect(songCoverUri) {
        if (songCoverUri.isNotBlank()) {
            Palette().extractFirstColorFromImageUrl(context, songCoverUri) { }
            Palette().extractSecondColorFromCoverUrl(context, songCoverUri) { }
        }
    }

    // The big cover the player will open on, loaded now: it is then read from Glide's caches.
    LaunchedEffect(songCoverUri) {
        if (songCoverUri.isBlank()) return@LaunchedEffect
        com.bumptech.glide.Glide.with(context).load(songCoverUri).preload()
    }

    // The next song, made ready while this one plays, so a skip shows it whole at once: its big
    // cover (on storage, not in memory) and its colour. After the current song's own loads.
    LaunchedEffect(np.next?.spotifyTrackId) {
        val next = np.next ?: return@LaunchedEffect
        kotlinx.coroutines.delay(2_500)
        if (next.coverUri.isNotBlank()) {
            com.bumptech.glide.Glide.with(context).downloadOnly().load(next.coverUri).submit()
            Palette().extractFirstColorFromImageUrl(context, next.coverUri) { }
            Palette().extractFieldFromCover(context, next.coverUri) { }
            Palette().extractSecondColorFromCoverUrl(context, next.coverUri) { }
        }
    }

    // The thin bar moves ~2 px/s: 4 ticks a second look identical to 20.
    // Covered by the full player: no ticks (they redrew the whole window under it).
    val frame = rememberFrameClock(songPlayingState && !com.music.spotui.ui.navigation.PlayerSheet.open.value, fps = 4)

    // Swipe the track info left/right to change track: [previous, current, next].
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = 1, pageCount = { 3 })
    LaunchedEffect(songId) { if (pager.currentPage != 1) pager.scrollToPage(1) }
    val playingId by androidx.compose.runtime.rememberUpdatedState(songId)
    LaunchedEffect(pager) {
        androidx.compose.runtime.snapshotFlow { pager.settledPage }.collect { page ->
            if (page == 1) return@collect
            val swipedFrom = playingId
            when (page) {
                2 -> SongPlayer.swipeNext()
                0 -> SongPlayer.swipePrevious()
            }
            // Reported: after a swipe back the card showed the song before while the same song
            // kept playing (Spotify restarted it, or an ad was due). The song did not change, so
            // nothing brought the card back: it now returns to the song that plays.
            launch {
                kotlinx.coroutines.delay(SWIPE_SETTLE_MS)
                if (pager.settledPage != 1 && playingId == swipedFrom) pager.animateScrollToPage(1)
            }
        }
    }

    val sheet = com.music.spotui.ui.navigation.PlayerSheet
    val density = androidx.compose.ui.platform.LocalDensity.current
    val ink = colors.ink
    val soft = colors.soft
    Box(
        Modifier
            .fillMaxWidth()
            .height(SongRow)
            // Where the full player rises from and sinks back to.
            .onGloballyPositioned { sheet.miniTop = it.boundsInWindow().top }
            // Pulled up, the player comes with the finger.
            .draggable(
                orientation = androidx.compose.foundation.gestures.Orientation.Vertical,
                state = androidx.compose.foundation.gestures.rememberDraggableState { dy -> sheet.dragBy(dy) },
                onDragStarted = { sheet.dragStart() },
                onDragStopped = { v -> sheet.dragEnd(v, with(density) { 600.dp.toPx() }) },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onClickLabel = stringResource(R.string.open_player),
            ) { sheet.show() },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.pager.HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                val s = when (page) { 0 -> np.prev; 2 -> np.next; else -> null }
                // T4: during an ad break the page publishes no track, so the song before it
                // would sit in the mini player; an explicit ad state is shown instead.
                val adPlaying = com.music.spotui.di.SongPlayer.adPlaying
                // A song change that is no swipe (the end of a song, a skip from the player or
                // the notification) crossfades instead of swapping in one frame. After a swipe the
                // new song is already on screen (the page swiped to): no fade then, or the page
                // jumped back to would show the old song fading out.
                val shown = MiniSong(s?.title ?: songTitle, s?.singer ?: songSinger, s?.coverUri ?: songCoverUri)
                androidx.compose.animation.Crossfade(
                    targetState = shown,
                    animationSpec = androidx.compose.animation.core.tween(if (page == 1 && pager.currentPage == 1) 220 else 0),
                    label = "miniSong",
                ) { m ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        GlideImage(
                            transition = CrossFade,
                            // The art stays whole: only its last few dp, to the right and down to the tabs, blend into the glass.
                            modifier = Modifier.size(width = 66.dp, height = SongRow).fadingEnds(top = 0f, bottom = .15f).fadingSide(toRight = true, clear = .82f),
                            model = m.cover,
                            contentScale = ContentScale.Crop,
                            failure = placeholder(R.drawable.placeholder),
                            loading = placeholder(R.drawable.placeholder),
                            contentDescription = "",
                        )
                        val remote = SongPlayer.activeDevice.value
                        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                            Text(
                                if (adPlaying && remote == null) stringResource(R.string.ad_playing) else m.title,
                                color = ink, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            if (remote != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                // Playing on another device: its name.
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = stringResource(R.string.playing_on), tint = ink, modifier = Modifier.size(14.dp))
                                Text(remote.name, color = ink, fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                            } else if (!adPlaying) Row(verticalAlignment = Alignment.CenterVertically) {
                                // The artist yields the width: the output's name stays whole.
                                Text(
                                    m.singer, color = soft, fontSize = 14.sp, lineHeight = 17.sp,
                                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                // The extension the sound comes from, discreet, as the output's name.
                                playingExtensionName()?.let { name ->
                                    Text(" · $name", color = soft, fontSize = 12.sp, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 110.dp))
                                }
                                if (routeLabel != null) {
                                    Icon(
                                        imageVector = route.look.icon,
                                        contentDescription = stringResource(R.string.playing_on),
                                        tint = soft, modifier = Modifier.padding(start = 6.dp).size(13.dp),
                                    )
                                    Text(routeLabel, color = soft, fontSize = 12.sp, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(start = 3.dp).widthIn(max = 110.dp))
                                }
                            }
                        }
                    }
                }
            }
            PlayPauseIcon(
                playing = songPlayingState,
                contentDescription = if (songPlayingState) stringResource(R.string.content_description_pause_button) else stringResource(R.string.content_description_play_button),
                tint = ink,
                modifier = Modifier
                    .pressable(0.9f) {
                        if (songPlayingState) SongPlayer.pause() else SongPlayer.play()
                        vm.updateSongState(songCoverUri, songTitle, songSinger, !songPlayingState, songId, vm.currentSongIndex.value, vm.currentSongAlbum.value)
                    }
                    // The whole square is the tap target; the glyph sits inside it.
                    .size(SongRow)
                    .padding(16.dp),
            )
        }
        // The song's progress: a hairline along the top, drawn from the engine clock in a layer of
        // its own (a tick re-records two rectangles, not the row).
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(SeamLine).graphicsLayer()) {
            frame.value
            drawRect(colors.ink, alpha = com.music.spotui.ui.theme.GLASS_TRACK)
            drawRect(line, size = size.copy(width = size.width * playedFraction()))
        }
    }
}

/** Height of the bar's song row. */
private val SongRow = 54.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSlider(
    modifier: Modifier = Modifier,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    colors: SliderColors = SliderDefaults.colors(),
) {
    Box(
        //contentAlignment = Alignment.BottomEnd,
        modifier = Modifier
            .fillMaxWidth()
            .height(0.dp)

    ) {

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
        )
    }
}


@Composable
fun Snackbar(showMessage : String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(AppText),
        contentAlignment = Alignment.Center
    ){
        Text(
            fontWeight = FontWeight.W500,
            fontSize = 14.sp,
            color = com.music.spotui.ui.theme.AppBackground,
            text = showMessage
        )
    }
}


/** What the mini player shows of a song: the crossfade's key, so the old one fades with its own text. */
private data class MiniSong(val title: String, val singer: String, val cover: String)

/** How long a swipe waits for the song to change before the card goes back to the one playing. */
internal const val SWIPE_SETTLE_MS = 3_000L
