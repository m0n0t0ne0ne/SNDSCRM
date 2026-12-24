package com.music.spotui.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReflectionTest {
    private fun cover(paint: (Int, Int) -> Int) = CoverPixels(128, 128, IntArray(128 * 128) { paint(it % 128, it / 128) })
    private fun make(c: CoverPixels) = backdrop(c, artAspect = 1.32f, pageAspect = 2.22f, seam = .595f, seed = 7)
    private fun Backdrop.lum(x: Int, y: Int) = argb[y * width + x].let { luminance((it shr 16 and 0xFF) / 255f, (it shr 8 and 0xFF) / 255f, (it and 0xFF) / 255f) }

    @Test fun underItsFootTheCoverGoesBackUp() {
        // Blue above, a red band at the foot: red on both sides of the seam, blue again further down.
        val m = make(cover { _, y -> if (y > 90) 0xFFC02020.toInt() else 0xFF2030C0.toInt() })
        fun red(y: Int) = m.argb[y * m.width + 18].let { (it shr 16 and 0xFF) > (it and 0xFF) }
        val seam = (m.height * .595f).toInt()
        assertTrue(red(seam - 2)); assertTrue(red(seam + 2)); assertFalse(red(m.height - 4)); assertFalse(red(m.height - 6))
    }

    @Test fun theSameCoverAlwaysGetsTheSame() {
        val c = cover { x, y -> (0xFF shl 24) or (x * 2 shl 16) or (y * 2) }
        assertTrue(make(c).argb.contentEquals(make(c).argb))
    }

    @Test fun theCoverIsWholeToMoreThanHalfAndGoneAtItsFoot() {
        val stops = footStops()
        assertEquals(.58f, stops.first().first, .001f); assertEquals(1f, stops.first().second, .001f)
        assertEquals(1f, stops.last().first, .001f); assertEquals(0f, stops.last().second, .001f)
        stops.zipWithNext { a, b -> assertTrue(a.first < b.first && a.second >= b.second) }
    }

    @Test fun whatIsWrittenReadsOnEveryCover() {
        val covers = listOf(
            cover { _, _ -> 0xFFFFFFFF.toInt() }, cover { _, _ -> 0xFF000000.toInt() }, cover { _, _ -> 0xFF808080.toInt() },
            cover { x, _ -> if (x < 64) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() },
            cover { x, y -> if ((x / 32 + y / 32) % 2 == 0) 0xFFFFE000.toInt() else 0xFF101040.toInt() },
        )
        for ((n, c) in covers.withIndex()) {
            val m = make(c)
            for (y in (m.height * .595f).toInt() until m.height) for (x in 0 until m.width) {
                val l = m.lum(x, y)
                if (m.whiteInk) assertTrue("cover $n: $l", l <= WHITE_INK_MAX + .01f) else assertTrue("cover $n: $l", l >= BLACK_INK_MIN - .01f)
            }
        }
        assertFalse(make(covers[0]).whiteInk); assertTrue(make(covers[1]).whiteInk)
    }

    @Test fun theHeaderGoesByWhatIsBehindItNotTheCorners() {
        // Dark hair in the middle, bright at both sides.
        val m = make(cover { x, _ -> if (x in 34..94) 0xFF201810.toInt() else 0xFFFFFFF0.toInt() })
        assertTrue(m.topWhiteInk)
    }

    @Test fun theHeaderHasItsOwnInk() {
        val m = make(cover { _, y -> if (y < 50) 0xFF101010.toInt() else 0xFFF0E0B0.toInt() })
        assertTrue(m.topWhiteInk); assertFalse(m.whiteInk)
    }

    @Test fun anOddCoverAndAWidePageWork() {
        val m = backdrop(CoverPixels(3, 7, IntArray(21) { 0xFF336699.toInt() }), .5f, .5f, .9f, 1)
        assertEquals(m.width * m.height, m.argb.size)
    }
}
