package com.khaledmk.coloring.data

/**
 * Tap-to-fill: floods the connected region under a tap with one colour.
 *
 * A pixel is a boundary when it is dark in the line-art page (or already painted
 * in the overlay). The algorithm is pure Kotlin over ARGB arrays so it can be
 * unit-tested on the JVM; [fillBitmap] is the thin Android wrapper.
 */
object FloodFill {
    const val DARK_THRESHOLD = 160
    private const val PAINTED_ALPHA = 40

    /**
     * Fills the 4-connected region containing ([startX], [startY]) in [overlayPixels]
     * with [color]. [basePixels] holds the page line art. Returns the number of
     * pixels painted (0 when the tap lands on a boundary or the region already has
     * this colour).
     */
    fun fillPixels(
        basePixels: IntArray,
        overlayPixels: IntArray,
        width: Int,
        height: Int,
        startX: Int,
        startY: Int,
        color: Int,
        darkThreshold: Int = DARK_THRESHOLD
    ): Int {
        if (width <= 0 || height <= 0) return 0
        if (startX !in 0 until width || startY !in 0 until height) return 0
        val total = width * height
        if (basePixels.size != total || overlayPixels.size != total) return 0

        val start = startY * width + startX
        if (isBoundary(basePixels[start], overlayPixels[start], darkThreshold)) return 0
        if (overlayPixels[start] == color) return 0

        val visited = BooleanArray(total)
        val stack = IntArray(total)
        var top = 0
        stack[top++] = start
        visited[start] = true
        var count = 0

        while (top > 0) {
            val idx = stack[--top]
            overlayPixels[idx] = color
            count++
            val x = idx % width
            val y = idx / width

            if (x > 0) {
                val n = idx - 1
                if (!visited[n] && !isBoundary(basePixels[n], overlayPixels[n], darkThreshold)) {
                    visited[n] = true; stack[top++] = n
                }
            }
            if (x < width - 1) {
                val n = idx + 1
                if (!visited[n] && !isBoundary(basePixels[n], overlayPixels[n], darkThreshold)) {
                    visited[n] = true; stack[top++] = n
                }
            }
            if (y > 0) {
                val n = idx - width
                if (!visited[n] && !isBoundary(basePixels[n], overlayPixels[n], darkThreshold)) {
                    visited[n] = true; stack[top++] = n
                }
            }
            if (y < height - 1) {
                val n = idx + width
                if (!visited[n] && !isBoundary(basePixels[n], overlayPixels[n], darkThreshold)) {
                    visited[n] = true; stack[top++] = n
                }
            }
        }
        return count
    }

    private fun isBoundary(base: Int, overlay: Int, darkThreshold: Int): Boolean {
        if ((overlay ushr 24) > PAINTED_ALPHA) return true
        val r = (base shr 16) and 0xFF
        val g = (base shr 8) and 0xFF
        val b = base and 0xFF
        val luminance = (299 * r + 587 * g + 114 * b) / 1000
        return luminance < darkThreshold
    }
}
