package com.khaledmk.coloring.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt

@Composable
fun DrawingCanvas(
    baseBitmap: Bitmap,
    overlay: Bitmap,
    color: Int,
    strokeWidth: Float,
    tool: Tool,
    revision: State<Int>,
    onStrokeStart: () -> Unit,
    onStrokeProgress: () -> Unit,
    onTapFill: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val eraser = tool == Tool.ERASER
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

    val fillModifier = if (tool == Tool.FILL) {
        Modifier.pointerInput(baseBitmap, overlay, tool) {
            detectTapGestures { position ->
                val fit = PageFit.of(size.width.toFloat(), size.height.toFloat(), baseBitmap.width, baseBitmap.height)
                val pageX = fit.toPageX(position.x).roundToInt()
                val pageY = fit.toPageY(position.y).roundToInt()
                if (pageX in 0 until baseBitmap.width && pageY in 0 until baseBitmap.height) {
                    onTapFill(pageX, pageY)
                }
            }
        }
    } else {
        Modifier.pointerInput(baseBitmap, overlay, color, strokeWidth, eraser, tool) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val fit = PageFit.of(
                    size.width.toFloat(),
                    size.height.toFloat(),
                    baseBitmap.width,
                    baseBitmap.height
                )
                val rawX = fit.toPageX(down.position.x)
                val rawY = fit.toPageY(down.position.y)
                if (rawX < 0f || rawY < 0f || rawX > baseBitmap.width || rawY > baseBitmap.height) {
                    return@awaitEachGesture
                }
                down.consume()
                onStrokeStart()
                path.reset()
                val startX = rawX.coerceIn(0f, baseBitmap.width.toFloat())
                val startY = rawY.coerceIn(0f, baseBitmap.height.toFloat())
                path.moveTo(startX, startY)
                drawDot(overlay, startX, startY, paint)
                onStrokeProgress()

                drag(down.id) { change ->
                    val current = PageFit.of(
                        size.width.toFloat(),
                        size.height.toFloat(),
                        baseBitmap.width,
                        baseBitmap.height
                    )
                    val x = current.toPageX(change.position.x).coerceIn(0f, baseBitmap.width.toFloat())
                    val y = current.toPageY(change.position.y).coerceIn(0f, baseBitmap.height.toFloat())
                    path.lineTo(x, y)
                    drawOverlay(overlay, path, paint)
                    change.consume()
                    onStrokeProgress()
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .then(fillModifier)
    ) {
        drawIntoCanvas { canvas ->
            // Reading the revision in the draw phase invalidates only drawing on each stroke update.
            val redrawTick = revision.value
            if (redrawTick < 0) return@drawIntoCanvas
            val native: Canvas = canvas.nativeCanvas
            native.drawColor(Color.rgb(241, 243, 244))
            val fit = PageFit.of(
                size.width,
                size.height,
                baseBitmap.width,
                baseBitmap.height
            )
            native.save()
            native.translate(fit.left, fit.top)
            native.scale(fit.scale, fit.scale)
            native.drawBitmap(baseBitmap, 0f, 0f, null)
            native.drawBitmap(overlay, 0f, 0f, null)
            native.restore()
        }
    }
}

private fun drawDot(overlay: Bitmap, x: Float, y: Float, paint: Paint) {
    val dotPaint = Paint(paint).apply { style = Paint.Style.FILL }
    Canvas(overlay).drawCircle(x, y, paint.strokeWidth / 2f, dotPaint)
}

private fun drawOverlay(overlay: Bitmap, path: Path, paint: Paint) {
    Canvas(overlay).drawPath(path, paint)
}
