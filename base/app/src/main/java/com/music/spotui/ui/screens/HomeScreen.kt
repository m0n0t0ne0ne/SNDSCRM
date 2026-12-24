package com.music.spotui.ui.screens

import com.music.spotui.ui.theme.tone
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppShapes
import com.music.spotui.ui.theme.AppType

import com.music.spotui.ui.components.SkeletonKind
import com.music.spotui.ui.components.pressable

import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.CrossFade
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import app.myspoti.engine.R
import com.music.spotui.data.api.Response
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.ArtistsModel
import com.music.spotui.data.entity.HomeFeedModel
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.entity.HomeSection
import com.music.spotui.ui.components.Loader
import com.music.spotui.ui.navigation.Routes
import com.music.spotui.ui.navigation.albumRoute
import com.music.spotui.ui.navigation.artistRoute
import com.music.spotui.ui.navigation.playlistRoute
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.AppPalette
import com.music.spotui.ui.theme.GridBackground
import com.music.spotui.ui.viewmodel.HomeViewModel
import com.music.spotui.ui.components.melt
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.flow.first
import java.time.LocalTime


@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun HomeScreen(navController: NavController){

    val homeViewModel : HomeViewModel = viewModel()
    val home by homeViewModel.home.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(AppBackground.toArgb()))
    ) {
        val feed = (home as? Response.Success)?.data

        when {
            // Preferred: the real personalized Spotify home feed.
            feed != null && feed.sections.isNotEmpty() -> {
                HomeFeedContent(navController, feed, homeViewModel.facet.value) { homeViewModel.selectFacet(it) }
            }

            // No feed to show (loading, empty chip, error): keep the chips on screen
            // so the user can always switch back to "Tout".
            else -> androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                HomeHeaderRow(navController, homeViewModel.facet.value) { homeViewModel.selectFacet(it) }
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        home is Response.Loading -> Loader(SkeletonKind.Home)
                        else -> androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (home is Response.Error) stringResource(R.string.home_error) else stringResource(R.string.home_empty),
                                color = AppText,
                                textAlign = TextAlign.Center,
                            )
                            if (home is Response.Error) androidx.compose.material3.TextButton(onClick = { homeViewModel.retry() }) {
                                Text(stringResource(R.string.home_retry), color = AppAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Albums and playlists start loading under the finger (see pressHint). */
private fun prefetchHomeItem(item: HomeItem) {
    when (item) {
        is HomeItem.Album -> if (item.id.isNotBlank()) ContextViewModel.prefetch("album", item.id)
        is HomeItem.Playlist -> if (item.id.isNotBlank()) ContextViewModel.prefetch("playlist", item.id)
        else -> {}
    }
}

private fun onHomeItemClick(navController: NavController, item: HomeItem) {
    when (item) {
        is HomeItem.Album -> navController.navigate(albumRoute(item.name, item.artists.ifBlank { item.subtitle }, item.id))
        is HomeItem.Artist -> navController.navigate(artistRoute(item.name, item.id))
        is HomeItem.Show ->
            if (item.isEpisode) com.music.spotui.di.SongPlayer.playSong("episode:${item.id}")
            else navController.navigate(com.music.spotui.ui.navigation.showRoute(item.id, item.name))
        // Load the real playlist content by its Spotify id (daily mixes, etc).
        is HomeItem.Playlist ->
            if (item.id.isNotBlank()) navController.navigate(playlistRoute(item.id, item.name))
            else navController.navigate(albumRoute(item.name))
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun HomeFeedContent(navController: NavController, feed: HomeFeedModel, facet: String = "", onFacet: (String) -> Unit = {}) {
    // Mirror open.spotify.com exactly: sections render in the order the feed
    // returns them. The 2-column "shortcuts" grid is only used for the UNTITLED
    // section the web home starts with — if the feed leads with a titled section
    // ("Jump back in", "Made For …"), it renders as a titled carousel first,
    // not force-squeezed into the grid.
    // Podcasts are off for now: their shows and episodes leave the feed.
    // Kept between recompositions: a new list for every one of them would restart the rows below.
    val sections = remember(feed) {
        if (com.music.spotui.data.api.Features.PODCASTS) feed.sections
        else feed.sections.map { s -> s.copy(items = s.items.filterNot { it is HomeItem.Show }) }.filter { it.items.isNotEmpty() }
    }
    val gridSection = remember(sections) { sections.firstOrNull()?.takeIf { it.title.isBlank() } }
    val carousels = remember(sections, gridSection) { if (gridSection != null) sections.drop(1) else sections }
    val carouselKeys = remember(carousels) { uniqueKeys(carousels.map { it.title }) }
    // The shortcuts at the top load in the background, ready before a tap.
    androidx.compose.runtime.LaunchedEffect(gridSection?.items?.map { it.name }) {
        val top = gridSection?.items.orEmpty().take(8).mapNotNull { item ->
            when (item) {
                is HomeItem.Album -> item.id.takeIf { it.isNotBlank() }?.let { "album" to it }
                is HomeItem.Playlist -> item.id.takeIf { it.isNotBlank() }?.let { "playlist" to it }
                else -> null
            }
        }
        if (top.isNotEmpty()) ContextViewModel.prefetchSoon(top)
    }

    // Re-tapping the Home tab while on Home scrolls this list back to its top (official
    // behaviour): an animation over the existing items, so nothing is fetched again.
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.ui.navigation.TabReselect.home.collect {
            if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                listState.animateScrollToItem(0)
            }
        }
    }

    // The row of filters floats over the page: clear over the big cover, then a fade to the page's
    // colour once the list goes under it. Read in the draw phase only.
    val scrolled = remember(listState) { androidx.compose.runtime.derivedStateOf {
        if (listState.firstVisibleItemIndex > 0) 1f else (listState.firstVisibleItemScrollOffset / 260f).coerceIn(0f, 1f)
    } }
    val page = AppBackground
    Box(Modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = com.music.spotui.ui.components.bottomBarsSpace()),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(AppBackground.toArgb()))
    ) {
        if (gridSection != null) {
            item(key = "hero") { HomeHero(navController, gridSection.items.first()) }
            val rest = gridSection.items.drop(1)
            if (rest.isNotEmpty()) item(key = "recents") {
                HomeFeedSection(navController, gridSection.copy(title = stringResource(R.string.recents_title), items = rest), subtitles = false)
            }
        } else item(key = "top") { Spacer(Modifier.statusBarsPadding().height(52.dp)) }
        items(carousels.size, key = { carouselKeys[it] }) { i ->
            HomeFeedSection(navController, carousels[i])
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                // Always a little, for the words to read on any cover.
                drawRect(Brush.verticalGradient(0f to page.copy(alpha = .72f), .55f to page.copy(alpha = .50f), 1f to page.copy(alpha = 0f)))
                drawRect(Brush.verticalGradient(0f to page, .82f to page.copy(alpha = .96f), 1f to page.copy(alpha = 0f)), alpha = scrolled.value)
            }
            .statusBarsPadding()
            .padding(bottom = 22.dp)
    ) {
        HomeHeaderRow(navController, facet, onFacet)
    }
    }
}

/** Top row: the filters, then the profile picture (its sheet leads to Settings). */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeHeaderRow(navController: NavController, facet: String, onFacet: (String) -> Unit) {
    var showProfile by remember { androidx.compose.runtime.mutableStateOf(false) }
    if (showProfile) ProfileSheet(onOpen = { route -> showProfile = false; navController.navigate(route) }) { showProfile = false }
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.music.spotui.data.api.ProfileCache.ensure(context)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // The row's 10 dp above and below sit in each child instead, so the avatar's tap area
        // takes them in (and the margin up to the separator) without moving anything.
        modifier = Modifier.fillMaxWidth(),
    ) {
        // Scrolls sideways if the pills don't fit, like Spotify's.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(start = 13.dp, end = 8.dp),
        ) {
            // Spotify's home chips; tapping the selected one goes back to "Tout".
            com.music.spotui.ui.components.SeamChip(stringResource(R.string.filter_chip_all_label), selected = facet.isEmpty(), quiet = AppText.copy(alpha = .84f)) { onFacet("") }
            com.music.spotui.ui.components.SeamChip(stringResource(R.string.recents_content_filter_music), selected = facet == "music-chip", quiet = AppText.copy(alpha = .84f)) { onFacet("music-chip") }
            if (com.music.spotui.data.api.Features.PODCASTS) {
                com.music.spotui.ui.components.SeamChip(stringResource(R.string.ad_category_title_podcasts), selected = facet == "podcasts-chip", quiet = AppText.copy(alpha = .84f)) { onFacet("podcasts-chip") }
                com.music.spotui.ui.components.SeamChip(stringResource(R.string.audiobooks_title), selected = facet == "audiobooks-chip", quiet = AppText.copy(alpha = .84f)) { onFacet("audiobooks-chip") }
            }
        }
        val avatarUrl = com.music.spotui.data.api.ProfileCache.imageUrl
        val initial = com.music.spotui.data.api.ProfileCache.name
            ?.trim()?.firstOrNull()?.uppercase() ?: "•"
        Box(
            modifier = Modifier
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showProfile = true }
                .padding(start = 8.dp, end = 24.dp, top = 8.dp, bottom = 8.dp),
        ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(AppAccent),
        ) {
            if (avatarUrl != null) {
                GlideImage(
                    transition = CrossFade,
                    model = avatarUrl,
                    contentScale = ContentScale.Crop,
                    contentDescription = stringResource(R.string.recently_played_user_profile),
                    modifier = Modifier.size(32.dp),
                )
            } else {
                Text(
                    text = initial,
                    color = Color.Black,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        }
    }
}

/**
 * What you played last: one large cover melting into the page, its name on the dissolved foot. A tap
 * opens it, the arrow plays it.
 */
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeHero(navController: NavController, item: HomeItem) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxWidth().clickable(
            interactionSource = remember { MutableInteractionSource() }, indication = null,
        ) { prefetchHomeItem(item); onHomeItemClick(navController, item) },
    ) {
        val high = minOf(maxWidth * 1.08f, 460.dp)
        GlideImage(
            transition = CrossFade,
            modifier = Modifier.fillMaxWidth().height(high).melt(AppBackground, veil = .55f, veilEnd = .30f),
            contentScale = ContentScale.Crop,
            model = app.myspoti.host.android.Covers.large(item.imageUrl),
            failure = placeholder(R.drawable.placeholder),
            contentDescription = null,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            // Its foot a little under the cover's, on the page's own colour.
            modifier = Modifier.fillMaxWidth().padding(top = 0.dp).heightIn(min = high + 14.dp)
                .padding(start = 24.dp, end = 12.dp),
        ) {
            androidx.compose.foundation.layout.Column(Modifier.weight(1f).align(Alignment.Bottom)) {
                Text(item.name, color = AppText, style = AppType.PlayerTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                val sub = homeSubtitle(item)
                if (sub.isNotBlank()) Text(sub, color = AppText.copy(alpha = .82f), fontSize = 16.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp))
            }
            val list = when (item) {
                is HomeItem.Album -> item.id.takeIf { it.isNotBlank() }?.let { "album" to it }
                is HomeItem.Playlist -> item.id.takeIf { it.isNotBlank() }?.let { "playlist" to it }
                else -> null
            }
            if (list != null) Box(Modifier.align(Alignment.Bottom)) { HeroPlay(list.first, list.second) }
        }
    }
}

/** Plays the hero's list from its start, or pauses it when it is what plays. */
@Composable
private fun HeroPlay(type: String, id: String) {
    val vm: ContextViewModel = viewModel(key = "hero:$type:$id")
    val state = com.music.spotui.di.Graph.currentSongState
    val here = com.music.spotui.di.SongPlayer.nowPlaying.value.contextUri == "spotify:$type:$id"
    val playing = here && state.playingState.value
    var asked by remember(id) { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(asked) {
        if (!asked) return@LaunchedEffect
        vm.load(type, id)
        val page = kotlinx.coroutines.withTimeoutOrNull(15_000) {
            vm.page.first { it is Response.Success || it is Response.Error }
        }
        (page as? Response.Success)?.data?.let { p ->
            if (p.tracks.isNotEmpty()) vm.play(p, if (state.shuffle.value) p.tracks.random() else p.tracks.first())
        }
        asked = false
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(60.dp).pressable(0.9f) {
            if (here) { if (playing) com.music.spotui.di.SongPlayer.pause() else com.music.spotui.di.SongPlayer.play() } else asked = true
        },
    ) {
        com.music.spotui.ui.components.PlayPauseIcon(
            playing = playing,
            contentDescription = stringResource(if (playing) R.string.content_description_pause_button else R.string.content_description_play_button),
            tint = AppText.copy(alpha = if (asked) .5f else 1f),
            modifier = Modifier.size(38.dp),
        )
    }
}

@Composable
private fun homeSubtitle(item: HomeItem): String = when (item) {
    is HomeItem.Album -> item.subtitle
    is HomeItem.Playlist -> item.subtitle
    is HomeItem.Artist -> stringResource(R.string.artist_subtitle)
    is HomeItem.Show -> item.subtitle
}

/** A key per entry that stays with it while the others around it change: [raw], with a counter on repeats. */
private fun uniqueKeys(raw: List<String>): List<String> {
    val seen = HashMap<String, Int>()
    return raw.map { k ->
        val n = (seen[k] ?: 0) + 1
        seen[k] = n
        if (n == 1) k else "$k#$n"
    }
}

@Composable
private fun HomeFeedSection(navController: NavController, section: HomeSection, subtitles: Boolean = true) {
    Text(
        text = section.title,
        color = AppText,
        style = AppType.Section,
        maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = Modifier.padding(24.dp, 30.dp, 24.dp, 12.dp),
    )
    val keys = remember(section) { uniqueKeys(section.items.map { it.name + "|" + it.imageUrl }) }
    // Another first item (the feed refreshed): shown from its start, not from the item that was first.
    val row = androidx.compose.runtime.saveable.rememberSaveable(keys.firstOrNull(), saver = androidx.compose.foundation.lazy.LazyListState.Saver) {
        androidx.compose.foundation.lazy.LazyListState()
    }
    LazyRow(
        state = row,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(section.items.size, key = { keys[it] }) { i ->
            HomeFeedCard(section.items[i], subtitles) { onHomeItemClick(navController, section.items[i]) }
        }
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun HomeFeedCard(item: HomeItem, subtitles: Boolean, onClick: () -> Unit) {
    val isArtist = item is HomeItem.Artist
    Column(
        horizontalAlignment = if (isArtist) Alignment.CenterHorizontally else Alignment.Start,
        modifier = Modifier.pressable(0.96f, onPressHint = { prefetchHomeItem(item) }) { onClick() }
            .width(136.dp),
    ) {
        GlideImage(
            transition = CrossFade,
            modifier = Modifier
                .size(136.dp)
                .clip(if (isArtist) CircleShape else AppShapes.Cover),
            contentScale = ContentScale.Crop,
            model = item.imageUrl,
            loading = placeholder(R.drawable.placeholder),
            failure = placeholder(R.drawable.placeholder),
            contentDescription = "",
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = item.name,
            color = AppText,
            style = AppType.ItemTitle,
            
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
        )
        // Always two lines tall: a long artist mix no longer makes one card taller than its row.
        if (subtitles) Text(
            text = homeSubtitle(item),
            color = AppMuted,
            style = AppType.ItemSub,
            modifier = Modifier.padding(top = 2.dp),
            minLines = 2,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            textAlign = if (isArtist) TextAlign.Center else TextAlign.Start,
        )
    }
}

/** Profile sheet behind the avatar: account name and sign-out (in the Web Player). */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, ExperimentalGlideComposeApi::class)
@Composable
private fun ProfileSheet(onOpen: (route: String) -> Unit = {}, onDismiss: () -> Unit) {
    val name = com.music.spotui.data.api.ProfileCache.name.orEmpty()
    val avatar = com.music.spotui.data.api.ProfileCache.imageUrl
    // Opened in full: half-open, the sheet and its list both moved under the finger.
    com.music.spotui.ui.components.LookSheet(onDismissRequest = onDismiss, 
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth().then(Modifier.windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.navigationBars))
                .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 16.dp),
        ) {
            // Name and picture open your public profile, as in Spotify.
            val myId = com.music.spotui.data.api.ProfileCache.id
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()
                .clickable(enabled = myId != null) { myId?.let { onOpen(com.music.spotui.ui.navigation.profileRoute(it, name)) } }
                .padding(horizontal = com.music.spotui.ui.components.PageMargin, vertical = 8.dp)) {
                com.music.spotui.ui.components.ProfileAvatar(url = avatar, name = name, size = 52.dp)
                androidx.compose.foundation.layout.Column(Modifier.padding(start = 16.dp)) {
                    Text(name.ifBlank { stringResource(R.string.spotify_account) }, color = AppText,
                        fontFamily = com.music.spotui.ui.theme.AppSansTitle, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Normal,
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (myId != null) Text(stringResource(R.string.view_profile), color = com.music.spotui.ui.theme.AppSoft, fontSize = 14.sp, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            // Sound quality, downloads, data, battery, display: one page.
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.settings_title), stringResource(R.string.settings_detail)) { onOpen(com.music.spotui.ui.navigation.Routes.Settings.route) }
            // In-app recap: every listen on this phone, Spotify, downloads and local files.
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.recap_title), stringResource(R.string.recap_detail)) { onOpen(com.music.spotui.ui.navigation.Routes.Recap.route) }
            // The account's own listening history, as Spotify keeps it: it belongs beside the
            // recap (the local counter) because both answer "what did I listen to".
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.recents_title), stringResource(R.string.recents_detail)) { onOpen(com.music.spotui.ui.navigation.Routes.Recent.route) }
            // What the followed people are listening to (the official Friend Activity feed).
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.friends_title), stringResource(R.string.friends_detail)) { onOpen(com.music.spotui.ui.navigation.Routes.Friends.route) }
            // The Spotify account page (plan, privacy, devices), in the app's signed-in browser.
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.account_page_title), stringResource(R.string.account_page_detail)) {
                onDismiss()
                com.music.spotui.ui.screens.AccountBrowser.open(com.music.spotui.di.Graph.app, com.music.spotui.ui.screens.AccountBrowser.ACCOUNT_URL)
            }
            // About: version, Discord, source code and Ko-fi.
            var about by remember { androidx.compose.runtime.mutableStateOf(false) }
            if (about) com.music.spotui.ui.components.AboutSheet(onDismiss = { about = false })
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.creator_biography_section_title), stringResource(R.string.about_detail)) { about = true }
            com.music.spotui.ui.components.SettingAction(stringResource(R.string.connect_device_menu_logout), null) {
                onDismiss()
                com.music.spotui.di.SessionActions.logout(com.music.spotui.di.Graph.app)
            }
        }
    }
}


