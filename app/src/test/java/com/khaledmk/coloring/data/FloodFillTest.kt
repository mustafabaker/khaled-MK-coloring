package com.khaledmk.coloring.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FloodFillTest {
    private val wall = 0xFF000000.toInt()
    private val paper = 0xFFFFFFFF.toInt()
    private val empty = 0x00000000
    private val red = 0xFFE53935.toInt()
    private val blue = 0xFF1E88E5.toInt()

    /** 7x5 page with two closed 2x2 boxes. */
    private fun twoBoxes(): IntArray {
        val rows = listOf(
            "BBBBBBB",
            "BWWBWWB",
            "BWWBWWB",
            "BBBBBBB",
            "BBBBBBB"
        )
        val px = IntArray(rows.size * 7)
        for (y in rows.indices) for (x in rows[y].indices) {
            px[y * 7 + x] = if (rows[y][x] == 'B') wall else paper
        }
        return px
    }

    @Test
    fun fillsOnlyTheRegionTapped() {
        val base = twoBoxes()
        val overlay = IntArray(base.size) { empty }

        val filled = FloodFill.fillPixels(base, overlay, 7, 5, 1, 1, red)

        assertEquals(4, filled)
        assertEquals(red, overlay[1 * 7 + 1])
        assertEquals(red, overlay[2 * 7 + 2])
        assertEquals(empty, overlay[1 * 7 + 4])
        assertEquals(empty, overlay[2 * 7 + 5])
    }

    @Test
    fun tappingAWallFillsNothing() {
        val base = twoBoxes()
        val overlay = IntArray(base.size) { empty }

        val filled = FloodFill.fillPixels(base, overlay, 7, 5, 0, 0, red)

        assertEquals(0, filled)
        assertEquals(0, overlay.count { it != empty })
    }

    @Test
    fun openPageFillsEveryPixel() {
        val base = IntArray(16) { paper }
        val overlay = IntArray(16) { empty }

        val filled = FloodFill.fillPixels(base, overlay, 4, 4, 0, 0, blue)

        assertEquals(16, filled)
        assertEquals(16, overlay.count { it == blue })
    }

    @Test
    fun existingPaintActsAsABoundary() {
        val base = IntArray(9) { paper }
        val overlay = IntArray(9) { empty }
        for (y in 0 until 3) overlay[y * 3 + 1] = red

        val filled = FloodFill.fillPixels(base, overlay, 3, 3, 0, 0, blue)

        assertEquals(3, filled)
        assertEquals(blue, overlay[0])
        assertEquals(red, overlay[1])
    }

    @Test
    fun refillingWithTheSameColorIsANoOp() {
        val base = twoBoxes()
        val overlay = IntArray(base.size) { empty }

        assertEquals(4, FloodFill.fillPixels(base, overlay, 7, 5, 1, 1, red))
        assertEquals(0, FloodFill.fillPixels(base, overlay, 7, 5, 2, 2, red))
    }

    @Test
    fun outOfBoundsTapFillsNothing() {
        val base = IntArray(4) { paper }
        val overlay = IntArray(4) { empty }

        assertEquals(0, FloodFill.fillPixels(base, overlay, 2, 2, -1, 0, red))
        assertEquals(0, FloodFill.fillPixels(base, overlay, 2, 2, 0, 5, red))
    }
}
