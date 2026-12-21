package com.khaledmk.coloring.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color

object PageStore {
    fun overlayFor(base: Bitmap): Bitmap =
        Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)

    fun merged(base: Bitmap, overlay: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(base.width, base.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(base, 0f, 0f, null)
        canvas.drawBitmap(overlay, 0f, 0f, null)
        return result
    }
}
