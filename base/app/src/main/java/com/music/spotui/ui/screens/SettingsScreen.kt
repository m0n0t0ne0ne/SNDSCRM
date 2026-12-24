package com.music.spotui.ui.screens

import com.music.spotui.ui.theme.tone
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.AppMuted

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import app.myspoti.engine.R
import kotlinx.coroutines.launch
import com.music.spotui.ui.components.PageMargin
import com.music.spotui.ui.components.SettingAction
import com.music.spotui.ui.components.SettingChoice
import com.music.spotui.ui.components.SettingHeading
import com.music.spotui.ui.components.SettingSwitch
import com.music.spotui.ui.components.SettingWords
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import com.music.spotui.ui.components.StreamingQualityPicker
import com.music.spotui.ui.theme.AppBackground

/**
 * Settings, on one page: sound quality (streaming and downloads), the download source,
 * data and battery, display, language, and the player's own repair tools.
 */
@Composable
fun SettingsScreen(navController: NavController) {
    val energy by app.myspoti.power.EnergySettings.state.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize().background(AppBackground).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 24.dp, top = 14.dp)) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(com.music.spotui.ui.components.SeamIcons.back, contentDescription = stringResource(R.string.accessibility_navigate_back), tint = AppText, modifier = Modifier.size(24.dp))
            }
            Text(stringResource(R.string.settings_title), color = AppText, fontFamily = com.music.spotui.ui.theme.AppSansTitle, fontSize = 34.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 4.dp))
        }
        // One word per group, as the filters of the Library.
        var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
        val tabs = listOf(R.string.settings_section_playback, R.string.settings_tab_appearance, R.string.settings_tab_about)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = PageMargin - 11.dp, vertical = 4.dp)) {
            tabs.forEachIndexed { i, title -> com.music.spotui.ui.components.SeamChip(stringResource(title), tab == i) { tab = i } }
        }
        // Each group from its own top.
        androidx.compose.runtime.key(tab) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            if (tab == 0) {
            StreamingQualityPicker(title = R.string.quality_streaming_wifi_title)
            StreamingQualityPicker(cellular = true, title = R.string.quality_streaming_cell_title)
            var keepPlaying by remember { mutableStateOf(app.myspoti.host.android.PlaybackService.keepsPlayingOnClose(ctx)) }
            SettingSwitch(
                title = stringResource(R.string.settings_keep_playing_title),
                detail = stringResource(R.string.settings_keep_playing_detail),
                checked = keepPlaying,
                onChecked = { keepPlaying = it; app.myspoti.host.android.PlaybackService.setKeepsPlayingOnClose(ctx, it) },
            )
            var headsetSkip by remember { mutableStateOf(app.myspoti.host.android.PlaybackService.skipsOnEpisodes(ctx)) }
            SettingSwitch(
                title = stringResource(R.string.settings_headset_skip_title),
                detail = stringResource(R.string.settings_headset_skip_detail),
                checked = headsetSkip,
                onChecked = { headsetSkip = it; app.myspoti.host.android.PlaybackService.setSkipsOnEpisodes(ctx, it) },
            )
            // Lyrics: word by word (karaoke) first, or line by line with Spotify's first.
            var wordSync by remember { mutableStateOf(com.music.spotui.data.preferences.isLyricsWordSync(ctx)) }
            SettingSwitch(
                title = stringResource(R.string.lyrics_word_sync_title),
                detail = stringResource(if (wordSync) R.string.lyrics_word_sync_on else R.string.lyrics_word_sync_off),
                checked = wordSync,
                onChecked = {
                    wordSync = it
                    com.music.spotui.data.preferences.setLyricsWordSync(ctx, it)
                    com.music.spotui.data.api.LyricsApi.wordSync = it
                    com.music.spotui.data.api.LyricsApi.forgetAll()
                },
            )
            // Songs an extension streams, played by Spotify too (unheard): counted there, seen by Connect.
            if (com.music.spotui.extensions.Extensions.sources(app.myspoti.extensions.Action.AUDIO_SOURCE).isNotEmpty())
                SettingSwitch(
                    title = stringResource(R.string.settings_connect_mirror_title),
                    detail = stringResource(R.string.settings_connect_mirror_detail),
                    checked = com.music.spotui.data.preferences.ConnectMirrorPref.on,
                    onChecked = { com.music.spotui.data.preferences.ConnectMirrorPref.set(ctx, it) },
                )
            SettingHeading(stringResource(R.string.settings_section_data))
            SettingSwitch(
                title = stringResource(R.string.energy_saver_title),
                detail = stringResource(R.string.energy_saver_summary),
                checked = energy.manualSaver,
                onChecked = app.myspoti.power.EnergySettings::setSaver,
            )
            SettingSwitch(
                title = stringResource(R.string.data_saver_title),
                detail = stringResource(R.string.data_saver_summary),
                checked = com.music.spotui.data.DataSaver.enabled,
                onChecked = com.music.spotui.data.DataSaver::set,
            )
            // Battery optimization off = music and Connect keep going with the screen off.
            var exempt by remember { androidx.compose.runtime.mutableStateOf(app.myspoti.power.BatteryExemption.isExempt(ctx)) }
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                exempt = app.myspoti.power.BatteryExemption.isExempt(ctx)
            }
            SettingSwitch(
                title = stringResource(R.string.background_playback_title),
                detail = stringResource(if (exempt) R.string.background_playback_on else R.string.background_playback_off),
                checked = exempt,
                onChecked = {
                    if (exempt) ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    else app.myspoti.power.BatteryExemption.request(ctx)
                },
            )
            }
            if (tab == 1) {
            SettingSwitch(
                title = stringResource(R.string.settings_amoled_theme),
                detail = stringResource(R.string.settings_amoled_theme_subtitle),
                checked = energy.blackPreference,
                onChecked = app.myspoti.power.EnergySettings::setBlackBackground,
            )
            SettingSwitch(
                title = stringResource(R.string.settings_solid_nav_title),
                detail = stringResource(R.string.settings_solid_nav_detail),
                checked = com.music.spotui.data.preferences.SolidNavBar.on,
                onChecked = { com.music.spotui.data.preferences.SolidNavBar.set(ctx, it) },
            )
            AccentRow(com.music.spotui.data.preferences.Look.CLASSIC)
            OrientationRow()
            LanguageRow()
            }
            if (tab == 2) {
            AboutRow()
            // The hidden Web Player stuck or crashed: rebuild it without leaving the app.
            SettingAction(stringResource(R.string.restart_player_title), stringResource(R.string.restart_player_detail)) {
                app.myspoti.host.android.MyspotiRuntime.host.reload()
                // Reported: nothing said the restart happened.
                android.widget.Toast.makeText(ctx, ctx.getString(R.string.restart_player_done), android.widget.Toast.LENGTH_SHORT).show()
            }
            // The report a tester hands us. The engine's log is otherwise reachable only through
            // adb logcat, which the person reporting the bug cannot run: the label is a literal
            // rather than a string resource so this change stays out of the shared string files.
            SettingAction(stringResource(R.string.diagnostic_export_title), stringResource(R.string.diagnostic_export_detail)) {
                val file = runCatching { app.myspoti.host.android.Logbook.export(ctx) }.getOrNull()
                if (file != null) shareDiagnosticReport(ctx, file)
                else android.widget.Toast.makeText(ctx, ctx.getString(R.string.diagnostic_export_failed), android.widget.Toast.LENGTH_SHORT).show()
            }
            }
            // Clear of the mini player and the navigation bar, as every other page (96 dp left the
            // last rows, "Restart the player" among them, under the mini player).
            Spacer(Modifier.height(com.music.spotui.ui.components.bottomBarsSpace()))
        }
        }
    }
}

/** The accent colour of one look, for everyone (the same palette the supporter sheet uses). */
@Composable
private fun AccentRow(look: com.music.spotui.data.preferences.Look) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = PageMargin, vertical = 11.dp)) {
        SettingWords(stringResource(R.string.supporter_accent), null)
        val ring = AppText
        @Composable fun dot(color: Color, picked: Boolean) = androidx.compose.foundation.Canvas(Modifier.size(28.dp)) {
            drawCircle(color, radius = (if (picked) 9 else 12).dp.toPx())
            if (picked) drawCircle(ring, radius = 13.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).selectableGroup()) {
            // The playing cover's own colour, brightened: changes with the music.
            val fromCover = com.music.spotui.ui.theme.Seam.accentFromCover
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
                    .selectable(fromCover, role = Role.RadioButton) { com.music.spotui.ui.theme.Seam.setAccentFromCover(ctx, true) }
                    .heightIn(min = 48.dp),
            ) {
                dot(com.music.spotui.ui.theme.Seam.accent, fromCover)
                Text(stringResource(R.string.accent_from_cover), color = if (fromCover) AppText else AppMuted, fontSize = 16.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    fontWeight = if (fromCover) FontWeight.ExtraBold else FontWeight.Normal, modifier = Modifier.padding(start = 8.dp, end = 4.dp))
            }
            for (a in com.music.spotui.data.api.SupportReminder.Accent.entries) {
                val picked = !fromCover && com.music.spotui.data.api.SupportReminder.accentOf(look) == a
                val name = stringResource(when (a) {
                    com.music.spotui.data.api.SupportReminder.Accent.GREEN -> R.string.color_green
                    com.music.spotui.data.api.SupportReminder.Accent.BLUE -> R.string.color_blue
                    com.music.spotui.data.api.SupportReminder.Accent.PURPLE -> R.string.color_purple
                    com.music.spotui.data.api.SupportReminder.Accent.PINK -> R.string.color_pink
                    com.music.spotui.data.api.SupportReminder.Accent.ORANGE -> R.string.color_orange
                })
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = 40.dp, height = 48.dp)
                        .semantics { contentDescription = name }
                        .selectable(picked, role = Role.RadioButton) {
                            com.music.spotui.data.api.SupportReminder.setAccent(ctx, look, a)
                            com.music.spotui.ui.theme.Seam.setAccentFromCover(ctx, false)
                        },
                ) { dot(a.color, picked) }
            }
        }
    }
}

/** Screen rotation: portrait (default), automatic or landscape. */
@Composable
private fun OrientationRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val pref = com.music.spotui.data.preferences.OrientationPref
    Column(Modifier.fillMaxWidth().padding(top = 11.dp)) {
        SettingWords(stringResource(R.string.settings_rotation_title), null, Modifier.padding(horizontal = PageMargin))
        SettingChoice(
            listOf(
                pref.PORTRAIT to stringResource(R.string.settings_rotation_portrait),
                pref.AUTO to stringResource(R.string.settings_rotation_auto),
                pref.LANDSCAPE to stringResource(R.string.settings_rotation_landscape),
            ),
            pref.mode,
        ) { pref.set(ctx, it) }
    }
}

/** "App language": Automatic (French or English) or any language with Spotify's labels. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun LanguageRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val current = remember { com.music.spotui.data.AppLanguage.current(ctx) }
    var picking by remember { androidx.compose.runtime.mutableStateOf(false) }
    val auto = stringResource(R.string.language_auto)
    fun label(tag: String) = if (tag == com.music.spotui.data.AppLanguage.SYSTEM) auto else com.music.spotui.data.AppLanguage.nativeName(tag)
    SettingAction(stringResource(R.string.settings_item_app_language_title), label(current)) { picking = true }
    if (picking) com.music.spotui.ui.components.LookSheet(
        onDismissRequest = { picking = false },
    ) {
        androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
            item {
                SettingHeading(stringResource(R.string.settings_item_app_language_title))
                Text(stringResource(R.string.language_partial_note), color = com.music.spotui.ui.theme.AppSoft, fontSize = 14.sp, lineHeight = 18.sp,
                    modifier = Modifier.padding(start = PageMargin, end = PageMargin, bottom = 8.dp))
            }
            items(com.music.spotui.data.AppLanguage.AVAILABLE.size) { i ->
                val tag = com.music.spotui.data.AppLanguage.AVAILABLE[i]
                val selected = tag == current
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable {
                        picking = false
                        if (!selected) {
                            com.music.spotui.data.AppLanguage.apply(ctx, tag)
                            // Screens take the new language when the activity is rebuilt.
                            generateSequence(ctx) { (it as? android.content.ContextWrapper)?.baseContext }
                                .filterIsInstance<android.app.Activity>().firstOrNull()?.recreate()
                        }
                    }.padding(horizontal = PageMargin, vertical = 8.dp),
                ) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(label(tag), color = if (selected) com.music.spotui.ui.theme.AppAccent else AppText, fontSize = 17.sp)
                        if (tag == com.music.spotui.data.AppLanguage.SYSTEM)
                            Text(stringResource(R.string.language_auto_detail), color = com.music.spotui.ui.theme.AppSoft, fontSize = 14.sp, lineHeight = 18.sp)
                    }
                    if (selected) Icon(com.music.spotui.ui.components.SeamIcons.check, null, tint = com.music.spotui.ui.theme.AppAccent)
                }
            }
        }
    }
}

/** "Remove all downloads", with the space they take; asks first, like the official app. */
@Composable
private fun RemoveDownloadsRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var ask by remember { androidx.compose.runtime.mutableStateOf(false) }
    val size = android.text.format.Formatter.formatShortFileSize(ctx, com.music.spotui.data.offline.OfflineStore.totalBytes())
    androidx.compose.foundation.layout.Column(
        Modifier.fillMaxWidth().clickable { ask = true }.padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Text(stringResource(R.string.settings_item_remove_downloads_title), color = AppText, fontSize = 16.sp)
        Text(stringResource(R.string.downloads_size, size), color = AppMuted, fontSize = 12.sp)
    }
    if (ask) androidx.compose.material3.AlertDialog(
        onDismissRequest = { ask = false },
        containerColor = tone(0xFF282828),
        title = { Text(stringResource(R.string.settings_storage_remove_downloads_dialog_title), color = AppText) },
        text = { Text(stringResource(R.string.playlist_entity_remove_download_dialog_description), color = AppMuted) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                ask = false
                com.music.spotui.data.offline.OfflineDownloader.removeAll()
            }) { Text(stringResource(R.string.playlist_entity_remove_download_dialog_positive_button), color = com.music.spotui.ui.theme.AppAccent) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { ask = false }) {
                Text(stringResource(R.string.add_to_playlist_button_cancel), color = AppText)
            }
        },
    )
}



/** The app, its version, and whose work it is built on. */
@Composable
private fun AboutRow() {
    Column(Modifier.fillMaxWidth().padding(start = PageMargin, end = PageMargin, top = 14.dp, bottom = 12.dp)) {
        Text("SoundScream", color = AppText, fontFamily = com.music.spotui.ui.theme.AppSansTitle, fontSize = 29.sp, lineHeight = 34.sp)
        Text(stringResource(R.string.settings_about_version, app.myspoti.engine.BuildConfig.VERSION_NAME), color = AppText, fontSize = 16.sp,
            modifier = Modifier.padding(top = 4.dp))
        Text(stringResource(R.string.about_free), color = AppMuted, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 10.dp))
    }
}

/**
 * Hands the exported report to the share sheet. The file goes through the app's FileProvider;
 * if the provider refuses the path (external storage absent), the report's own path is shared
 * instead, so the tester still has something to send.
 */
internal fun shareDiagnosticReport(context: android.content.Context, file: java.io.File) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_SUBJECT, "SoundScream diagnostic report")
    }
    val uri = runCatching {
        androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
    if (uri != null) {
        send.type = "application/octet-stream"
        send.putExtra(android.content.Intent.EXTRA_STREAM, uri)
        send.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } else {
        send.putExtra(android.content.Intent.EXTRA_TEXT, "SoundScream diagnostic report: ${file.absolutePath}")
    }
    context.startActivity(android.content.Intent.createChooser(send, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}
