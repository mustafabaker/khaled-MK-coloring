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

    fun create(): List<Bitmap> = listOf(
        cat(),
        bunny(),
        dinosaur(),
        elephant(),
        butterfly(),
        lionCub(),
        star(),
        flower(),
        house(),
        fish()
    )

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

    private fun cat(): Bitmap = page { c, p ->
        // ears
        val leftEar = Path().apply {
            moveTo(360f, 520f); lineTo(290f, 280f); lineTo(520f, 420f); close()
        }
        val rightEar = Path().apply {
            moveTo(840f, 520f); lineTo(910f, 280f); lineTo(680f, 420f); close()
        }
        c.drawPath(leftEar, p); c.drawPath(rightEar, p)
        // inner ears
        val leftInner = Path().apply {
            moveTo(380f, 500f); lineTo(340f, 340f); lineTo(500f, 440f); close()
        }
        val rightInner = Path().apply {
            moveTo(820f, 500f); lineTo(860f, 340f); lineTo(700f, 440f); close()
        }
        c.drawPath(leftInner, p); c.drawPath(rightInner, p)
        // face
        c.drawOval(RectF(260f, 390f, 940f, 980f), p)
        // eyes
        c.drawCircle(470f, 620f, 42f, p)
        c.drawCircle(470f, 630f, 16f, p)
        c.drawCircle(730f, 620f, 42f, p)
        c.drawCircle(730f, 630f, 16f, p)
        // nose + mouth
        val nose = Path().apply {
            moveTo(600f, 700f); lineTo(560f, 760f); lineTo(640f, 760f); close()
        }
        c.drawPath(nose, p)
        c.drawLine(600f, 760f, 600f, 820f, p)
        val mouthL = Path().apply { moveTo(600f, 820f); quadTo(560f, 860f, 520f, 830f) }
        val mouthR = Path().apply { moveTo(600f, 820f); quadTo(640f, 860f, 680f, 830f) }
        c.drawPath(mouthL, p); c.drawPath(mouthR, p)
        // whiskers
        c.drawLine(420f, 760f, 220f, 720f, p)
        c.drawLine(420f, 800f, 220f, 810f, p)
        c.drawLine(420f, 840f, 220f, 900f, p)
        c.drawLine(780f, 760f, 980f, 720f, p)
        c.drawLine(780f, 800f, 980f, 810f, p)
        c.drawLine(780f, 840f, 980f, 900f, p)
        // body
        c.drawOval(RectF(360f, 930f, 840f, 1360f), p)
        // paws
        c.drawOval(RectF(390f, 1280f, 540f, 1400f), p)
        c.drawOval(RectF(660f, 1280f, 810f, 1400f), p)
        c.drawLine(465f, 1340f, 465f, 1400f, p)
        c.drawLine(735f, 1340f, 735f, 1400f, p)
        // tail
        val tail = Path().apply { moveTo(820f, 1180f); quadTo(1020f, 1100f, 980f, 1320f) }
        c.drawPath(tail, p)
    }

    private fun bunny(): Bitmap = page { c, p ->
        // long ears
        c.drawRoundRect(RectF(390f, 180f, 530f, 560f), 80f, 80f, p)
        c.drawRoundRect(RectF(670f, 180f, 810f, 560f), 80f, 80f, p)
        c.drawRoundRect(RectF(420f, 240f, 500f, 520f), 50f, 50f, p)
        c.drawRoundRect(RectF(700f, 240f, 780f, 520f), 50f, 50f, p)
        // face
        c.drawOval(RectF(300f, 470f, 900f, 980f), p)
        // cheeks
        c.drawCircle(420f, 760f, 55f, p)
        c.drawCircle(780f, 760f, 55f, p)
        // eyes
        c.drawCircle(480f, 660f, 38f, p)
        c.drawCircle(492f, 670f, 14f, p)
        c.drawCircle(720f, 660f, 38f, p)
        c.drawCircle(732f, 670f, 14f, p)
        // nose/mouth
        c.drawCircle(600f, 760f, 28f, p)
        val m1 = Path().apply { moveTo(600f, 788f); quadTo(560f, 840f, 530f, 810f) }
        val m2 = Path().apply { moveTo(600f, 788f); quadTo(640f, 840f, 670f, 810f) }
        c.drawPath(m1, p); c.drawPath(m2, p)
        c.drawLine(600f, 788f, 600f, 830f, p)
        // teeth
        c.drawRoundRect(RectF(575f, 830f, 600f, 880f), 8f, 8f, p)
        c.drawRoundRect(RectF(600f, 830f, 625f, 880f), 8f, 8f, p)
        // body
        c.drawOval(RectF(340f, 930f, 860f, 1340f), p)
        c.drawCircle(600f, 1140f, 120f, p)
        // feet
        c.drawOval(RectF(320f, 1280f, 520f, 1410f), p)
        c.drawOval(RectF(680f, 1280f, 880f, 1410f), p)
    }

    private fun dinosaur(): Bitmap = page { c, p ->
        // body
        val body = Path().apply {
            moveTo(320f, 980f)
            quadTo(260f, 760f, 420f, 620f)
            quadTo(520f, 520f, 700f, 560f)
            quadTo(860f, 620f, 900f, 780f)
            quadTo(940f, 900f, 860f, 980f)
            lineTo(760f, 980f)
            lineTo(760f, 1180f)
            lineTo(660f, 1180f)
            lineTo(660f, 1020f)
            lineTo(520f, 1020f)
            lineTo(520f, 1180f)
            lineTo(420f, 1180f)
            lineTo(420f, 980f)
            close()
        }
        c.drawPath(body, p)
        // tail
        val tail = Path().apply {
            moveTo(320f, 900f)
            quadTo(160f, 860f, 140f, 700f)
            quadTo(220f, 760f, 320f, 800f)
        }
        c.drawPath(tail, p)
        // head bump
        val head = Path().apply {
            moveTo(700f, 560f)
            quadTo(760f, 420f, 900f, 430f)
            quadTo(1000f, 450f, 980f, 560f)
            quadTo(960f, 640f, 860f, 640f)
        }
        c.drawPath(head, p)
        // spikes
        val spikes = Path().apply {
            moveTo(430f, 620f); lineTo(470f, 520f); lineTo(520f, 600f)
            lineTo(570f, 500f); lineTo(630f, 570f)
            lineTo(700f, 490f); lineTo(740f, 560f)
        }
        c.drawPath(spikes, p)
        // eye/smile
        c.drawCircle(900f, 520f, 26f, p)
        c.drawCircle(908f, 526f, 10f, p)
        val smile = Path().apply { moveTo(900f, 590f); quadTo(940f, 620f, 970f, 590f) }
        c.drawPath(smile, p)
        // arm
        val arm = Path().apply { moveTo(700f, 800f); quadTo(780f, 860f, 740f, 920f) }
        c.drawPath(arm, p)
        // spots
        c.drawCircle(500f, 760f, 45f, p)
        c.drawCircle(620f, 700f, 35f, p)
        c.drawCircle(560f, 860f, 30f, p)
        // feet
        c.drawLine(420f, 1180f, 380f, 1230f, p)
        c.drawLine(520f, 1180f, 560f, 1230f, p)
        c.drawLine(660f, 1180f, 620f, 1230f, p)
        c.drawLine(760f, 1180f, 800f, 1230f, p)
        c.drawLine(350f, 1230f, 580f, 1230f, p)
        c.drawLine(600f, 1230f, 830f, 1230f, p)
        // ground
        c.drawLine(180f, 1300f, 1020f, 1300f, p)
    }

    private fun elephant(): Bitmap = page { c, p ->
        // ears
        c.drawOval(RectF(160f, 430f, 460f, 860f), p)
        c.drawOval(RectF(740f, 430f, 1040f, 860f), p)
        c.drawOval(RectF(210f, 490f, 420f, 800f), p)
        c.drawOval(RectF(780f, 490f, 990f, 800f), p)
        // head
        c.drawCircle(600f, 660f, 260f, p)
        // trunk
        val trunk = Path().apply {
            moveTo(540f, 760f)
            quadTo(520f, 940f, 560f, 1040f)
            quadTo(590f, 1100f, 660f, 1080f)
            quadTo(700f, 1060f, 680f, 1010f)
            quadTo(640f, 1040f, 620f, 1010f)
            quadTo(600f, 940f, 660f, 760f)
        }
        c.drawPath(trunk, p)
        // eyes
        c.drawCircle(500f, 600f, 34f, p)
        c.drawCircle(510f, 608f, 12f, p)
        c.drawCircle(700f, 600f, 34f, p)
        c.drawCircle(710f, 608f, 12f, p)
        // eyebrows
        c.drawArc(RectF(450f, 540f, 550f, 590f), 200f, 140f, false, p)
        c.drawArc(RectF(650f, 540f, 750f, 590f), 200f, 140f, false, p)
        // tusks
        val tuskL = Path().apply { moveTo(500f, 860f); quadTo(470f, 940f, 500f, 980f) }
        val tuskR = Path().apply { moveTo(700f, 860f); quadTo(730f, 940f, 700f, 980f) }
        c.drawPath(tuskL, p); c.drawPath(tuskR, p)
        // body/legs
        c.drawRoundRect(RectF(340f, 860f, 860f, 1260f), 80f, 80f, p)
        c.drawLine(470f, 1260f, 470f, 1400f, p)
        c.drawLine(580f, 1260f, 580f, 1400f, p)
        c.drawLine(620f, 1260f, 620f, 1400f, p)
        c.drawLine(730f, 1260f, 730f, 1400f, p)
        c.drawLine(430f, 1400f, 610f, 1400f, p)
        c.drawLine(590f, 1400f, 770f, 1400f, p)
        // toenails
        for (x in listOf(485f, 535f, 585f, 645f, 695f, 745f)) {
            c.drawArc(RectF(x - 18f, 1375f, x + 18f, 1410f), 180f, 180f, false, p)
        }
    }

    private fun butterfly(): Bitmap = page { c, p ->
        // body
        c.drawOval(RectF(555f, 520f, 645f, 1120f), p)
        c.drawCircle(600f, 470f, 70f, p)
        // antennae
        val a1 = Path().apply { moveTo(575f, 420f); quadTo(520f, 320f, 470f, 300f) }
        val a2 = Path().apply { moveTo(625f, 420f); quadTo(680f, 320f, 730f, 300f) }
        c.drawPath(a1, p); c.drawPath(a2, p)
        c.drawCircle(470f, 300f, 18f, p)
        c.drawCircle(730f, 300f, 18f, p)
        // eyes/smile
        c.drawCircle(575f, 455f, 10f, p)
        c.drawCircle(625f, 455f, 10f, p)
        val smile = Path().apply { moveTo(580f, 495f); quadTo(600f, 515f, 620f, 495f) }
        c.drawPath(smile, p)
        // upper wings
        c.drawOval(RectF(160f, 450f, 560f, 780f), p)
        c.drawOval(RectF(640f, 450f, 1040f, 780f), p)
        // lower wings
        c.drawOval(RectF(220f, 760f, 560f, 1080f), p)
        c.drawOval(RectF(640f, 760f, 980f, 1080f), p)
        // wing patterns
        c.drawCircle(360f, 610f, 90f, p)
        c.drawCircle(840f, 610f, 90f, p)
        c.drawCircle(360f, 610f, 40f, p)
        c.drawCircle(840f, 610f, 40f, p)
        c.drawCircle(390f, 920f, 70f, p)
        c.drawCircle(810f, 920f, 70f, p)
        c.drawCircle(390f, 920f, 28f, p)
        c.drawCircle(810f, 920f, 28f, p)
        // wing dots
        for (pt in listOf(280f to 520f, 440f to 520f, 760f to 520f, 920f to 520f, 300f to 1020f, 500f to 1020f, 700f to 1020f, 900f to 1020f)) {
            c.drawCircle(pt.first, pt.second, 18f, p)
        }
    }

    private fun lionCub(): Bitmap = page { c, p ->
        // mane
        val mane = Path()
        val cx = 600f; val cy = 620f
        for (i in 0 until 16) {
            val a1 = Math.toRadians((i * 22.5 - 90).toDouble())
            val aMid = Math.toRadians((i * 22.5 + 11.25 - 90).toDouble())
            val a2 = Math.toRadians(((i + 1) * 22.5 - 90).toDouble())
            val rIn = 260f; val rOut = 360f
            val x1 = cx + (Math.cos(a1) * rIn).toFloat()
            val y1 = cy + (Math.sin(a1) * rIn).toFloat()
            val xm = cx + (Math.cos(aMid) * rOut).toFloat()
            val ym = cy + (Math.sin(aMid) * rOut).toFloat()
            val x2 = cx + (Math.cos(a2) * rIn).toFloat()
            val y2 = cy + (Math.sin(a2) * rIn).toFloat()
            if (i == 0) mane.moveTo(x1, y1)
            mane.quadTo(xm, ym, x2, y2)
        }
        mane.close()
        c.drawPath(mane, p)
        // face
        c.drawCircle(cx, cy, 250f, p)
        // ears
        c.drawCircle(390f, 390f, 70f, p); c.drawCircle(390f, 390f, 35f, p)
        c.drawCircle(810f, 390f, 70f, p); c.drawCircle(810f, 390f, 35f, p)
        // eyes
        c.drawCircle(510f, 580f, 34f, p); c.drawCircle(520f, 588f, 12f, p)
        c.drawCircle(690f, 580f, 34f, p); c.drawCircle(700f, 588f, 12f, p)
        // muzzle
        c.drawOval(RectF(500f, 640f, 700f, 790f), p)
        val nose = Path().apply { moveTo(600f, 660f); lineTo(565f, 705f); lineTo(635f, 705f); close() }
        c.drawPath(nose, p)
        c.drawLine(600f, 705f, 600f, 745f, p)
        val m1 = Path().apply { moveTo(600f, 745f); quadTo(565f, 775f, 540f, 750f) }
        val m2 = Path().apply { moveTo(600f, 745f); quadTo(635f, 775f, 660f, 750f) }
        c.drawPath(m1, p); c.drawPath(m2, p)
        // whisker dots
        for (x in listOf(540f, 570f, 630f, 660f)) { c.drawCircle(x, 735f, 5f, p) }
        // body
        c.drawRoundRect(RectF(390f, 840f, 810f, 1280f), 90f, 90f, p)
        c.drawOval(RectF(500f, 980f, 700f, 1220f), p)
        // legs
        c.drawRoundRect(RectF(400f, 1220f, 520f, 1410f), 35f, 35f, p)
        c.drawRoundRect(RectF(680f, 1220f, 800f, 1410f), 35f, 35f, p)
        c.drawLine(430f, 1360f, 490f, 1360f, p)
        c.drawLine(710f, 1360f, 770f, 1360f, p)
        // tail
        val tail = Path().apply { moveTo(810f, 1120f); quadTo(960f, 1080f, 950f, 1240f) }
        c.drawPath(tail, p)
        c.drawOval(RectF(920f, 1230f, 990f, 1300f), p)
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
