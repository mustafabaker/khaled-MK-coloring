package com.khaledmk.coloring.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LineArtTest {
    private fun solid(w: Int, h: Int, value: Int) = IntArray(w * h) { value }

    @Test
    fun blankImageHasNoEdges() {
        val edges = LineArt.sobelEdges(solid(16, 16, 255), 16, 16, LineArt.THRESHOLD)
        assertFalse(edges.any { it })
    }

    @Test
    fun verticalStepProducesAnEdgeAtTheBoundary() {
        val w = 8
        val h = 8
        val gray = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            gray[y * w + x] = if (x < 4) 255 else 0
        }
        val edges = LineArt.sobelEdges(gray, w, h, LineArt.THRESHOLD)
        // Boundary sits between x=3 and x=4, so the Sobel kernels respond at x=3 and x=4.
        assertTrue(edges[4 * w + 3])
        assertTrue(edges[4 * w + 4])
        assertFalse(edges[4 * w + 1])
        assertFalse(edges[4 * w + 6])
    }

    @Test
    fun smoothImageStaysClean() {
        val w = 12
        val h = 12
        // Gentle gradient: 5 levels per pixel, well below the 43 threshold.
        val gray = IntArray(w * h) { i -> (i % w) * 5 }
        val edges = LineArt.sobelEdges(gray, w, h, LineArt.THRESHOLD)
        assertFalse(edges.any { it })
    }

    @Test
    fun thresholdIsMonotonic() {
        val w = 10
        val h = 10
        val gray = IntArray(w * h) { i ->
            if ((i % w) < 5) 200 else 40
        }
        val low = LineArt.sobelEdges(gray, w, h, 43)
        val high = LineArt.sobelEdges(gray, w, h, 5000)
        assertTrue(low.any { it })
        assertFalse(high.any { it })
        assertTrue(high.indices.none { high[it] && !low[it] })
    }

    @Test
    fun tinyImagesAreHandled() {
        val edges = LineArt.sobelEdges(solid(2, 2, 0), 2, 2, 43)
        assertFalse(edges.any { it })
    }
}
