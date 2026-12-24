package com.music.spotui.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppBackground
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppSansTitle
import com.music.spotui.ui.theme.AppText

/** The name of a group of settings: large and light, as the headings of Home. */
@Composable
fun SettingHeading(text: String, modifier: Modifier = Modifier) {
    Text(text, color = AppText, fontFamily = AppSansTitle, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Normal,
        modifier = modifier.padding(start = PageMargin, end = PageMargin, top = 26.dp, bottom = 6.dp))
}

/** What a setting is called and, quieter, what it does. */
@Composable
fun SettingWords(title: String, detail: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, color = AppText, fontSize = 17.sp, lineHeight = 22.sp)
        if (!detail.isNullOrBlank()) Text(detail, color = com.music.spotui.ui.theme.AppSoft, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

/** A setting that opens or does something. */
@Composable
fun SettingAction(title: String, detail: String?, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = PageMargin, vertical = 11.dp),
    ) { SettingWords(title, detail) }
}

/** A setting that is on or off. */
@Composable
fun SettingSwitch(title: String, detail: String, checked: Boolean, enabled: Boolean = true, onChecked: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChecked)
            .padding(horizontal = PageMargin, vertical = 11.dp)
            .alpha(if (enabled) 1f else .45f),
    ) {
        SettingWords(title, detail, Modifier.weight(1f).padding(end = 20.dp))
        SeamSwitch(checked)
    }
}

/** A hairline outline when off, filled with the accent when on. */
@Composable
private fun SeamSwitch(on: Boolean) {
    val at by animateFloatAsState(if (on) 1f else 0f, tween(160), label = "switch")
    val accent = AppAccent
    val page = AppBackground
    Canvas(Modifier.size(width = 42.dp, height = 24.dp)) {
        val line = 1.5.dp.toPx()
        val round = CornerRadius(size.height / 2)
        drawRoundRect(AppMuted, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), round, Stroke(line), alpha = 1f - at)
        drawRoundRect(accent, cornerRadius = round, alpha = at)
        val inset = size.height / 2
        drawCircle(lerp(AppMuted, page, at), radius = (5 + 2 * at).dp.toPx(), center = Offset(inset + (size.width - inset * 2) * at, size.height / 2))
    }
}

/** One choice among a few words, the chosen one brighter and heavier, as the filters of the Library. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SettingChoice(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    FlowRow(modifier.fillMaxWidth().selectableGroup().padding(horizontal = PageMargin - 10.dp)) {
        for ((value, label) in options) {
            val on = value == selected
            val ink by animateColorAsState(if (on) AppAccent else AppMuted, tween(160), label = "choice")
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.selectable(on, role = Role.RadioButton) { onSelect(value) }.heightIn(min = 48.dp).padding(horizontal = 10.dp),
            ) { Text(label, color = ink, fontSize = 16.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Normal, maxLines = 1) }
        }
    }
}
