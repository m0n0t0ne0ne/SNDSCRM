package com.music.spotui.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R

/**
 * UI typeface: Jost (SIL Open Font License 1.1, licenses/Jost-OFL.txt), one variable file with each
 * weight picked through its "wght" axis. Latin and Cyrillic; other scripts use the phone's own font.
 *
 * The app is set light. Screens still ask for Bold and ExtraBold to say "this matters more"; here
 * those come out only a step or two heavier than the text around them, so the whole app stays light
 * from this one place.
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun cut(asked: Int, drawn: Int) = Font(
    R.font.jost,
    weight = FontWeight(asked),
    variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
        androidx.compose.ui.text.font.FontVariation.weight(drawn),
    ),
)
private fun family(vararg cuts: Pair<Int, Int>) = FontFamily(cuts.map { (asked, drawn) -> cut(asked, drawn) })

/** Text, rows, buttons. */
val AppSans = family(300 to 300, 400 to 400, 500 to 420, 600 to 450, 700 to 460, 800 to 500, 900 to 500)
/** Headings, titles, lyrics: large, so light. */
val AppSansTitle = family(400 to 300, 700 to 300, 800 to 300, 900 to 340)

// Kept as an alias so existing references (Theme.kt etc.) don't break.
val Montserrat = AppSans

private val base = TextStyle(fontFamily = AppSans)
private val title = TextStyle(fontFamily = AppSansTitle, fontWeight = FontWeight.ExtraBold)

/*
 * A real scale instead of one size for everything: large light titles for page headers,
 * quieter section titles, and comfortable body text.
 */
val Typography = Typography(
    displayLarge = title.copy(fontSize = 52.sp, lineHeight = 54.sp, letterSpacing = 0.sp),
    displayMedium = title.copy(fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = 0.sp),
    displaySmall = title.copy(fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = 0.sp),
    headlineLarge = title.copy(fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = 0.sp),
    headlineMedium = title.copy(fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = 0.sp),
    headlineSmall = title.copy(fontSize = 23.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    titleLarge = base.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleMedium = base.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
    titleSmall = base.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold),
    bodyLarge = base.copy(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = base.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = base.copy(fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = base.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = base.copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
)

/** Named styles the classic screens use directly, so they share one scale. */
object AppType {
    /** "Good evening", page titles in the top bar. */
    val Greeting = title.copy(fontSize = 30.sp, lineHeight = 32.sp, letterSpacing = 0.sp)
    /** Home and artist section titles ("Made for you", "Popular"). */
    val Section = title.copy(fontSize = 23.sp, lineHeight = 28.sp, letterSpacing = 0.sp)
    /** Album, playlist and artist names in the page header. */
    val PageTitle = title.copy(fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = 0.sp)
    /** Artist name over the hero image. */
    val Hero = title.copy(fontSize = 46.sp, lineHeight = 50.sp, letterSpacing = 0.sp)
    /** Song title in the full player. */
    val PlayerTitle = title.copy(fontSize = 29.sp, lineHeight = 33.sp, letterSpacing = 0.sp)
    /** Card and row titles. */
    val ItemTitle = base.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    /** Card and row subtitles. */
    val ItemSub = base.copy(fontSize = 14.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal)
    /** Small uppercase labels ("ALBUM", "PLAYING FROM"). */
    val Eyebrow = base.copy(fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
}
