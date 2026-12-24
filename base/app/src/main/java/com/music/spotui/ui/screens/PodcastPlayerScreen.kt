package com.music.spotui.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import app.myspoti.engine.R
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.CrossFade
import com.bumptech.glide.integration.compose.GlideImage
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.Graph
import com.music.spotui.di.SongPlayer
import com.music.spotui.ui.components.DevicesSheet
import com.music.spotui.ui.components.EpisodeOptionsSheet
import com.music.spotui.ui.components.PodcastSpeedSheet
import com.music.spotui.ui.components.QueueSheet
import com.music.spotui.ui.components.SleepTimerSheet
import com.music.spotui.ui.components.episodeClock
import com.music.spotui.ui.components.pressable
import com.music.spotui.ui.components.speedLabel
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppBackground
import androidx.compose.foundation.layout.navigationBarsPadding
import com.music.spotui.ui.components.dissolving
import com.music.spotui.ui.components.reflected
import kotlinx.coroutines.launch

/**
 * The seek bar and the two clocks, with their own ticker: the position moves every half second,
 * and only this part of the player follows it (as [ElapsedLabel] does for the music player).
 */
@Composable
private fun PodcastProgress(playing: Boolean, uri: String, duration: Long, colors: com.music.spotui.ui.theme.SeamColors) {
    // Tapping the time flips it, as in the official player (it opens on what is left).
    var showRemaining by remember { mutableStateOf(true) }
    var drag by remember { mutableStateOf<Float?>(null) }
    var position by remember { mutableStateOf(SongPlayer.getCurrentPosition()) }
    LaunchedEffect(playing, uri) {
        while (true) {
            position = SongPlayer.getCurrentPosition()
            if (!playing) break
            kotlinx.coroutines.delay(500)
        }
    }
    val fraction = when {
        drag != null -> drag!!
        duration > 0 -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
    com.music.spotui.ui.components.SeamSeekBar(
        fraction = { fraction },
        clock = { f -> episodeClock((f * duration.coerceAtLeast(0)).toLong()) },
        // The right-hand clock is a button, as in the official player: remaining <-> total.
        total = if (showRemaining) "-" + episodeClock((duration - (fraction * duration).toLong()).coerceAtLeast(0)) else episodeClock(duration.coerceAtLeast(0)),
        colors = colors,
        onDrag = { f -> drag = f },
        onRelease = {
            val f = drag ?: return@SeamSeekBar
            drag = null
            if (duration > 0) {
                position = (f * duration).toLong()
                SongPlayer.seekTo(position)
            }
        },
        onTotalClick = { showRemaining = !showRemaining },
    )
}

/**
 * The player, when a podcast episode plays: Spotify gives it its own controls — ±15 s instead
 * of previous / next, a speed selector, a sleep timer and no shuffle or repeat. Music keeps
 * the music player ([PlayerScreen]).
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun PodcastPlayerScreen(navController: NavController) {
    val context = LocalContext.current
    val state = Graph.currentSongState
    val np by SongPlayer.nowPlaying
    val title = state.title.value
    val showName = state.singer.value.ifBlank { np.contextName }
    val cover = state.coverUri.value
    val playing = state.playingState.value
    val episodeId = np.uri.removePrefix("spotify:episode:")
    val uri = "spotify:episode:$episodeId"
    val saved = SongPlayer.library[uri] == true
    androidx.compose.runtime.LaunchedEffect(uri) { SongPlayer.requestSaved(uri) }

    var showSpeed by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showDevices by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val duration = SongPlayer.getDuration()
    val song = SongsModel(
        id = ("uri:$uri").hashCode() and 0x7fffffff,
        title = title,
        album = showName,
        singer = showName,
        coverUri = cover,
        url = "episode:$episodeId",
        durationMs = duration.toInt(),
    )

    if (showSpeed) PodcastSpeedSheet { showSpeed = false }
    if (showSleep) SleepTimerSheet { showSleep = false }
    if (showDevices) DevicesSheet { showDevices = false }
    if (showQueue) QueueSheet(contextName = showName) { showQueue = false }
    if (showMenu) EpisodeOptionsSheet(
        song = song,
        finished = false,
        onPlay = { SongPlayer.play() },
        onMarkFinished = { played ->
            scope.launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { Graph.api.setEpisodePlayed(uri, played) }
                }
            }
        },
        onOpen = { navController.navigate(com.music.spotui.ui.navigation.episodeRoute(episodeId, title)) },
        onDismiss = { showMenu = false },
    )

    // The cover over its own colours, like the music player.
    var fieldTarget by remember { mutableStateOf(com.music.spotui.di.Palette.cachedField(cover) ?: com.music.spotui.ui.theme.Seam.field) }
    LaunchedEffect(cover) {
        if (cover.isNotBlank()) com.music.spotui.di.Palette().extractFieldFromCover(context, cover) { fieldTarget = it }
    }
    val field by androidx.compose.animation.animateColorAsState(fieldTarget, androidx.compose.animation.core.tween(450), label = "field")

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().background(field), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth > 600.dp && maxWidth > maxHeight
        val artWidth = if (wide) minOf(maxWidth, 520.dp) else maxWidth
        val pageHeight = maxHeight
        val artHeight = minOf(artWidth * 1.25f, pageHeight * .58f)
        val reflection = com.music.spotui.ui.components.rememberReflection(
            cover = cover, next = null, artAspect = artHeight / artWidth, pageAspect = maxHeight / maxWidth, seam = (artHeight / maxHeight).coerceIn(.1f, 1f))
        val colors = com.music.spotui.ui.theme.SeamColors(reflection?.field ?: field, reflection?.ink ?: com.music.spotui.ui.theme.inkOn(fieldTarget))
        val ink = colors.ink
        // The header is on the cover's top: its own ink.
        val topInk = reflection?.topInk ?: ink
        val settled by com.music.spotui.ui.navigation.LocalPageSettled.current
        val darkIcons = ink != Color.White
        val darkTopIcons = topInk != Color.White
        androidx.compose.runtime.DisposableEffect(settled, darkIcons, darkTopIcons) {
            com.music.spotui.ui.theme.Seam.playerStatusIcons = if (settled) darkTopIcons else null
            com.music.spotui.ui.theme.Seam.playerNavIcons = if (settled) darkIcons else null
            onDispose {
                com.music.spotui.ui.theme.Seam.playerStatusIcons = null
                com.music.spotui.ui.theme.Seam.playerNavIcons = null
            }
        }
        Box(Modifier.fillMaxSize().reflected(reflection))
        GlideImage(
            transition = CrossFade,
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(artWidth).height(artHeight).dissolving(reflection?.topField ?: field, sides = artWidth < maxWidth),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Top bar: down chevron, "playing from the podcast", the episode's own menu.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_down),
                    contentDescription = stringResource(R.string.a11y_close_player),
                    tint = topInk,
                    modifier = Modifier.size(26.dp).clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { com.music.spotui.ui.navigation.PlayerSheet.close() },
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val showId = episodeShowId(np.contextUri)
                            if (showId.isNotBlank()) navController.navigate(com.music.spotui.ui.navigation.showRoute(showId, showName))
                        },
                ) {
                    Text(
                        stringResource(R.string.podcast_playing_from),
                        color = topInk.copy(alpha = .84f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        showName,
                        color = topInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    com.music.spotui.ui.components.SeamIcons.more,
                    contentDescription = stringResource(R.string.episode_options),
                    tint = topInk,
                    modifier = Modifier.size(24.dp).pressable(0.9f) { showMenu = true },
                )
            }

            Spacer(Modifier.weight(1f))

            // Episode title and the show it comes from.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 21.dp),
            ) {
                Column(Modifier.weight(1f).padding(end = 16.dp)) {
                    com.music.spotui.ui.components.SeamTitle(title, ink)
                    Text(
                        text = showName,
                        color = colors.soft,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val showId = episodeShowId(np.contextUri)
                            if (showId.isNotBlank()) navController.navigate(com.music.spotui.ui.navigation.showRoute(showId, showName))
                        },
                    )
                }
                LikeButton(liked = saved, size = 48.dp, ink = ink, bare = true) { SongPlayer.setSaved(uri, !saved) }
            }

            Spacer(Modifier.height(16.dp))
            PodcastProgress(playing = playing, uri = np.uri, duration = duration, colors = colors)

            // Podcast transport: speed, −15 s, play, +15 s, sleep timer. No shuffle, no repeat:
            // the official app does not put them on an episode.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(76.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(52.dp).pressable(0.92f) { showSpeed = true },
                ) {
                    Text(
                        stringResource(R.string.player_speed_chip, speedLabel(SongPlayer.speed.value)),
                        color = ink,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
                SkipIcon(back = true, ink = ink)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .pressable(0.92f) {
                            if (playing) SongPlayer.pause() else SongPlayer.play()
                        },
                ) {
                    com.music.spotui.ui.components.PlayPauseIcon(
                        playing = playing,
                        contentDescription = stringResource(if (playing) R.string.notif_action_pause else R.string.notif_action_play),
                        tint = ink,
                        modifier = Modifier.size(50.dp),
                    )
                }
                SkipIcon(back = false, ink = ink)
                Icon(
                    Icons.Outlined.Timer,
                    contentDescription = stringResource(R.string.player_sleep_timer),
                    tint = if (SongPlayer.sleepEndsAt.value != null) ink else colors.quiet,
                    modifier = Modifier.pressable(0.9f) { showSleep = true }.size(48.dp).padding(12.dp),
                )
            }

            PlayerConnectRow(
                context = context,
                title = title,
                artist = showName,
                coverUri = cover,
                onDevices = { showDevices = true },
                onQueue = { showQueue = true },
                ink = ink,
                leading = {
                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        com.music.spotui.ui.components.EpisodeDownloadButton(song, size = 24.dp, ink = ink.copy(alpha = .80f))
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** ±15 s: the circular arrow with the number inside, as the official player draws it. */
@Composable
private fun SkipIcon(back: Boolean, ink: Color) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).pressable(0.9f) {
        SongPlayer.skipBy(if (back) -15_000L else 15_000L)
    }) {
        Icon(
            imageVector = if (back) Icons.Default.RotateLeft else Icons.Default.RotateRight,
            contentDescription = stringResource(if (back) R.string.player_back_15 else R.string.player_forward_15),
            tint = ink,
            modifier = Modifier.size(34.dp),
        )
        Text(
            text = "15",
            color = ink,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

/** The show id carried by the played context ("spotify:show:<id>"), "" when there is none. */
internal fun episodeShowId(contextUri: String): String =
    contextUri.takeIf { it.startsWith("spotify:show:") }?.removePrefix("spotify:show:").orEmpty()
