package com.music.spotui.ui.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.music.spotui.ui.theme.AppShade

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.ui.res.stringResource
import app.myspoti.engine.R

import androidx.compose.foundation.layout.height

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.music.spotui.ui.components.MiniPlayer
import com.music.spotui.ui.components.frosted
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

import androidx.compose.foundation.layout.navigationBarsPadding

/**
 * What re-tapping the tab you are already on does in the official app: Home and Library
 * scroll their list back to the top without reloading anything, Search focuses its field.
 * The bar only sees the tap; the list state and the text field live inside the screens,
 * so the tap is published here and each screen collects its own event.
 */
object TabReselect {
    // replay = 0 + a one-slot buffer: a tap is never held back, and a tap that lands while
    // the screen is not composed is simply dropped rather than replayed on the next visit.
    private val _home = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(
        extraBufferCapacity = 1, onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    private val _library = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(
        extraBufferCapacity = 1, onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    private val _search = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(
        extraBufferCapacity = 1, onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )

    val home: kotlinx.coroutines.flow.SharedFlow<Unit> = _home
    val library: kotlinx.coroutines.flow.SharedFlow<Unit> = _library
    val search: kotlinx.coroutines.flow.SharedFlow<Unit> = _search

    fun emit(route: String) {
        when (route) {
            Routes.Home.route -> _home.tryEmit(Unit)
            Routes.Library.route -> _library.tryEmit(Unit)
            Routes.Search.route -> _search.tryEmit(Unit)
        }
    }
}

class NoRippleInteractionSource : MutableInteractionSource {

    override val interactions: Flow<Interaction> = emptyFlow()

    override suspend fun emit(interaction: Interaction) {}

    override fun tryEmit(interaction: Interaction) = true
}

/** Height of the three words, and the inset of their row. */
internal val TabsHeight = 48.dp
private val TabsInset = 12.dp
private const val HOLD_MS = 380L

/** Whether the page shows through the bar: not when a black bar is asked for, nor when saving battery. */
@Composable
internal fun glassIsClear(): Boolean {
    val energy by app.myspoti.power.EnergySettings.state.collectAsStateWithLifecycle()
    return !com.music.spotui.data.preferences.SolidNavBar.on && !energy.policy.saverEnabled
}

/** The bar's colour and what is written on it; black when Settings, Display says so (from #15). */
@Composable
internal fun barColors(): com.music.spotui.ui.theme.SeamColors {
    val target = if (com.music.spotui.data.preferences.SolidNavBar.on) AppShade
        else com.music.spotui.ui.theme.glassOf(com.music.spotui.ui.theme.Seam.field)
    val field by androidx.compose.animation.animateColorAsState(target, androidx.compose.animation.core.tween(450), label = "barField")
    // The ink is the target colour's, so it flips once instead of passing through grey.
    return com.music.spotui.ui.theme.SeamColors(field, com.music.spotui.ui.theme.inkOn(target))
}

/**
 * The bottom bar: the song playing and three words, on frosted glass of the cover's colour.
 * The page shows through, blurred, and the song's progress is its edge. No icons: the place you are in is the brighter word. The words answer a tap,
 * a slide along them, or a hold for their shortcuts.
 */
@Composable
fun MainBottomNavigation(navController: NavHostController, bottomBarState: MutableState<Boolean>, bottomBarPlayerState : MutableState<Boolean>, frost: com.music.spotui.ui.components.Frost) {

    val navItems = remember { listOf(Routes.Home, Routes.Search, Routes.Library) }
    // Visibility follows the screen actually shown (not flags each screen sets,
    // which raced during transitions and left the mini player over the full one).
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route
    val fullScreen = currentRoute == Routes.Player.route || currentRoute == Routes.Queue.route
    val hasTrack = com.music.spotui.di.Graph.currentSongState.title.value.isNotBlank()

    // The tab the user is in, even on one of its sub-pages (album, artist…).
    var selectedTab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(Routes.Home.route) }
    if (navItems.any { it.route == currentRoute }) selectedTab = currentRoute!!

    val colors = barColors()
    val line by androidx.compose.animation.animateColorAsState(
        com.music.spotui.ui.theme.glassLine(com.music.spotui.ui.theme.Seam.field), androidx.compose.animation.core.tween(450), label = "barLine")
    val darkIcons = !fullScreen && colors.ink != Color.White
    androidx.compose.runtime.SideEffect { com.music.spotui.ui.theme.Seam.darkNavIcons = darkIcons }

    // Standard bottom-tab navigation: each tab keeps its state (no reload, scroll kept).
    fun go(route: String, fresh: Boolean = false) {
        selectedTab = route
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            // Home always opens Home itself (its scroll kept), not the page last left open
            // from it (a playlist, an artist…).
            restoreState = !fresh && route != Routes.Home.route
        }
    }
    fun tap(route: String) {
        com.music.spotui.ui.navigation.ShortcutMenu.close()
        when {
            route != selectedTab -> go(route)
            // Already on the tab's own page: only the re-tap shortcut (scroll to top, or focus search).
            currentRoute == route -> TabReselect.emit(route)
            // On one of its sub-pages: back to its root page first.
            !navController.popBackStack(route, inclusive = false) -> navController.navigate(route) { launchSingleTop = true }
        }
    }
    androidx.compose.runtime.SideEffect {
        ShortcutMenu.run = { tab, shortcut ->
            if (shortcut.onTab != null || tab != selectedTab) {
                if (currentRoute != tab) go(tab, fresh = true)
                shortcut.onTab?.invoke()
            }
            shortcut.route?.let { r -> navController.navigate(r) { launchSingleTop = true } }
        }
    }

    // No motion of its own: the bar sits above the pages, so sliding it while the
    // player rises (or collapses behind it) made one gesture look like two.
    AnimatedVisibility(
        visible = !fullScreen,
        enter = androidx.compose.animation.EnterTransition.None,
        exit = androidx.compose.animation.ExitTransition.None,
    ) {
        Column(
            Modifier.fillMaxWidth().frosted(frost, colors.field, clear = glassIsClear()),
        ) {
            AnimatedVisibility(
                visible = hasTrack,
                enter = androidx.compose.animation.expandVertically(expandFrom = Alignment.Top),
                exit = androidx.compose.animation.shrinkVertically(shrinkTowards = Alignment.Top),
            ) { MiniPlayer(colors, line) }
            SeamTabs(
                items = navItems,
                selected = navItems.indexOfFirst { it.route == selectedTab }.coerceAtLeast(0),
                colors = colors,
                onTap = { tap(navItems[it].route) },
                onSlide = { if (navItems[it].route != selectedTab) go(navItems[it].route) },
                modifier = Modifier.navigationBarsPadding(),
            )
        }
    }
}

/**
 * The three words, one touch area: where the finger goes down, how long it stays and where it
 * leaves decide between a tap, a slide and a hold.
 */
@Composable
private fun SeamTabs(
    items: List<Routes>,
    selected: Int,
    colors: com.music.spotui.ui.theme.SeamColors,
    onTap: (Int) -> Unit,
    onSlide: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val reduce = com.music.spotui.ui.look.rememberReduceMotion()
    // Where the light is, in tabs (0 .. 2). Under the finger while it slides.
    val at = remember { androidx.compose.animation.core.Animatable(selected.toFloat()) }
    var sliding by remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(selected, sliding) {
        if (sliding) return@LaunchedEffect
        if (reduce) at.snapTo(selected.toFloat())
        else at.animateTo(selected.toFloat(), androidx.compose.animation.core.tween(240, easing = Decelerate))
    }
    val tap by androidx.compose.runtime.rememberUpdatedState(onTap)
    val slide by androidx.compose.runtime.rememberUpdatedState(onSlide)
    val current by androidx.compose.runtime.rememberUpdatedState(selected)
    var origin by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var pressed by remember { androidx.compose.runtime.mutableIntStateOf(-1) }

    // Left to right in every language, so the light, the finger and the tabs always agree.
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
    Box(
        modifier
            .fillMaxWidth()
            .height(TabsHeight)
            .onGloballyPositioned {
                origin = it.positionInWindow()
                ShortcutMenu.barTop = origin.y
            }
            .pointerInput(items) {
                val inset = TabsInset.toPx()
                fun tabWidth() = (size.width - inset * 2) / items.size
                fun indexAt(x: Float) = ((x - inset) / tabWidth()).toInt().coerceIn(items.indices)
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val first = indexAt(down.position.x)
                    // A menu left open: a tap on the bar only closes it.
                    val wasOpen = ShortcutMenu.tab != null
                    if (wasOpen) ShortcutMenu.close()
                    pressed = first
                    var moved = false
                    // null: still down and still after HOLD_MS.
                    val ended = withTimeoutOrNull(HOLD_MS) {
                        while (true) {
                            val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                            if (c.changedToUp()) { c.consume(); return@withTimeoutOrNull true }
                            if (!c.pressed || c.isConsumed) return@withTimeoutOrNull false
                            if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) { moved = true; return@withTimeoutOrNull false }
                        }
                        @Suppress("UNREACHABLE_CODE") false
                    }
                    pressed = -1
                    when {
                        ended == true -> if (!wasOpen) tap(first)
                        ended == null -> {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                            ShortcutMenu.open(items[first].route)
                            var row = -1
                            var up = false
                            while (true) {
                                val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                ShortcutMenu.hover(origin + c.position)
                                if (ShortcutMenu.hovered != row) {
                                    row = ShortcutMenu.hovered
                                    if (row >= 0) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                }
                                up = c.changedToUp()
                                c.consume()
                                if (!c.pressed) break
                            }
                            // Taken away by the system (a call, the back gesture): nothing is chosen.
                            if (up) ShortcutMenu.release() else ShortcutMenu.close()
                        }
                        moved -> {
                            sliding = true
                            try {
                                while (true) {
                                    val c = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                    val pos = ((c.position.x - inset) / tabWidth() - .5f).coerceIn(0f, items.lastIndex.toFloat())
                                    scope.launch { at.snapTo(pos) }
                                    val to = pos.roundToInt()
                                    if (to != current) {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                        slide(to)
                                    }
                                    c.consume()
                                    if (!c.pressed) break
                                }
                            } finally { sliding = false }
                        }
                    }
                }
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = TabsInset).height(TabsHeight)) {
            items.forEachIndexed { i, item ->
                val label = if (item.labelRes != 0) stringResource(item.labelRes) else item.label
                val shortcuts = stringResource(R.string.tab_shortcuts)
                val under by remember(i) { androidx.compose.runtime.derivedStateOf { (1f - kotlin.math.abs(at.value - i)).coerceIn(0f, 1f) } }
                val here by remember(i) { androidx.compose.runtime.derivedStateOf { under > .5f } }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { alpha = if (pressed == i) 1f else .74f + .26f * under }
                        // The touch area above does the work; this is the same for a screen reader.
                        .clearAndSetSemantics {
                            contentDescription = label
                            role = androidx.compose.ui.semantics.Role.Tab
                            this.selected = i == current
                            onClick { tap(i); true }
                            onLongClick(shortcuts) { ShortcutMenu.open(item.route); true }
                        },
                ) {
                    Text(
                        label, color = colors.ink, fontSize = 16.sp, lineHeight = 20.sp,
                        fontWeight = if (here) FontWeight.ExtraBold else FontWeight.Normal,
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    }
}
