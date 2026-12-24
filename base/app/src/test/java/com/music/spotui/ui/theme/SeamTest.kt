package com.music.spotui.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.music.spotui.ui.components.meltStops
import com.music.spotui.ui.components.stripeBlocks
import com.music.spotui.ui.navigation.opensAfterPull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeamTest {
    /** A coarse walk over every colour a cover can give. */
    private val fields = (0..255 step 15).flatMap { r -> (0..255 step 15).flatMap { g -> (0..255 step 15).map { b -> Color(r, g, b) } } }

    @Test fun textReadsOnEveryCoverColour() {
        for (f in fields) assertTrue("$f ${contrast(inkOn(f), f)}", contrast(inkOn(f), f) >= 4.2f)
    }

    @Test fun whiteReadsOnTheGlassWhateverPassesUnderIt() {
        for (f in fields) {
            val glass = glassOf(f)
            // The worst page: a plain white cover right under the bar.
            val bright = glass.copy(alpha = GLASS_TINT).compositeOver(Color.White)
            assertTrue("$f ${contrast(Color.White, bright)}", contrast(Color.White, bright) >= 4.5f)
            assertEquals(Color.White, inkOn(glass))
            assertTrue("$f", contrast(glassLine(f), Color(0xFF121113)) >= 7f)
            // What is played stands out from what is left, over an ordinary dark page.
            val over = glass.copy(alpha = GLASS_TINT).compositeOver(Color(0xFF121113))
            assertTrue("$f", contrast(glassLine(f), Color.White.copy(alpha = GLASS_TRACK).compositeOver(over)) >= 4f)
        }
    }

    @Test fun secondaryTextStaysReadable() {
        for (f in fields) { val c = SeamColors(f); assertTrue("$f", contrast(c.soft.compositeOver(f), f) >= 3f)
            assertTrue("$f", contrast(c.quiet.compositeOver(f), f) >= 2.99f) }
    }

    @Test fun textReadsOnAGlassSheetWhateverIsUnderIt() {
        for (f in fields) {
            val page = Color.Black.copy(alpha = SHEET_SHADE).compositeOver(Color.White)
            val sheet = glassOf(f).copy(alpha = SHEET_TINT).compositeOver(page)
            assertTrue("$f", contrast(AppText, sheet) >= 7f)
            assertTrue("$f", contrast(AppMuted, sheet) >= 3f)
            assertTrue("$f", contrast(AppSoft.compositeOver(sheet), sheet) >= 4.5f)
            val dark = glassOf(f).copy(alpha = SHEET_TINT).compositeOver(Color(0xFF121113))
            assertTrue("$f", contrast(AppMuted, dark) >= 4.5f)
        }
    }

    @Test fun whiteReadsOnTheSheets() {
        for (f in fields) {
            assertTrue("$f", contrast(Color.White, shadeOf(f)) >= 7f)
        }
    }

    @Test fun aCoverIsWholeAboveAndGoneAtItsFoot() {
        val stops = meltStops(.55f)
        assertEquals(0f, stops.first().second, 0f)
        assertEquals(1f, stops.last().first, 0f); assertEquals(1f, stops.last().second, 0f)
        assertTrue(stops.zipWithNext().all { (a, b) -> a.first <= b.first && a.second <= b.second })
    }

    @Test fun theAccentReadsOnTheDarkPagesAndUnderBlackText() {
        for (f in fields) {
            val a = accentFrom(f)
            assertTrue("$f $a", contrast(a, Color(0xFF1B1B1F)) >= 4.5f)
            assertTrue("$f $a", contrast(a, Color.Black) >= 7f)
        }
    }

    @Test fun aCoverIsRememberedByItsColourNotItsBorder() {
        // Mostly white sleeve, a fifth of it red.
        assertEquals(Color(0xFFD02020), pickField(listOf(Swatch(0xFFFFFF, 800), Swatch(0xD02020, 200))))
        // A stray speck of colour on a grey photograph does not take over.
        assertEquals(Color(0xFF777777), pickField(listOf(Swatch(0x777777, 990), Swatch(0xFF0000, 10))))
        assertEquals(Color.Black, pickField(listOf(Swatch(0, 100))))
        assertNull(pickField(emptyList()))
    }

    @Test fun theStripeHasABlockPerSongUntilThereAreTooMany() {
        assertEquals(3, stripeBlocks(listOf(1000, 2000, 0)).size)
        assertEquals(1500f, stripeBlocks(listOf(1000, 2000, 0))[2].weight, .1f)
        val long = stripeBlocks(List(1204) { 200_000 })
        assertTrue(long.size <= 48)
        assertEquals(1203, long.last().last)
        assertTrue(long.zipWithNext().all { (a, b) -> b.first == a.last + 1 })
        assertTrue(stripeBlocks(emptyList()).isEmpty())
    }

    @Test fun aPullOpensThePlayerWhenFarEnoughOrFlicked() {
        assertTrue(opensAfterPull(.3f, 0f, 600f))
        assertFalse(opensAfterPull(.05f, 0f, 600f))
        assertTrue(opensAfterPull(.05f, -900f, 600f))
        assertFalse(opensAfterPull(.6f, 900f, 600f))
    }
}
