package com.khaledmk.coloring.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PageFitTest {
    @Test
    fun portraitPageInLandscapeView_fitsByHeightAndCenters() {
        val fit = PageFit.of(viewWidth = 1000f, viewHeight = 1000f, pageWidth = 600, pageHeight = 900)
        assertEquals(1000f / 900f, fit.scale, 0.0001f)
        assertEquals((1000f - 600 * fit.scale) / 2f, fit.left, 0.0001f)
        assertEquals(0f, fit.top, 0.0001f)
    }

    @Test
    fun landscapePageInPortraitView_fitsByWidthAndCenters() {
        val fit = PageFit.of(viewWidth = 800f, viewHeight = 1200f, pageWidth = 1600, pageHeight = 800)
        assertEquals(0.5f, fit.scale, 0.0001f)
        assertEquals(0f, fit.left, 0.0001f)
        assertEquals(400f, fit.top, 0.0001f)
    }

    @Test
    fun viewCenter_mapsToPageCenter() {
        val fit = PageFit.of(viewWidth = 1000f, viewHeight = 700f, pageWidth = 600, pageHeight = 900)
        assertEquals(300f, fit.toPageX(500f), 0.001f)
        assertEquals(450f, fit.toPageY(350f), 0.001f)
    }

    @Test
    fun degenerateSizes_returnSafeDefaults() {
        val fit = PageFit.of(0f, 0f, 600, 900)
        assertEquals(1f, fit.scale, 0.0001f)
        assertEquals(0f, fit.left, 0.0001f)
        assertEquals(0f, fit.top, 0.0001f)
    }
}
