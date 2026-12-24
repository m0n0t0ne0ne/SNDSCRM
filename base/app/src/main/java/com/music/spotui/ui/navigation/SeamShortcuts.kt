package com.music.spotui.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import app.myspoti.engine.R
import com.music.spotui.data.api.Features
import com.music.spotui.ui.screens.SearchFilter
import com.music.spotui.ui.theme.AppSansTitle
import com.music.spotui.ui.theme.SeamColors
import com.music.spotui.ui.components.frosted

/** A place behind a held tab: a page of its own, or something its tab does when it opens. */
class Shortcut(val label: Int, val icon: ImageVector, val route: String? = null, val onTab: (() -> Unit)? = null)

/** What a tab was asked to do by a shortcut; the tab's page does it and clears it. */
object TabRequest {
    /** Search: this filter, with the field ready to type in. */
    var search by mutableStateOf<SearchFilter?>(null)
    /** Library: the "create" sheet. */
    var create by mutableStateOf(false)
}

fun shortcutsOf(tab: String): List<Shortcut> = when (tab) {
    Routes.Home.route -> listOf(
        Shortcut(R.string.recents_title, Icons.Default.History, Routes.Recent.route),
        Shortcut(R.string.recap_title, Icons.Default.BarChart, Routes.Recap.route),
        Shortcut(R.string.friends_title, Icons.Default.Group, Routes.Friends.route),
        Shortcut(R.string.settings_title, Icons.Default.Settings, Routes.Settings.route),
    )
    Routes.Search.route -> listOfNotNull(
        Shortcut(R.string.browse_new_releases, Icons.Default.NewReleases, Routes.NewReleases.route),
        if (Features.PODCASTS) Shortcut(R.string.assisted_curation_search_filter_podcasts, Icons.Default.Podcasts) { TabRequest.search = SearchFilter.Podcasts } else null,
        Shortcut(R.string.assisted_curation_search_filter_albums, Icons.Default.Album) { TabRequest.search = SearchFilter.Albums },
        Shortcut(R.string.assisted_curation_search_filter_artists, Icons.Default.Person) { TabRequest.search = SearchFilter.Artists },
    )
    else -> listOfNotNull(
        Shortcut(R.string.collection_liked_songs_title, Icons.Default.Favorite, Routes.Liked.route),
        Shortcut(R.string.local_files_title, Icons.Default.PhoneAndroid, Routes.LocalFiles.route),
        if (Features.PODCASTS) Shortcut(R.string.your_episodes_title, Icons.Default.Podcasts, Routes.Episodes.route) else null,
        Shortcut(R.string.create_playlist_content_description, Icons.Default.Add) { TabRequest.create = true },
    )
}

/** The menu of the tab being held. The bar tracks the finger; the list is drawn over the page. */
object ShortcutMenu {
    /** The held tab's route; null: closed. */
    var tab by mutableStateOf<String?>(null)
    /** The row under the finger that is still down. */
    var hovered by mutableIntStateOf(-1)
    /** Top edge of the bar's line and tabs, in the window (px). */
    var barTop by mutableFloatStateOf(0f)
    /** Runs a shortcut: set by the bar, which knows how to change tabs. */
    var run: (String, Shortcut) -> Unit = { _, _ -> }

    /** Where each row is, asked at the time of the touch: the list may still be sliding in. */
    internal val rows = HashMap<Int, LayoutCoordinates>()

    fun open(route: String) { hovered = -1; tab = route }
    fun close() { tab = null; hovered = -1 }
    fun hover(at: Offset) { hovered = rows.entries.firstOrNull { it.value.isAttached && it.value.boundsInWindow().contains(at) }?.key ?: -1 }

    /** The finger left: on a row, that row opens; anywhere else, the menu stays to be tapped. */
    fun release() {
        val t = tab ?: return
        val s = shortcutsOf(t).getOrNull(hovered) ?: return
        close(); run(t, s)
    }
}

@Composable
fun ShortcutMenuHost(colors: SeamColors, frost: com.music.spotui.ui.components.Frost) {
    val open = ShortcutMenu.tab
    var last by remember { mutableStateOf<String?>(null) }
    if (open != null) last = open
    val shown = remember { Animatable(0f) }
    val reduce = com.music.spotui.ui.look.rememberReduceMotion()
    LaunchedEffect(open != null) {
        val to = if (open != null) 1f else 0f
        if (reduce) shown.snapTo(to) else shown.animateTo(to, tween(if (to == 1f) 180 else 120, easing = Decelerate))
    }
    val tab = last
    if (tab == null || (open == null && shown.value == 0f)) return
    BackHandler(enabled = open != null) { ShortcutMenu.close() }
    var height by remember { mutableIntStateOf(0) }
    val barTop = ShortcutMenu.barTop
    Box(Modifier.fillMaxSize().onSizeChanged { height = it.height }) {
        // Down to the bar only: the tabs stay in reach.
        val above = with(LocalDensity.current) { (height - barTop).coerceAtLeast(0f).toDp() }
        Box(Modifier.fillMaxSize().padding(bottom = above)) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = shown.value * .6f }.background(Color.Black)
                    .then(if (open != null) Modifier.pointerInput(Unit) { detectTapGestures { ShortcutMenu.close() } } else Modifier),
            )
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .graphicsLayer { alpha = shown.value }
                    // The same sheet of glass as the bar it stands on: only the rows slide.
                    .frosted(frost, colors.field, clear = glassIsClear())
                    .graphicsLayer { translationY = (1f - shown.value) * 24.dp.toPx() }
                    .padding(top = 12.dp),
            ) {
                shortcutsOf(tab).forEachIndexed { i, s ->
                    val on = i == ShortcutMenu.hovered
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { ShortcutMenu.rows[i] = it }
                            .background(if (on) colors.ink.copy(alpha = .14f) else Color.Transparent)
                            .clickable(enabled = open != null, role = Role.Button) { ShortcutMenu.close(); ShortcutMenu.run(tab, s) }
                            .height(56.dp)
                            .padding(horizontal = 24.dp),
                    ) {
                        val ink = colors.ink
                        Icon(s.icon, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
                        Text(stringResource(s.label), color = ink, fontFamily = AppSansTitle, fontSize = 20.sp, fontWeight = FontWeight.Normal,
                            maxLines = 1, modifier = Modifier.padding(start = 16.dp))
                    }
                }
            }
        }
    }
}
