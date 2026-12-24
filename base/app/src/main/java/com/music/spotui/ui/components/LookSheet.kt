package com.music.spotui.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.music.spotui.ui.navigation.PlayerSheet
import com.music.spotui.ui.navigation.glassIsClear
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.SHEET_SHADE
import com.music.spotui.ui.theme.SHEET_TINT
import com.music.spotui.ui.theme.Seam
import com.music.spotui.ui.theme.glassOf

/**
 * The app's bottom sheet: the bottom bar's frosted glass, a little denser for the small text on it,
 * in the colour of [field] (the playing cover's unless the sheet is about another song). Over the
 * open player it is plain: the page under the player is not what is seen behind it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(),
    field: Color = Seam.field,
    content: @Composable ColumnScope.() -> Unit,
) {
    val frost = LocalFrost.current
    val clear = glassIsClear() && !PlayerSheet.open.value
    // The glass takes in the handle and the space of the navigation bar, so both are drawn here.
    ModalBottomSheet(
        onDismissRequest = onDismissRequest, sheetState = sheetState,
        containerColor = Color.Transparent, contentColor = AppText,
        dragHandle = null, contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .frosted(frost, glassOf(field), clear, density = SHEET_TINT, shade = SHEET_SHADE)
                .windowInsetsPadding(BottomSheetDefaults.modalWindowInsets),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp, bottom = 18.dp)
                .size(width = 32.dp, height = 3.dp).background(AppText.copy(alpha = .45f), CircleShape))
            content()
        }
    }
}
