package com.khaledmk.coloring.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput

@Composable
fun DrawingCanvas(
    baseBitmap: Bitmap,
    overlay: Bitmap,
    color: Int,
    strokeWidth: Float,
    eraser: Boolean,
    onStrokeStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val paint = remember(color, strokeWidth, eraser) {
        Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            this.strokeWidth = strokeWidth
            this.color = color
            if (eraser) xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
    }
    val path = remember { Path() }
    Canvas(modifier = modifier.fillMaxSize().pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { offset ->
                onStrokeStart()
                path.reset()
                path.moveTo(offset.x, offset.y)
            },
            onDrag = { change, _ ->
                change.consume()
                path.lineTo(change.position.x, change.position.y)
                val sx = baseBitmap.width.toFloat() / size.width.coerceAtLeast(1)
                val sy = baseBitmap.height.toFloat() / size.height.coerceAtLeast(1)
                drawOverlay(overlay, path, paint, sx, sy)
            }
        )
    }) {
        drawIntoCanvas { canvas ->
            val native: Canvas = canvas.nativeCanvas
            native.drawColor(Color.WHITE)
            val scale = maxOf(size.width / baseBitmap.width, size.height / baseBitmap.height)
            val left = (size.width - baseBitmap.width * scale) / 2f
            val top = (size.height - baseBitmap.height * scale) / 2f
            native.save()
            native.translate(left, top)
            native.scale(scale, scale)
            native.drawBitmap(baseBitmap, 0f, 0f, null)
            native.drawBitmap(overlay, 0f, 0f, null)
            native.restore()
        }
    }
}

private fun drawOverlay(overlay: Bitmap, path: Path, paint: Paint, sx: Float, sy: Float) {
    val canvas = Canvas(overlay)
    canvas.save()
    canvas.scale(sx, sy)
    canvas.drawPath(path, paint)
    canvas.restore()
}
