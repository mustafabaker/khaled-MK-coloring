package com.khaledmk.coloring.data

import android.graphics.Bitmap
import kotlin.math.hypot

/**
 * Turns a coloured picture or photo into a black-and-white colouring page.
 *
 * [sobelEdges] is pure Kotlin over a grayscale buffer so it can be unit-tested on
 * the JVM; [toLineArt] is the Android wrapper that downsizes the image first.
 */
object LineArt {
    const val THRESHOLD = 43
    const val MAX_DIM = 1080

    /** Returns a mask of size width*height where `true` means "edge" (draw black). */
    fun sobelEdges(gray: IntArray, width: Int, height: Int, threshold: Int): BooleanArray {
        val edges = BooleanArray(width * height)
        if (width < 3 || height < 3) return edges
        if (gray.size < width * height) return edges
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val i = row + x
                val tl = gray[i - width - 1]
                val tc = gray[i - width]
                val tr = gray[i - width + 1]
                val ml = gray[i - 1]
                val mr = gray[i + 1]
                val bl = gray[i + width - 1]
                val bc = gray[i + width]
                val br = gray[i + width + 1]
                val gx = -tl - 2 * ml - bl + tr + 2 * mr + br
                val gy = -tl - 2 * tc - tr + bl + 2 * bc + br
                if (hypot(gx.toFloat(), gy.toFloat()) > threshold) {
                    edges[i] = true
                }
            }
        }
        return edges
    }

    /** Scales [src] down to [MAX_DIM] on the long side and returns its line-art bitmap. */
    fun toLineArt(src: Bitmap, threshold: Int = THRESHOLD): Bitmap {
        val longest = maxOf(src.width, src.height)
        val work = if (longest > MAX_DIM) {
            val scale = MAX_DIM.toFloat() / longest
            Bitmap.createScaledBitmap(
                src,
                maxOf(1, (src.width * scale).toInt()),
                maxOf(1, (src.height * scale).toInt()),
                true
            )
        } else src
        val w = work.width
        val h = work.height
        val px = IntArray(w * h)
        work.getPixels(px, 0, w, 0, 0, w, h)
        val gray = IntArray(w * h)
        for (i in px.indices) {
            val p = px[i]
            val a = (p ushr 24) and 0xFF
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            // Composite over white so transparent pixels read as paper, not ink.
            val rr = (r * a + 255 * (255 - a)) / 255
            val gg = (g * a + 255 * (255 - a)) / 255
            val bb = (b * a + 255 * (255 - a)) / 255
            gray[i] = (299 * rr + 587 * gg + 114 * bb) / 1000
        }
        val edges = sobelEdges(gray, w, h, threshold)
        val out = IntArray(w * h) { if (edges[it]) BLACK else WHITE }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        if (work !== src) work.recycle()
        return result
    }

    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()
}
