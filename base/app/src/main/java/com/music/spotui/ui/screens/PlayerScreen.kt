package com.music.spotui.ui.screens

import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.positionChange
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import com.music.spotui.ui.components.SeamIcons
import com.music.spotui.ui.components.dissolving
import com.music.spotui.ui.components.reflected
import com.music.spotui.ui.components.pressable
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.vectorResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.myspoti.power.EnergySettings
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.CrossFade
import com.bumptech.glide.integration.compose.GlideImage
import app.myspoti.engine.R
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.data.preferences.addLikedSongId
import com.music.spotui.data.preferences.getLikedSongIds
import com.music.spotui.data.preferences.getSongsByIds
import com.music.spotui.data.preferences.isSongLiked
import com.music.spotui.data.preferences.removeLikedSongId
import com.music.spotui.di.Palette
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.Snackbar
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.viewmodel.PlayerViewModel
import com.music.spotui.ui.viewmodel.confirmedTrackIdForDisplay
import com.music.spotui.ui.viewmodel.confirmedTrackIdFromUri
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalGlideComposeApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(navController: NavController) {
    val playerViewModel : PlayerViewModel = viewModel()
    val songTitle = playerViewModel.currentSongTitle.value
    val songSinger = playerViewModel.currentSongSinger.value
    val songCoverUri = playerViewModel.currentSongCoverUri.value
    val songPlayingState = playerViewModel.currentSongPlayingState.value
    val audioBuffering = SongPlayer.isBuffering
    // T4: the page shows no track during an ad break; an explicit ad state is shown instead.
    val adPlaying = SongPlayer.adPlaying
    val songId = playerViewModel.currentSongId.value
    val context = LocalContext.current
    val energy by EnergySettings.state.collectAsStateWithLifecycle()
    // Liked state is Spotify's (LibraryAPI), pushed by the engine.
    val isLiked = playerViewModel.likeState
    val titleScope = androidx.compose.runtime.rememberCoroutineScope()
    var showMenu by rememberSaveable { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var showSavedIn by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }
    if (showSleep) com.music.spotui.ui.components.SleepTimerSheet { showSleep = false }
    if (showDevices) com.music.spotui.ui.components.DevicesSheet { showDevices = false }
    if (showQueue) com.music.spotui.ui.components.QueueSheet(
        // B26: the list's own name (the page's label is blank for some lists), not the album's.
        contextName = playerContextName(playerViewModel),
        onDismiss = { showQueue = false },
    )

    BackHandler(enabled = showLyrics) {
        showLyrics = false
    }
    if (showMenu) {
        PlayerOptionsSheet(
            navController = navController,
            playerViewModel = playerViewModel,
            context = context,
            isLiked = isLiked,
            onDismiss = { showMenu = false },
            onOpenQueue = { showQueue = true },
        )
    }

    if (showSavedIn) {
        playerViewModel.queue.value.firstOrNull { it.id == songId }?.let { track ->
            com.music.spotui.ui.components.SavedInSheet(
                song = track,
                context = context,
                onDismiss = { showSavedIn = false },
                onLikedChanged = { isLiked.value = it },
            )
        } ?: run { showSavedIn = false }
    }


    // The cover's own colour (the bottom bar's too), until the cover's reflection is there.
    var fieldTarget by remember { mutableStateOf(Palette.cachedField(songCoverUri) ?: com.music.spotui.ui.theme.Seam.field) }
    LaunchedEffect(songCoverUri) {
        if (songCoverUri.isNotBlank()) Palette().extractFieldFromCover(context, songCoverUri) { fieldTarget = it }
    }
    val field by androidx.compose.animation.animateColorAsState(fieldTarget, androidx.compose.animation.core.tween(350), label = "field")

    val shuffle = playerViewModel.shuffleState.value
    val repeat = playerViewModel.repeatState.value
    val queueSongs = playerViewModel.queue.value
    val np by SongPlayer.nowPlaying
    val currentTrack = queueSongs.firstOrNull { it.id == songId }
    val actualTrackId = confirmedTrackIdFromUri(np.uri)
    val displayedTrackId = confirmedTrackIdForDisplay(np.uri, songId)
    // The artists are looked up ahead: a tap on the artist line opens the page (or the choice) at once.
    LaunchedEffect(displayedTrackId) { com.music.spotui.ui.components.ArtistChooser.prefetch(displayedTrackId) }

    // Smooth progress: redrawn every frame from the engine clock (see SpotifySeekBar).
    // As many ticks as the knob has pixels to move: ~5 a second on a 3-minute song, up to 15 on
    // a short one. Each tick redraws the whole window, so 15 on every song was ~3x the work for
    // steps nobody can see.
    val barFps = run {
        val d = SongPlayer.getDuration()
        val widthPx = context.resources.displayMetrics.widthPixels
        if (d > 0) (widthPx * 1000L / d).toInt().coerceIn(4, 15) else 15
    }
    val frame = com.music.spotui.ui.components.rememberFrameClock(songPlayingState && !audioBuffering, fps = barFps)

    // ── Swipe the artwork to change track: [previous, current, next] from Spotify ──
    val artworkPagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    LaunchedEffect(songId) {
        if (artworkPagerState.currentPage != 1) artworkPagerState.scrollToPage(1)
    }
    // Only a swipe changes track: the pager also lands on another page by itself when it is
    // laid out again at another size (the clip going full screen turns the phone landscape),
    // which skipped the song.
    var artworkSwiped by remember { mutableStateOf(false) }
    LaunchedEffect(artworkPagerState) {
        artworkPagerState.interactionSource.interactions.collect {
            if (it is androidx.compose.foundation.interaction.DragInteraction.Start) artworkSwiped = true
        }
    }
    val playingId by androidx.compose.runtime.rememberUpdatedState(songId)
    LaunchedEffect(artworkPagerState) {
        snapshotFlow { artworkPagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                if (page == 1) return@collect
                if (!artworkSwiped) { artworkPagerState.scrollToPage(1); return@collect }
                artworkSwiped = false
                val swipedFrom = playingId
                when (page) {
                    2 -> SongPlayer.swipeNext()
                    0 -> SongPlayer.swipePrevious()
                }
                // The song did not change (a restart, an ad due): the cover goes back to the one playing.
                launch {
                    kotlinx.coroutines.delay(com.music.spotui.ui.components.SWIPE_SETTLE_MS)
                    if (artworkPagerState.settledPage != 1 && playingId == swipedFrom) artworkPagerState.animateScrollToPage(1)
                }
            }
    }

LaunchedEffect(Unit) { SongPlayer.refreshLikedIfStale() }
    val settled by com.music.spotui.ui.navigation.LocalPageSettled.current
    // Pulled down from the top, the player closes, like the back button (issue #4).
    val pullToClose = com.music.spotui.ui.components.rememberPullToDismiss { com.music.spotui.ui.navigation.PlayerSheet.close() }
    pullToClose.enabled = !showLyrics
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier
            .graphicsLayer { translationY = pullToClose.offset }
            .fillMaxSize()
            .background(field)
    ) {
        // The window's height (the inner constraints below shadow `maxHeight`) and the status
        // bar's, to size the page item itself: a LazyColumn item cannot ask for "parent minus x".
        val pageHeight = maxHeight
        val navBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val wide = maxWidth > 600.dp && maxWidth > maxHeight
        val contentWidth = if (wide) maxWidth.coerceAtMost(520.dp) else maxWidth
        // The cover fills the top of the screen, down to the title where there is room: a little
        // taller than wide, so it loses a strip on each side. A short screen lets the title lie on
        // its dissolved foot rather than shrink it.
        val artWidth = if (wide) contentWidth else maxWidth
        val narrowArt = artWidth < maxWidth
        val artHeight = minOf(
            artWidth * 1.32f, maxOf(maxHeight - PLAYER_CONTROLS_DP.dp - navBottom, minOf(artWidth, maxHeight * .58f)))
        // Under the cover, its own colours upside down.
        val reflection = com.music.spotui.ui.components.rememberReflection(
            cover = songCoverUri, next = np.next?.coverUri,
            artAspect = artHeight / artWidth, pageAspect = maxHeight / maxWidth, seam = (artHeight / maxHeight).coerceIn(.1f, 1f))
        // One ink on it, and one for the header, which is on the cover's top.
        val colors = com.music.spotui.ui.theme.SeamColors(reflection?.field ?: field, reflection?.ink ?: com.music.spotui.ui.theme.inkOn(fieldTarget))
        val topInk = reflection?.topInk ?: colors.ink
        // The system's icons follow those inks once the player covers the screen, whatever the page
        // under it asked for.
        val darkIcons = colors.ink != Color.White
        val darkTopIcons = topInk != Color.White
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        androidx.compose.runtime.DisposableEffect(settled, darkIcons, darkTopIcons) {
            com.music.spotui.ui.theme.Seam.playerStatusIcons = if (settled) darkTopIcons else null
            com.music.spotui.ui.theme.Seam.playerNavIcons = if (settled) darkIcons else null
            onDispose {
                com.music.spotui.ui.theme.Seam.playerStatusIcons = null
                com.music.spotui.ui.theme.Seam.playerNavIcons = null
            }
        }
        // The content comes in after the sheet's background (see PlayerOverlay).
        val reveal = com.music.spotui.ui.navigation.LocalPlayerReveal.current
        val revealShift = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
        val pagePx = with(androidx.compose.ui.platform.LocalDensity.current) { pageHeight.toPx() }
        Box(Modifier.fillMaxSize().reflected(reflection) {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else pagePx
        })
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { val r = reveal(); alpha = r; translationY = (1f - r) * revealShift }
                .nestedScroll(pullToClose.connection),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        item {
        // Sized from the real space (foldables, tablets), not the screen: wide windows centre
        // the content in a capped column and the cover fits both the width and the height.
        androidx.compose.foundation.layout.BoxWithConstraints(
            // The whole screen, art up to behind the clock; the lyrics card comes with a scroll.
            modifier = Modifier.height(pageHeight.coerceAtLeast(300.dp)).fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
        // A clear upward drag on the artwork opens the lyrics (observed on the initial pass, never
        // consumed, so the pager and the pull-to-close keep working).
        Box(modifier = Modifier.width(artWidth).height(artHeight).pointerInput(Unit) {
            val threshold = 80.dp.toPx()
            // A deliberate flick, judged on release: an upward drag that crosses the threshold in
            // under [maxMs]. Reported bug: scrolling up through the player opened the lyrics —
            // that gesture crosses a distance threshold too, but never that fast, so distance
            // alone was not a gesture.
            val maxMs = 350L
            while (true) awaitPointerEventScope {
                val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                var dx = 0f
                var dy = 0f
                while (true) {
                    val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    val d = change.positionChange()
                    dx += d.x; dy += d.y
                    if (!change.pressed) {
                        val quick = change.uptimeMillis - down.uptimeMillis <= maxMs
                        if (quick && -dy > threshold && -dy > kotlin.math.abs(dx) * 2f) showLyrics = true
                        break
                    }
                }
            }
        }) {
            androidx.compose.runtime.key("artwork") {
                // Laid out again (landscape), the pager can come back on a neighbour, which showed
                // another song's cover over the song playing. It opens on the song playing.
                LaunchedEffect(songId) {
                    if (artworkPagerState.currentPage != 1) { artworkSwiped = false; artworkPagerState.scrollToPage(1) }
                }
                HorizontalPager(
                    state = artworkPagerState,
                    modifier = Modifier.fillMaxSize().dissolving(reflection?.topField ?: field, sides = narrowArt),
                ) { page ->
                    val cover = when (page) {
                        0 -> np.prev?.coverUri
                        2 -> np.next?.coverUri
                        else -> null
                    } ?: songCoverUri
                    GlideImage(
                        transition = CrossFade,
                        modifier = Modifier.fillMaxSize(),
                        model = app.myspoti.host.android.Covers.large(cover),
                        contentScale = ContentScale.Crop,
                        contentDescription = "")
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(contentWidth)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayerTopBar(
                navController,
                onMenuClick = { showMenu = true },
                np = np,
                fallbackName = playerViewModel.currentSongAlbum.value,
                ink = topInk,
            )
            // Whatever height is left goes to the art above the title; the controls keep theirs.
            Spacer(Modifier.weight(1f))

            PlayerInfo(
                colors = colors,
                songTitle = songTitle,
                songSinger = songSinger,
                explicit = np.explicit || currentTrack?.explicit == true,
                liked = isLiked.value,
                onLikeClick = { playerViewModel.updateLikeState(!isLiked.value) },
                likeSong = { nowPlayingSong(playerViewModel) },
                adPlaying = adPlaying,
                onTitleClick = {
                    // A radio's tracks may come without their album: asked from the track, else
                    // by the album's name (the album page resolves it).
                    val albumId = np.albumUri.substringAfterLast(":").ifBlank { nowPlayingSong(playerViewModel).albumId }
                    val albumName = playerViewModel.currentSongAlbum.value
                    if (albumId.isNotBlank()) navController.navigate(albumRoute(albumName, songSinger, albumId))
                    else {
                        val trackId = SongPlayer.currentTrackId
                        titleScope.launch {
                            val resolved = if (trackId.isBlank()) "" else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                runCatching { app.myspoti.host.android.MyspotiRuntime.api.catalog.track("spotify:track:$trackId").album?.uri }
                                    .getOrNull()?.substringAfterLast(":").orEmpty()
                            }
                            if (resolved.isNotBlank() || albumName.isNotBlank()) navController.navigate(albumRoute(albumName, songSinger, resolved))
                        }
                    }
                },
                onArtistClick = {
                    playerViewModel.goToArtist(SongPlayer.currentTrackId, songSinger) { route ->
                        navController.navigate(route)
                    }
                },
            )

            // The line being sung; a tap opens them all. Its height is kept without one, so the
            // title does not move from song to song.
            Box(Modifier.fillMaxWidth().height(LYRIC_LINE_DP.dp)) {
                if (!audioBuffering && !adPlaying) CurrentLyricLine(songTitle, songSinger, colors.ink) { showLyrics = true }
            }
            // The seek bar follows the finger and seeks once on release.
            var isDragging by remember { mutableStateOf(false) }
            var dragValue by remember { mutableStateOf(0f) }
            val duration = SongPlayer.getDuration()
            com.music.spotui.ui.components.SeamSeekBar(
                fraction = {
                    frame.value // redraw each tick
                    if (isDragging) dragValue else {
                        val d = SongPlayer.getDuration()
                        if (d > 0) (SongPlayer.getCurrentPosition().toFloat() / d).coerceIn(0f, 1f) else 0f
                    }
                },
                clock = { f -> playerViewModel.formatDuration((f * SongPlayer.getDuration().coerceAtLeast(0)).toLong()) },
                total = playerViewModel.formatDuration(duration.coerceAtLeast(0)),
                colors = colors,
                onDrag = { isDragging = true; dragValue = it },
                onRelease = {
                    SongPlayer.seekTo((dragValue * SongPlayer.getDuration()).toLong())
                    isDragging = false
                },
            )
            PlayerFull(songPlayingState, playerViewModel, context, isLiked, shuffle, repeat, queueSongs, colors)

            PlayerConnectRow(
                context = context,
                title = songTitle,
                artist = songSinger,
                coverUri = songCoverUri,
                onDevices = { showDevices = true },
                onQueue = { showQueue = true },
                ink = colors.ink,
                leading = { SleepButton(colors.ink) { showSleep = true } },
            )
            // Buttons from extensions (player.buttons), under the player's own controls.
            val extTrack = androidx.compose.runtime.remember(songTitle, songSinger) { com.music.spotui.extensions.Extensions.currentTrack() }
            com.music.spotui.extensions.MirrorIndicator()
            com.music.spotui.extensions.ExtensionPlayerButtons(extTrack)
            Spacer(modifier = Modifier.height(10.dp))
        }
        }
        }
        item {
            // T4: no lyrics card during an ad break — the song it belongs to is not what plays.
            if (!audioBuffering && !adPlaying) InlineLyrics(
                title = songTitle,
                artist = songSinger,
                album = playerViewModel.currentSongAlbum.value,
                field = fieldTarget,
                onExpand = { showLyrics = true },
            )
        }
        }
        // Container transform out of / back into the inline card (slide-up when it is not on screen).
        com.music.spotui.ui.screens.LyricsOverlay(
            visible = showLyrics,
            title = songTitle,
            artist = songSinger,
            album = playerViewModel.currentSongAlbum.value,
            field = fieldTarget,
            cover = songCoverUri,
            onClose = { showLyrics = false },
        )
    }
}

/** B26: the list the music plays from — the page's own label, else the name the app knows
 *  (the list the play started from), else the album's name. */
private fun contextDisplayName(np: SongPlayer.NowPlaying, fallbackName: String): String =
    np.contextName.ifBlank { SongPlayer.knownContextName(np.contextUri) }.ifBlank { fallbackName }

/** The list name both the header and the queue sheet show (B26). */
private fun playerContextName(playerViewModel: PlayerViewModel): String =
    contextDisplayName(SongPlayer.nowPlaying.value, playerViewModel.currentSongAlbum.value)

/** "Lecture à partir de <type>" + context name, or the queue (like the official app). */
@Composable
private fun playingFromLabels(np: SongPlayer.NowPlaying, fallbackName: String): Pair<String, String> {
    if (np.provider == "queue") return stringResource(R.string.context_type_description_play_queue) to ""
    val type = np.contextUri.split(":").getOrNull(1).orEmpty()
    val name = contextDisplayName(np, fallbackName)
    return when {
        isLikedContext(np.contextUri) -> stringResource(R.string.context_type_description_collection_your_library) to stringResource(R.string.collection_liked_songs_title)
        type == "playlist" -> stringResource(R.string.context_type_description_playlist) to name
        type == "album" -> stringResource(R.string.context_type_description_album) to name
        type == "artist" -> stringResource(R.string.context_type_description_artist) to name
        type == "show" -> stringResource(R.string.context_type_description_show) to name
        type == "search" -> stringResource(R.string.context_type_description_search) to name
        else -> stringResource(R.string.default_notification_channel_name) to name
    }
}

/** Spotify's uri of the user's Liked Songs: spotify:collection:tracks, or the older spotify:user:<name>:collection (by one artist: ...:artist:<id>). */
private val LIKED_CONTEXT = Regex("spotify:(collection(:tracks)?|user:[^:]+:collection(:artist:[^:]+)?)")

/** Only Liked Songs itself, not another collection (episodes) nor a radio that mentions one. */
private fun isLikedContext(uri: String) = LIKED_CONTEXT.matches(uri)

/**
 * Route of the page the music is playing from (playlist, album, artist, liked); null when there
 * is none to open. A radio (spotify:station:...) has no page of its own: it never falls back to
 * Liked Songs.
 */
private fun contextRoute(np: SongPlayer.NowPlaying): String? {
    val parts = np.contextUri.split(":")
    val id = parts.getOrNull(2).orEmpty()
    // B26: opening that page again must carry the name the header shows.
    val name = contextDisplayName(np, "")
    return when {
        isLikedContext(np.contextUri) -> Routes.Liked.route
        parts.getOrNull(1) == "station" -> null
        // The older form of a playlist's uri: spotify:user:<name>:playlist:<id>.
        parts.getOrNull(1) == "user" && parts.getOrNull(3) == "playlist" && parts.getOrNull(4).orEmpty().isNotBlank() ->
            com.music.spotui.ui.navigation.playlistRoute(parts[4], name)
        parts.getOrNull(1) == "playlist" && id.isNotBlank() -> com.music.spotui.ui.navigation.playlistRoute(id, name)
        parts.getOrNull(1) == "album" && id.isNotBlank() -> albumRoute(name, "", id)
        parts.getOrNull(1) == "artist" && id.isNotBlank() -> com.music.spotui.ui.navigation.artistRoute(name, id)
        else -> null
    }
}

@Composable
fun PlayerTopBar(
    navController: NavController,
    onMenuClick: () -> Unit,
    np: SongPlayer.NowPlaying,
    fallbackName: String = "",
    ink: Color = Color.White,
) {
    val (line1, line2) = playingFromLabels(np, fallbackName)
    val route = contextRoute(np)
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .height(52.dp)
    ) {
        Icon(modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                       com.music.spotui.ui.navigation.PlayerSheet.close()
            }
            .size(48.dp).padding(11.dp),
            // Official chevron: wide and thin (the old drawable was a short, heavy one).
            imageVector = SeamIcons.down,
            tint = ink,
            contentDescription = stringResource(R.string.a11y_close_player))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .clickable(
                    enabled = route != null,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { route?.let { navController.navigate(it) } },
        ) {
            Text(
                text = line1,
                color = ink,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            if (line2.isNotBlank()) Text(
                text = line2,
                color = ink,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = SeamIcons.more,
            tint = ink,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onMenuClick() }
                .size(48.dp).padding(12.dp),
            contentDescription = stringResource(R.string.content_description_context_menu))
    }
}

/** Small grey "E" badge for explicit tracks. */
@Composable
fun ExplicitBadge(modifier: Modifier = Modifier, ink: Color = Color.White, field: Color = Color.Black) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(16.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(ink.copy(alpha = 0.65f)),
    ) {
        // No font padding + trimmed line height so the "E" sits dead centre.
        Text(
            stringResource(R.string.explicit_badge),
            color = field,
            fontWeight = FontWeight.Bold,
            style = androidx.compose.ui.text.TextStyle(
                fontSize = 10.sp,
                lineHeight = 10.sp,
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                    alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                    trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
                ),
            ),
        )
    }
}

/** Liked = a disc in the accent with a check; not liked = outlined plus. [bare]: the check or the plus alone, in [ink], on a cover's colour. */
@Composable
fun LikeButton(liked: Boolean, size: androidx.compose.ui.unit.Dp = 28.dp, ink: Color = Color.White, bare: Boolean = false, onClick: () -> Unit) {
    // Pop on change (tap or sync), as the official heart/check: shrink, then spring back.
    // Nothing runs on first display, so long lists do not animate while scrolling.
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    val firstShown = remember { booleanArrayOf(true) }
    val reduce = com.music.spotui.ui.look.rememberReduceMotion()
    LaunchedEffect(liked) {
        if (firstShown[0]) { firstShown[0] = false; return@LaunchedEffect }
        if (reduce) return@LaunchedEffect
        scale.snapTo(0.6f)
        scale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 600f))
    }
    val mod = Modifier
        .size(size)
        .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
        ) { onClick() }
    // The disc fills and the glyphs cross-fade, instead of one swapping for the other.
    val fill by androidx.compose.animation.animateColorAsState(
        if (liked && !bare) com.music.spotui.ui.theme.AppAccent else Color.Transparent,
        if (reduce) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(180),
        label = "likeDisc",
    )
    Box(contentAlignment = Alignment.Center, modifier = mod.background(fill, CircleShape)) {
        androidx.compose.animation.Crossfade(
            liked,
            animationSpec = if (reduce) androidx.compose.animation.core.snap() else androidx.compose.animation.core.tween(180),
            label = "likeGlyph",
        ) { on ->
            if (on) {
                // The official check is bolder, with round ends.
                Icon(SeamIcons.check, contentDescription = stringResource(R.string.remove_from_liked), tint = if (bare) ink else Color.Black, modifier = Modifier.size(if (bare) 24.dp else size * 0.7f))
            } else if (bare) {
                Icon(SeamIcons.plus, contentDescription = stringResource(R.string.aligned_curation_context_menu_item_add_to_liked_songs), tint = ink, modifier = Modifier.size(24.dp))
            } else {
                Icon(painterResource(id = R.drawable.ic_add), contentDescription = stringResource(R.string.aligned_curation_context_menu_item_add_to_liked_songs), tint = ink, modifier = Modifier.size(size))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlayerInfo(
    colors: com.music.spotui.ui.theme.SeamColors,
    songTitle: String,
    songSinger: String,
    explicit: Boolean,
    liked: Boolean,
    onLikeClick: () -> Unit,
    /** The track behind the +: with it, the + opens "Saved in" once the track is saved. */
    likeSong: (() -> SongsModel)? = null,
    onArtistClick: (() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    /** T4: an ad break is on: what the caller passes is the song from before it, not what plays. */
    adPlaying: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 14.dp)
    ) {
        // A new song's title and artist fade in (over 0.2 s) instead of replacing the old ones
        // in one frame, while its cover slides in above them.
        val textAlpha = remember { androidx.compose.animation.core.Animatable(1f) }
        var shownTitle by remember { mutableStateOf(songTitle) }
        LaunchedEffect(songTitle) {
            if (songTitle == shownTitle) return@LaunchedEffect
            shownTitle = songTitle
            textAlpha.snapTo(0f)
            textAlpha.animateTo(1f, androidx.compose.animation.core.tween(200))
        }
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp).graphicsLayer { alpha = textAlpha.value }) {
            com.music.spotui.ui.components.SeamTitle(
                if (adPlaying) stringResource(R.string.ad_playing) else songTitle,
                colors.ink,
                // Nothing to open during an ad: the title would lead to the previous song.
                if (onTitleClick != null && !adPlaying) Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onTitleClick() } else Modifier,
            )
            // The artist row belongs to the song: during an ad the previous one's artist is
            // what the state still holds, so it is not shown as if it were playing.
            if (!adPlaying) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                if (explicit) {
                    ExplicitBadge(ink = colors.ink, field = colors.field)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = songSinger,
                    color = colors.soft,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = if (onArtistClick != null) Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onArtistClick() } else Modifier,
                )
            }
        }
        // No like for a file of the device (not in the Spotify library; an extension's stream or a
        // download is), and none during an ad break: the + would save the song from before the break.
        if (!adPlaying && SongPlayer.canLike) {
            if (likeSong != null) AddButton(song = likeSong, liked = liked, size = 48.dp, colors = colors, onLike = onLikeClick)
            else LikeButton(liked = liked, size = 48.dp, ink = colors.ink, bare = true, onClick = onLikeClick)
        }
    }
}

/** Thin Spotify-style seek bar: 2dp track, small white thumb, drag to scrub. */
@Composable
fun SpotifySeekBar(
    fraction: () -> Float,
    onDrag: (Float) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableStateOf(1f) }
    val seekDescription = stringResource(R.string.playback_seek_description)
    // Read only in semantics: playback ticks do not recompose the player.
    // Whole percent updates also avoid publishing a new semantic value every frame.
    val semanticProgress = remember(fraction) {
        derivedStateOf {
            val value = fraction()
            if (value.isFinite()) (value.coerceIn(0f, 1f) * 100f).roundToInt() / 100f else 0f
        }
    }
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .height(24.dp)
            // Its own layer: each tick of the clock re-records only the bar. Without it the
            // tick invalidated the player's whole layer (cover included): ~5 ms of UI thread
            // per tick at 15 ticks a second, measured with Perfetto.
            .graphicsLayer()
            .semantics {
                contentDescription = seekDescription
                progressBarRangeInfo = ProgressBarRangeInfo(semanticProgress.value, 0f..1f)
                setProgress { requested ->
                    if (!requested.isFinite()) return@setProgress false
                    onDrag(requested.coerceIn(0f, 1f))
                    onRelease()
                    true
                }
            }
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { o -> onDrag((o.x / widthPx).coerceIn(0f, 1f)); onRelease() }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> onDrag((o.x / widthPx).coerceIn(0f, 1f)) },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() },
                ) { change, _ ->
                    change.consume()
                    onDrag((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            }
    ) {
        val y = size.height / 2
        // A slightly fuller, rounded track with a crisp knob: easier to see and to grab.
        val track = 4.dp.toPx()
        val f = fraction().coerceIn(0f, 1f)
        drawLine(Color.White.copy(alpha = 0.22f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width, y), track, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(Color.White, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(size.width * f, y), track, androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(Color.Black.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * f, y + 1.dp.toPx()))
        drawCircle(Color.White, radius = 7.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * f, y))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSlider(
    modifier: Modifier = Modifier,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    colors: SliderColors = SliderDefaults.colors(),
) {
    Box(modifier = modifier.height(10.dp)) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
        )
    }
}

@Composable
fun PlayerFull(
    songPlayingState: Boolean,
    playerViewModel: PlayerViewModel,
    context: Context,
    isLiked: MutableState<Boolean>,
    shuffle: Boolean,
    repeat: Boolean,
    queueSongs: List<SongsModel>,
    colors: com.music.spotui.ui.theme.SeamColors,
) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(76.dp)
    ) {
        Icon(
            modifier = Modifier
                .size(48.dp)
                .drawWithContent {
                    drawContent()
                    if (shuffle) drawOnMark(colors.ink)
                }
                .pressable {
                    playerViewModel.updateShuffleState(!shuffle)
                }
                .padding(12.dp)
            ,
            tint = if (shuffle) colors.ink else colors.quiet,
            imageVector = SeamIcons.shuffle,
            contentDescription = stringResource(if (shuffle) R.string.notif_shuffle_disable else R.string.notif_shuffle_enable))
        
        Icon(
            modifier = Modifier
                .size(52.dp)
                .pressable {
                    // The queue itself is already in shuffled order when shuffle
                    // is on (reordered once at toggle) — never re-shuffle per tap.
                    playerViewModel.playPreviousSong(queueSongs, context)
                }
                .padding(10.dp)
            ,
            tint = colors.ink,
            imageVector = SeamIcons.previous,
            contentDescription = stringResource(R.string.np_content_desc_prev))
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                // requiredSize forces an exact 64×64 square even if the parent Column
                // constrains height — .size() alone let it get squished into an ellipse.
                .requiredSize(72.dp)  // never below 56dp
                .pressable(pressedScale = 0.92f) {
                    if (songPlayingState) {
                        SongPlayer.pause()
                        playerViewModel.updateSongState(
                            playerViewModel.currentSongCoverUri.value,
                            playerViewModel.currentSongTitle.value,
                            playerViewModel.currentSongSinger.value,
                            false,
                            playerViewModel.currentSongId.value,
                            playerViewModel.currentSongIndex.value,
                            playerViewModel.currentSongAlbum.value
                        )
                    } else {
                        SongPlayer.play()
                        playerViewModel.updateSongState(
                            playerViewModel.currentSongCoverUri.value,
                            playerViewModel.currentSongTitle.value,
                            playerViewModel.currentSongSinger.value,
                            true,
                            playerViewModel.currentSongId.value,
                            playerViewModel.currentSongIndex.value,
                            playerViewModel.currentSongAlbum.value
                        )
                    }
                }
            ,
            contentAlignment = Alignment.Center
        ) {
            com.music.spotui.ui.components.PlayPauseIcon(
                modifier = Modifier.size(50.dp),
                tint = colors.ink,
                playing = songPlayingState,
                contentDescription = stringResource(if (songPlayingState) R.string.notif_action_pause else R.string.notif_action_play))
        }

        Icon(
            modifier = Modifier
                .size(52.dp)
                .pressable {

                    playerViewModel.playNextSongs(queueSongs, context)
                }
                .padding(10.dp)
            ,
            tint = colors.ink,
            imageVector = SeamIcons.next,
            contentDescription = stringResource(R.string.np_content_desc_next))
        Icon(
            modifier = Modifier
                .size(48.dp)
                .drawWithContent { drawContent(); if (repeat) drawOnMark(colors.ink) }
                .pressable { SongPlayer.cycleRepeat() }
                .padding(12.dp)
            ,
            tint = if (repeat) colors.ink else colors.quiet,
            // Repeat once has the same loop with "1×" in it.
            imageVector = when (SongPlayer.repeatMode.value) { 2 -> SeamIcons.repeatOne; 3 -> SeamIcons.repeatOnce; else -> SeamIcons.repeat },
            contentDescription = when (SongPlayer.repeatMode.value) { 1 -> stringResource(R.string.repeat_on); 2 -> stringResource(R.string.repeat_one); 3 -> stringResource(R.string.repeat_once); else -> stringResource(R.string.repeat_off) })
    }
}

/** The mark of a control that is on: a dot under it, besides its full ink. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawOnMark(ink: Color) =
    drawCircle(ink, 1.75.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width / 2, size.height - 4.dp.toPx()))

/** Opens the sleep timer; marked while one runs. */
@Composable
private fun SleepButton(ink: Color, onClick: () -> Unit) {
    val on = SongPlayer.sleepEndsAt.value != null
    Icon(
        SeamIcons.sleep,
        contentDescription = stringResource(R.string.player_sleep_timer),
        tint = if (on) ink else ink.copy(alpha = .80f),
        modifier = Modifier
            .clickable(remember { MutableInteractionSource() }, null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .size(48.dp)
            .drawWithContent { drawContent(); if (on) drawOnMark(ink) }
            .padding(12.dp),
    )
}

@Composable
fun PlayerConnectRow(
    context: Context,
    title: String,
    artist: String,
    coverUri: String,
    onDevices: () -> Unit,
    onQueue: () -> Unit,
    ink: Color = Color.White,
    /** Before the output device; null: nothing. */
    leading: (@Composable () -> Unit)? = null,
) {
    val rest = ink.copy(alpha = .80f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
    ) {
        leading?.invoke()
        // Where the sound comes out, as its picture: this phone, headphones, a speaker, a car, a TV…
        // Opens the device picker, which names it. In full ink when it is not this phone.
        val output = com.music.spotui.ui.components.activeDeviceIcon()
        val outputName = com.music.spotui.ui.components.activeDeviceLabel()
        androidx.compose.animation.Crossfade(
            output, label = "output",
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
            ) { onDevices() },
        ) { icon ->
            Icon(
                icon,
                tint = if (icon === SeamIcons.phone) rest else ink,
                modifier = Modifier.size(48.dp).padding(12.dp),
                contentDescription = stringResource(R.string.mr_user_route_category_name) + ", " + outputName,
            )
        }
            var shareMenu by remember { mutableStateOf(false) }
            val shareScope = androidx.compose.runtime.rememberCoroutineScope()
            Box {
                Icon(
                    imageVector = SeamIcons.share,
                    tint = rest,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { shareMenu = true }
                        .size(48.dp).padding(12.dp),
                    contentDescription = stringResource(R.string.action_share_label),
                )
                androidx.compose.material3.DropdownMenu(expanded = shareMenu, onDismissRequest = { shareMenu = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.share_link)) },
                        onClick = {
                            shareMenu = false
                            // Songs and episodes alike: the link follows what plays (spotify:<kind>:<id>).
                            val parts = SongPlayer.nowPlaying.value.uri.split(':')
                            val link = if (parts.size == 3 && parts[0] == "spotify") "https://open.spotify.com/${parts[1]}/${parts[2]}"
                                else SongPlayer.currentTrackId.takeIf { it.isNotBlank() }?.let { "https://open.spotify.com/track/$it" }
                            if (link != null) com.music.spotui.ui.components.SpotifyCode.show(com.music.spotui.ui.components.ShareTarget(
                                "spotify:" + link.removePrefix("https://open.spotify.com/").replace('/', ':'),
                                title, artist, coverUri,
                            ))
                        },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.share_as_image)) },
                        onClick = {
                            shareMenu = false
                            shareScope.launch {
                                com.music.spotui.ui.components.ShareCard.share(
                                    context, title, artist, coverUri, context.getString(R.string.action_share_label))
                            }
                        },
                    )
                }
            }
            Icon(
                imageVector = SeamIcons.queue,
                tint = rest,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onQueue() }
                    .size(48.dp).padding(12.dp),
                contentDescription = stringResource(R.string.action_queue_label),
            )
    }
}

@Composable
fun PlayerOptionsSheet(
    navController: NavController,
    playerViewModel: PlayerViewModel,
    context: Context,
    isLiked: MutableState<Boolean>,
    onDismiss: () -> Unit,
    onOpenQueue: (() -> Unit)? = null,
) {
    val song = nowPlayingSong(playerViewModel)
    com.music.spotui.ui.components.SongOptionsSheet(
        song = song,
        navController = navController,
        context = context,
        onDismiss = onDismiss,
        nowPlaying = true,
        onOpenQueue = onOpenQueue,
    )
}


/** The track that plays, as Spotify reports it (the local queue may not have it). */
fun nowPlayingSong(playerViewModel: PlayerViewModel): SongsModel {
    val np = SongPlayer.nowPlaying.value
    val songId = playerViewModel.currentSongId.value
    val known = playerViewModel.queue.value.firstOrNull { it.id == songId }
    return SongsModel(
        id = songId,
        title = playerViewModel.currentSongTitle.value,
        album = known?.album?.ifBlank { null } ?: playerViewModel.currentSongAlbum.value,
        singer = playerViewModel.currentSongSinger.value,
        coverUri = playerViewModel.currentSongCoverUri.value,
        url = known?.url.orEmpty(),
        spotifyTrackId = SongPlayer.currentTrackId,
        explicit = np.explicit,
        albumId = np.albumUri.substringAfterLast(":", "").ifBlank { known?.albumId.orEmpty() },
    )
}

/**
 * The + of a track, as in the official app: a first tap saves it in Liked Songs; once
 * saved (green check), a tap opens "Saved in" to add it to playlists or remove it.
 */
@Composable
fun AddButton(song: () -> SongsModel, liked: Boolean, size: androidx.compose.ui.unit.Dp = 28.dp, colors: com.music.spotui.ui.theme.SeamColors? = null, onLike: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var savedIn by remember { mutableStateOf<SongsModel?>(null) }
    savedIn?.let { s ->
        com.music.spotui.ui.components.SavedInSheet(song = s, context = context, onDismiss = { savedIn = null })
    }
    val current = song()
    // Saved somewhere, as in the official app: liked, or playing from one of the user's own
    // playlists (reported: songs of one's playlists showed a bare +, as if saved nowhere).
    val contextUri = SongPlayer.nowPlaying.value.contextUri
    val inOwnList by androidx.compose.runtime.produceState(false, contextUri) {
        value = contextUri.startsWith("spotify:playlist:") &&
            contextUri.substringAfterLast(':') in com.music.spotui.data.api.EditablePlaylists.ids()
    }
    // A queued song plays with the list still as its context: only the list's own rows count.
    val fromList = SongPlayer.nowPlaying.value.provider.let { it.isBlank() || it == "context" }
    val saved = com.music.spotui.ui.components.savedSomewhere(
        liked = liked,
        // The list is the player's: it says nothing of a row of a search result or an album.
        isPlayingTrack = current.spotifyTrackId.isNotBlank() && current.spotifyTrackId == SongPlayer.currentTrackId,
        playingFromOwnList = inOwnList,
        fromList = fromList,
    )
    LikeButton(liked = saved, size = size, ink = colors?.ink ?: Color.White, bare = colors != null) {
        if (saved) savedIn = song() else {
            onLike()
            android.widget.Toast.makeText(context, context.getString(R.string.snackbar_added_to_liked_songs), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun PlayerMenuRow(
    icon: ImageVector,
    label: String,
    iconTint: Color = Color.White,
    enabled: Boolean = true,
    trailingArrow: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            tint = if (enabled) iconTint else Color.Gray,
            modifier = Modifier.size(22.dp),
            contentDescription = null
        )
        Spacer(modifier = Modifier.width(20.dp))
        Text(
            text = label,
            color = if (enabled) Color.White else Color.Gray,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
        if (trailingArrow) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                tint = Color.Gray,
                modifier = Modifier.size(20.dp),
                contentDescription = null
            )
        }
    }
}

/** Everything under the cover: title, lyric line, seek bar, transport, device row. */
private const val PLAYER_CONTROLS_DP = 316
private const val LYRIC_LINE_DP = 44
