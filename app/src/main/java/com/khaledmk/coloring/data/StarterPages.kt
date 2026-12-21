package com.khaledmk.coloring.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

object StarterPages {
    private const val W = 1200
    private const val H = 1600

    fun create(): List<Bitmap> = listOf(star(), flower(), house(), fish())

    private fun page(block: (Canvas, Paint) -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 10f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = Color.BLACK
        }
        block(canvas, paint)
        return bitmap
    }

    private fun star(): Bitmap = page { c, p ->
        val path = Path()
        val cx = 600f
        val cy = 760f
        val outer = 420f
        val inner = 180f
        for (i in 0 until 10) {
            val angle = Math.toRadians((-90 + i * 36).toDouble())
            val radius = if (i % 2 == 0) outer else inner
            val x = cx + (Math.cos(angle) * radius).toFloat()
            val y = cy + (Math.sin(angle) * radius).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        c.drawPath(path, p)
        c.drawCircle(cx, cy + 760f, 60f, p)
    }

    private fun flower(): Bitmap = page { c, p ->
        val cx = 600f
        val cy = 560f
        val petal = RectF()
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val px = cx + (Math.cos(angle) * 210).toFloat()
            val py = cy + (Math.sin(angle) * 210).toFloat()
            petal.set(px - 130, py - 130, px + 130, py + 130)
            c.drawOval(petal, p)
        }
        c.drawCircle(cx, cy, 120f, p)
        c.drawCircle(cx, cy, 55f, p)
        c.drawLine(cx, cy + 120f, cx, 1380f, p)
        val leaf = Path()
        leaf.moveTo(cx, 1000f)
        leaf.quadTo(cx + 220f, 900f, cx + 260f, 1120f)
        leaf.quadTo(cx + 120f, 1120f, cx, 1000f)
        c.drawPath(leaf, p)
        c.drawLine(cx, 1240f, 420f, 1420f, p)
        c.drawLine(cx, 1240f, 780f, 1420f, p)
    }

    private fun house(): Bitmap = page { c, p ->
        c.drawRect(300f, 700f, 900f, 1260f, p)
        val roof = Path()
        roof.moveTo(240f, 700f)
        roof.lineTo(600f, 360f)
        roof.lineTo(960f, 700f)
        roof.close()
        c.drawPath(roof, p)
        c.drawRect(530f, 960f, 700f, 1260f, p)
        c.drawCircle(665f, 1110f, 14f, p)
        c.drawRect(360f, 800f, 500f, 940f, p)
        c.drawLine(430f, 800f, 430f, 940f, p)
        c.drawLine(360f, 870f, 500f, 870f, p)
        c.drawRect(720f, 800f, 860f, 940f, p)
        c.drawLine(790f, 800f, 790f, 940f, p)
        c.drawLine(720f, 870f, 860f, 870f, p)
        c.drawCircle(1020f, 330f, 90f, p)
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45).toDouble())
            c.drawLine(
                1020f + (Math.cos(a) * 120).toFloat(),
                330f + (Math.sin(a) * 120).toFloat(),
                1020f + (Math.cos(a) * 180).toFloat(),
                330f + (Math.sin(a) * 180).toFloat(),
                p
            )
        }
    }

    private fun fish(): Bitmap = page { c, p ->
        c.drawOval(RectF(220f, 560f, 860f, 1040f), p)
        val tail = Path()
        tail.moveTo(840f, 800f)
        tail.lineTo(1080f, 600f)
        tail.lineTo(1080f, 1000f)
        tail.close()
        c.drawPath(tail, p)
        c.drawCircle(420f, 760f, 55f, p)
        c.drawCircle(420f, 760f, 18f, p)
        val gill = Path()
        gill.moveTo(560f, 640f)
        gill.quadTo(640f, 800f, 560f, 960f)
        c.drawPath(gill, p)
        val fin = Path()
        fin.moveTo(520f, 590f)
        fin.quadTo(660f, 420f, 780f, 600f)
        c.drawPath(fin, p)
        c.drawCircle(280f, 1100f, 40f, p)
        c.drawCircle(420f, 1220f, 28f, p)
        c.drawCircle(900f, 1180f, 36f, p)
    }
}
