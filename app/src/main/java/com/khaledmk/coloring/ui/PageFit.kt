package com.khaledmk.coloring.ui

/** Maps a page bitmap into a view using fit-center scaling, and back for touch input. */
data class PageFit(val scale: Float, val left: Float, val top: Float) {
    fun toPageX(viewX: Float): Float = (viewX - left) / scale

    fun toPageY(viewY: Float): Float = (viewY - top) / scale

    companion object {
        fun of(viewWidth: Float, viewHeight: Float, pageWidth: Int, pageHeight: Int): PageFit {
            if (viewWidth <= 0f || viewHeight <= 0f || pageWidth <= 0 || pageHeight <= 0) {
                return PageFit(1f, 0f, 0f)
            }
            val scale = minOf(viewWidth / pageWidth, viewHeight / pageHeight)
            return PageFit(
                scale = scale,
                left = (viewWidth - pageWidth * scale) / 2f,
                top = (viewHeight - pageHeight * scale) / 2f
            )
        }
    }
}
