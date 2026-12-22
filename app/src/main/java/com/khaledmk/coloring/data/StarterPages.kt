package com.khaledmk.coloring.data

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF

enum class PageCategory(val titleAr: String) {
    ANIMALS("حيوانات"),
    DINOSAURS("ديناصورات"),
    SHAPES("أشكال وأشياء")
}

data class ColoringPage(
    val id: String,
    val titleAr: String,
    val category: PageCategory,
    val draw: () -> Bitmap
)

object StarterPages {
    private const val W = 720
    private const val H = 960
    private const val SRC_W = 1200f
    private const val SRC_H = 1600f

    fun all(): List<ColoringPage> = listOf(
        ColoringPage("cat", "قطة", PageCategory.ANIMALS) { cat() },
        ColoringPage("dog", "كلب", PageCategory.ANIMALS) { dog() },
        ColoringPage("bunny", "أرنب", PageCategory.ANIMALS) { bunny() },
        ColoringPage("elephant", "فيل", PageCategory.ANIMALS) { elephant() },
        ColoringPage("lion", "أسد", PageCategory.ANIMALS) { lionCub() },
        ColoringPage("fish", "سمكة", PageCategory.ANIMALS) { fish() },
        ColoringPage("butterfly", "فراشة", PageCategory.ANIMALS) { butterfly() },
        ColoringPage("turtle", "سلحفاة", PageCategory.ANIMALS) { turtle() },
        ColoringPage("giraffe", "زرافة", PageCategory.ANIMALS) { giraffe() },
        ColoringPage("bird", "طائر", PageCategory.ANIMALS) { bird() },
        ColoringPage("trex", "ديناصور T-Rex", PageCategory.DINOSAURS) { trex() },
        ColoringPage("triceratops", "ترايسيراتوبس", PageCategory.DINOSAURS) { triceratops() },
        ColoringPage("longneck", "ديناصور طويل الرقبة", PageCategory.DINOSAURS) { longNeck() },
        ColoringPage("stegosaurus", "ستيغوصور", PageCategory.DINOSAURS) { stegosaurus() },
        ColoringPage("pteranodon", "بتيرانودون", PageCategory.DINOSAURS) { pteranodon() },
        ColoringPage("baby_dino", "ديناصور صغير", PageCategory.DINOSAURS) { babyDino() },
        ColoringPage("star", "نجمة", PageCategory.SHAPES) { star() },
        ColoringPage("heart", "قلب", PageCategory.SHAPES) { heart() },
        ColoringPage("flower", "زهرة", PageCategory.SHAPES) { flower() },
        ColoringPage("house", "منزل", PageCategory.SHAPES) { house() },
        ColoringPage("car", "سيارة", PageCategory.SHAPES) { car() },
        ColoringPage("balloon", "بالون", PageCategory.SHAPES) { balloon() },
        ColoringPage("rainbow", "قوس قزح", PageCategory.SHAPES) { rainbow() },
        ColoringPage("sun", "شمس", PageCategory.SHAPES) { sun() }
    )

    fun byCategory(category: PageCategory): List<ColoringPage> = all().filter { it.category == category }

    /**
     * Code-drawn pages plus the CC0 library in `assets/pages` (see art/pages/manifest.csv).
     * The code pages stay first and remain the fallback if the asset index cannot be read.
     */
    fun byCategory(category: PageCategory, assets: AssetManager?): List<ColoringPage> {
        val code = byCategory(category)
        if (assets == null) return code
        return code + libraryPages(assets).filter { it.category == category }
    }

    private fun libraryPages(assets: AssetManager): List<ColoringPage> {
        val out = mutableListOf<ColoringPage>()
        try {
            assets.open("pages/index.csv").bufferedReader().useLines { lines ->
                lines.drop(1).forEach { line ->
                    if (line.isBlank()) return@forEach
                    val parts = line.split(',', limit = 3)
                    if (parts.size < 3) return@forEach
                    val folder = parts[0].trim()
                    val id = parts[1].trim()
                    val title = parts[2].trim()
                    val category = when (folder) {
                        "animals" -> PageCategory.ANIMALS
                        "dinosaurs" -> PageCategory.DINOSAURS
                        else -> PageCategory.SHAPES
                    }
                    out.add(
                        ColoringPage("lib_${folder}_$id", title, category) {
                            assets.open("pages/$folder/$id.png").use { stream ->
                                BitmapFactory.decodeStream(stream)
                                    ?: throw IllegalStateException("page $folder/$id missing")
                            }
                        }
                    )
                }
            }
        } catch (_: Exception) {
            // Asset library unavailable: keep the 24 code-drawn pages.
        }
        return out
    }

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
        canvas.save()
        canvas.scale(W / SRC_W, H / SRC_H)
        block(canvas, paint)
        canvas.restore()
        return bitmap
    }

    private fun cat(): Bitmap = page { c, p ->
        val leftEar = Path().apply { moveTo(360f, 520f); lineTo(290f, 280f); lineTo(520f, 420f); close() }
        val rightEar = Path().apply { moveTo(840f, 520f); lineTo(910f, 280f); lineTo(680f, 420f); close() }
        c.drawPath(leftEar, p); c.drawPath(rightEar, p)
        val leftInner = Path().apply { moveTo(380f, 500f); lineTo(340f, 340f); lineTo(500f, 440f); close() }
        val rightInner = Path().apply { moveTo(820f, 500f); lineTo(860f, 340f); lineTo(700f, 440f); close() }
        c.drawPath(leftInner, p); c.drawPath(rightInner, p)
        c.drawOval(RectF(260f, 390f, 940f, 980f), p)
        c.drawCircle(470f, 620f, 42f, p); c.drawCircle(470f, 630f, 16f, p)
        c.drawCircle(730f, 620f, 42f, p); c.drawCircle(730f, 630f, 16f, p)
        val nose = Path().apply { moveTo(600f, 700f); lineTo(560f, 760f); lineTo(640f, 760f); close() }
        c.drawPath(nose, p); c.drawLine(600f, 760f, 600f, 820f, p)
        val mouthL = Path().apply { moveTo(600f, 820f); quadTo(560f, 860f, 520f, 830f) }
        val mouthR = Path().apply { moveTo(600f, 820f); quadTo(640f, 860f, 680f, 830f) }
        c.drawPath(mouthL, p); c.drawPath(mouthR, p)
        c.drawLine(420f, 760f, 220f, 720f, p); c.drawLine(420f, 800f, 220f, 810f, p); c.drawLine(420f, 840f, 220f, 900f, p)
        c.drawLine(780f, 760f, 980f, 720f, p); c.drawLine(780f, 800f, 980f, 810f, p); c.drawLine(780f, 840f, 980f, 900f, p)
        c.drawOval(RectF(360f, 930f, 840f, 1360f), p)
        c.drawOval(RectF(390f, 1280f, 540f, 1400f), p); c.drawOval(RectF(660f, 1280f, 810f, 1400f), p)
        c.drawLine(465f, 1340f, 465f, 1400f, p); c.drawLine(735f, 1340f, 735f, 1400f, p)
        val tail = Path().apply { moveTo(820f, 1180f); quadTo(1020f, 1100f, 980f, 1320f) }
        c.drawPath(tail, p)
    }

    private fun dog(): Bitmap = page { c, p ->
        c.drawOval(RectF(300f, 420f, 900f, 980f), p)
        c.drawOval(RectF(220f, 520f, 360f, 860f), p); c.drawOval(RectF(840f, 520f, 980f, 860f), p)
        c.drawOval(RectF(250f, 560f, 340f, 820f), p); c.drawOval(RectF(860f, 560f, 950f, 820f), p)
        c.drawCircle(470f, 650f, 45f, p); c.drawCircle(482f, 662f, 16f, p)
        c.drawCircle(730f, 650f, 45f, p); c.drawCircle(742f, 662f, 16f, p)
        c.drawOval(RectF(500f, 720f, 700f, 880f), p)
        c.drawOval(RectF(560f, 730f, 640f, 790f), p)
        c.drawLine(600f, 790f, 600f, 840f, p)
        val m = Path().apply { moveTo(560f, 850f); quadTo(600f, 890f, 640f, 850f) }
        c.drawPath(m, p)
        c.drawCircle(430f, 790f, 18f, p); c.drawCircle(480f, 830f, 18f, p); c.drawCircle(530f, 800f, 18f, p)
        c.drawCircle(770f, 790f, 18f, p); c.drawCircle(720f, 830f, 18f, p); c.drawCircle(670f, 800f, 18f, p)
        c.drawOval(RectF(360f, 940f, 840f, 1340f), p)
        c.drawCircle(600f, 1120f, 110f, p)
        c.drawRoundRect(RectF(390f, 1280f, 520f, 1420f), 40f, 40f, p)
        c.drawRoundRect(RectF(680f, 1280f, 810f, 1420f), 40f, 40f, p)
        val tail = Path().apply { moveTo(820f, 1050f); quadTo(980f, 960f, 960f, 1120f); quadTo(950f, 1200f, 840f, 1180f) }
        c.drawPath(tail, p)
    }

    private fun bunny(): Bitmap = page { c, p ->
        c.drawRoundRect(RectF(390f, 180f, 530f, 560f), 80f, 80f, p)
        c.drawRoundRect(RectF(670f, 180f, 810f, 560f), 80f, 80f, p)
        c.drawRoundRect(RectF(420f, 240f, 500f, 520f), 50f, 50f, p)
        c.drawRoundRect(RectF(700f, 240f, 780f, 520f), 50f, 50f, p)
        c.drawOval(RectF(300f, 470f, 900f, 980f), p)
        c.drawCircle(420f, 760f, 55f, p); c.drawCircle(780f, 760f, 55f, p)
        c.drawCircle(480f, 660f, 38f, p); c.drawCircle(492f, 670f, 14f, p)
        c.drawCircle(720f, 660f, 38f, p); c.drawCircle(732f, 670f, 14f, p)
        c.drawCircle(600f, 760f, 28f, p)
        val m1 = Path().apply { moveTo(600f, 788f); quadTo(560f, 840f, 530f, 810f) }
        val m2 = Path().apply { moveTo(600f, 788f); quadTo(640f, 840f, 670f, 810f) }
        c.drawPath(m1, p); c.drawPath(m2, p); c.drawLine(600f, 788f, 600f, 830f, p)
        c.drawRoundRect(RectF(575f, 830f, 600f, 880f), 8f, 8f, p); c.drawRoundRect(RectF(600f, 830f, 625f, 880f), 8f, 8f, p)
        c.drawOval(RectF(340f, 930f, 860f, 1340f), p); c.drawCircle(600f, 1140f, 120f, p)
        c.drawOval(RectF(320f, 1280f, 520f, 1410f), p); c.drawOval(RectF(680f, 1280f, 880f, 1410f), p)
    }

    private fun elephant(): Bitmap = page { c, p ->
        c.drawOval(RectF(160f, 430f, 460f, 860f), p); c.drawOval(RectF(740f, 430f, 1040f, 860f), p)
        c.drawOval(RectF(210f, 490f, 420f, 800f), p); c.drawOval(RectF(780f, 490f, 990f, 800f), p)
        c.drawCircle(600f, 660f, 260f, p)
        val trunk = Path().apply { moveTo(540f, 760f); quadTo(520f, 940f, 560f, 1040f); quadTo(590f, 1100f, 660f, 1080f); quadTo(700f, 1060f, 680f, 1010f); quadTo(640f, 1040f, 620f, 1010f); quadTo(600f, 940f, 660f, 760f) }
        c.drawPath(trunk, p)
        c.drawCircle(500f, 600f, 34f, p); c.drawCircle(510f, 608f, 12f, p)
        c.drawCircle(700f, 600f, 34f, p); c.drawCircle(710f, 608f, 12f, p)
        c.drawArc(RectF(450f, 540f, 550f, 590f), 200f, 140f, false, p); c.drawArc(RectF(650f, 540f, 750f, 590f), 200f, 140f, false, p)
        val tuskL = Path().apply { moveTo(500f, 860f); quadTo(470f, 940f, 500f, 980f) }
        val tuskR = Path().apply { moveTo(700f, 860f); quadTo(730f, 940f, 700f, 980f) }
        c.drawPath(tuskL, p); c.drawPath(tuskR, p)
        c.drawRoundRect(RectF(340f, 860f, 860f, 1260f), 80f, 80f, p)
        c.drawLine(470f, 1260f, 470f, 1400f, p); c.drawLine(580f, 1260f, 580f, 1400f, p)
        c.drawLine(620f, 1260f, 620f, 1400f, p); c.drawLine(730f, 1260f, 730f, 1400f, p)
        c.drawLine(430f, 1400f, 610f, 1400f, p); c.drawLine(590f, 1400f, 770f, 1400f, p)
        for (x in listOf(485f, 535f, 585f, 645f, 695f, 745f)) { c.drawArc(RectF(x - 18f, 1375f, x + 18f, 1410f), 180f, 180f, false, p) }
    }

    private fun lionCub(): Bitmap = page { c, p ->
        val mane = Path(); val cx = 600f; val cy = 620f
        for (i in 0 until 16) {
            val a1 = Math.toRadians((i * 22.5 - 90).toDouble()); val aMid = Math.toRadians((i * 22.5 + 11.25 - 90).toDouble()); val a2 = Math.toRadians(((i + 1) * 22.5 - 90).toDouble())
            val rIn = 260f; val rOut = 360f
            val x1 = cx + (Math.cos(a1) * rIn).toFloat(); val y1 = cy + (Math.sin(a1) * rIn).toFloat()
            val xm = cx + (Math.cos(aMid) * rOut).toFloat(); val ym = cy + (Math.sin(aMid) * rOut).toFloat()
            val x2 = cx + (Math.cos(a2) * rIn).toFloat(); val y2 = cy + (Math.sin(a2) * rIn).toFloat()
            if (i == 0) mane.moveTo(x1, y1); mane.quadTo(xm, ym, x2, y2)
        }
        mane.close(); c.drawPath(mane, p)
        c.drawCircle(cx, cy, 250f, p)
        c.drawCircle(390f, 390f, 70f, p); c.drawCircle(390f, 390f, 35f, p)
        c.drawCircle(810f, 390f, 70f, p); c.drawCircle(810f, 390f, 35f, p)
        c.drawCircle(510f, 580f, 34f, p); c.drawCircle(520f, 588f, 12f, p)
        c.drawCircle(690f, 580f, 34f, p); c.drawCircle(700f, 588f, 12f, p)
        c.drawOval(RectF(500f, 640f, 700f, 790f), p)
        val nose = Path().apply { moveTo(600f, 660f); lineTo(565f, 705f); lineTo(635f, 705f); close() }
        c.drawPath(nose, p); c.drawLine(600f, 705f, 600f, 745f, p)
        val m1 = Path().apply { moveTo(600f, 745f); quadTo(565f, 775f, 540f, 750f) }
        val m2 = Path().apply { moveTo(600f, 745f); quadTo(635f, 775f, 660f, 750f) }
        c.drawPath(m1, p); c.drawPath(m2, p)
        for (x in listOf(540f, 570f, 630f, 660f)) { c.drawCircle(x, 735f, 5f, p) }
        c.drawRoundRect(RectF(390f, 840f, 810f, 1280f), 90f, 90f, p)
        c.drawOval(RectF(500f, 980f, 700f, 1220f), p)
        c.drawRoundRect(RectF(400f, 1220f, 520f, 1410f), 35f, 35f, p)
        c.drawRoundRect(RectF(680f, 1220f, 800f, 1410f), 35f, 35f, p)
        c.drawLine(430f, 1360f, 490f, 1360f, p); c.drawLine(710f, 1360f, 770f, 1360f, p)
        val tail = Path().apply { moveTo(810f, 1120f); quadTo(960f, 1080f, 950f, 1240f) }
        c.drawPath(tail, p); c.drawOval(RectF(920f, 1230f, 990f, 1300f), p)
    }

    private fun fish(): Bitmap = page { c, p ->
        c.drawOval(RectF(220f, 560f, 860f, 1040f), p)
        val tail = Path().apply { moveTo(840f, 800f); lineTo(1080f, 600f); lineTo(1080f, 1000f); close() }
        c.drawPath(tail, p)
        c.drawCircle(420f, 760f, 55f, p); c.drawCircle(420f, 760f, 18f, p)
        val gill = Path().apply { moveTo(560f, 640f); quadTo(640f, 800f, 560f, 960f) }
        c.drawPath(gill, p)
        val fin = Path().apply { moveTo(520f, 590f); quadTo(660f, 420f, 780f, 600f) }
        c.drawPath(fin, p)
        c.drawCircle(280f, 1100f, 40f, p); c.drawCircle(420f, 1220f, 28f, p); c.drawCircle(900f, 1180f, 36f, p)
    }

    private fun butterfly(): Bitmap = page { c, p ->
        c.drawOval(RectF(555f, 520f, 645f, 1120f), p); c.drawCircle(600f, 470f, 70f, p)
        val a1 = Path().apply { moveTo(575f, 420f); quadTo(520f, 320f, 470f, 300f) }
        val a2 = Path().apply { moveTo(625f, 420f); quadTo(680f, 320f, 730f, 300f) }
        c.drawPath(a1, p); c.drawPath(a2, p); c.drawCircle(470f, 300f, 18f, p); c.drawCircle(730f, 300f, 18f, p)
        c.drawCircle(575f, 455f, 10f, p); c.drawCircle(625f, 455f, 10f, p)
        val smile = Path().apply { moveTo(580f, 495f); quadTo(600f, 515f, 620f, 495f) }; c.drawPath(smile, p)
        c.drawOval(RectF(160f, 450f, 560f, 780f), p); c.drawOval(RectF(640f, 450f, 1040f, 780f), p)
        c.drawOval(RectF(220f, 760f, 560f, 1080f), p); c.drawOval(RectF(640f, 760f, 980f, 1080f), p)
        c.drawCircle(360f, 610f, 90f, p); c.drawCircle(840f, 610f, 90f, p)
        c.drawCircle(360f, 610f, 40f, p); c.drawCircle(840f, 610f, 40f, p)
        c.drawCircle(390f, 920f, 70f, p); c.drawCircle(810f, 920f, 70f, p)
        c.drawCircle(390f, 920f, 28f, p); c.drawCircle(810f, 920f, 28f, p)
        for (pt in listOf(280f to 520f, 440f to 520f, 760f to 520f, 920f to 520f, 300f to 1020f, 500f to 1020f, 700f to 1020f, 900f to 1020f)) { c.drawCircle(pt.first, pt.second, 18f, p) }
    }

    private fun turtle(): Bitmap = page { c, p ->
        c.drawOval(RectF(300f, 520f, 900f, 980f), p)
        val shell = Path().apply { moveTo(350f, 700f); quadTo(600f, 420f, 850f, 700f) }; c.drawPath(shell, p)
        c.drawLine(600f, 500f, 600f, 900f, p)
        c.drawLine(450f, 560f, 450f, 860f, p); c.drawLine(750f, 560f, 750f, 860f, p)
        c.drawLine(380f, 700f, 820f, 700f, p)
        c.drawCircle(860f, 820f, 90f, p)
        c.drawCircle(900f, 800f, 10f, p); c.drawCircle(930f, 830f, 6f, p)
        val smile = Path().apply { moveTo(880f, 860f); quadTo(900f, 880f, 930f, 860f) }; c.drawPath(smile, p)
        c.drawOval(RectF(320f, 920f, 430f, 1060f), p); c.drawOval(RectF(770f, 920f, 880f, 1060f), p)
        c.drawOval(RectF(420f, 960f, 530f, 1080f), p); c.drawOval(RectF(670f, 960f, 780f, 1080f), p)
        val tail = Path().apply { moveTo(320f, 780f); lineTo(220f, 820f); lineTo(320f, 860f) }; c.drawPath(tail, p)
    }

    private fun giraffe(): Bitmap = page { c, p ->
        c.drawRoundRect(RectF(520f, 260f, 680f, 760f), 60f, 60f, p)
        c.drawOval(RectF(430f, 160f, 770f, 420f), p)
        c.drawLine(540f, 180f, 520f, 90f, p); c.drawLine(660f, 180f, 680f, 90f, p)
        c.drawCircle(515f, 80f, 22f, p); c.drawCircle(685f, 80f, 22f, p)
        c.drawCircle(530f, 280f, 28f, p); c.drawCircle(540f, 288f, 10f, p)
        c.drawCircle(670f, 280f, 28f, p); c.drawCircle(680f, 288f, 10f, p)
        c.drawOval(RectF(540f, 320f, 660f, 390f), p)
        c.drawLine(600f, 350f, 600f, 375f, p)
        val smile = Path().apply { moveTo(575f, 380f); quadTo(600f, 400f, 625f, 380f) }; c.drawPath(smile, p)
        c.drawOval(RectF(420f, 720f, 820f, 1120f), p)
        for (pt in listOf(520f to 820f, 660f to 860f, 560f to 960f, 700f to 1000f, 520f to 1040f)) { c.drawOval(RectF(pt.first-45f, pt.second-35f, pt.first+45f, pt.second+35f), p) }
        c.drawLine(470f, 1100f, 450f, 1400f, p); c.drawLine(560f, 1120f, 560f, 1400f, p)
        c.drawLine(640f, 1120f, 640f, 1400f, p); c.drawLine(750f, 1100f, 770f, 1400f, p)
        c.drawLine(420f, 1400f, 590f, 1400f, p); c.drawLine(610f, 1400f, 800f, 1400f, p)
        val tail = Path().apply { moveTo(800f, 900f); quadTo(920f, 960f, 900f, 1080f) }; c.drawPath(tail, p)
        c.drawLine(885f, 1060f, 920f, 1120f, p); c.drawLine(900f, 1060f, 900f, 1130f, p); c.drawLine(915f, 1060f, 880f, 1120f, p)
    }

    private fun bird(): Bitmap = page { c, p ->
        c.drawCircle(520f, 560f, 180f, p)
        c.drawOval(RectF(420f, 640f, 860f, 980f), p)
        c.drawCircle(470f, 520f, 28f, p); c.drawCircle(478f, 526f, 10f, p)
        val beak = Path().apply { moveTo(620f, 540f); lineTo(760f, 580f); lineTo(620f, 620f); close() }; c.drawPath(beak, p)
        c.drawLine(620f, 580f, 740f, 580f, p)
        val wing = Path().apply { moveTo(560f, 760f); quadTo(700f, 700f, 820f, 820f); quadTo(700f, 900f, 560f, 860f); close() }; c.drawPath(wing, p)
        c.drawLine(620f, 780f, 760f, 820f, p); c.drawLine(620f, 820f, 740f, 850f, p)
        val tail = Path().apply { moveTo(420f, 860f); lineTo(260f, 920f); lineTo(340f, 980f); lineTo(240f, 1040f); lineTo(440f, 960f) }; c.drawPath(tail, p)
        c.drawLine(560f, 960f, 520f, 1180f, p); c.drawLine(660f, 960f, 700f, 1180f, p)
        c.drawLine(460f, 1180f, 580f, 1180f, p); c.drawLine(640f, 1180f, 760f, 1180f, p)
        for (i in 0..2) { c.drawLine(470f + i*40f, 1180f, 450f + i*40f, 1220f, p); c.drawLine(650f + i*40f, 1180f, 630f + i*40f, 1220f, p) }
        val tuft = Path().apply { moveTo(480f, 400f); lineTo(500f, 320f); lineTo(540f, 390f) }; c.drawPath(tuft, p)
        c.drawArc(RectF(180f, 260f, 340f, 420f), 20f, 220f, false, p)
    }

    private fun trex(): Bitmap = page { c, p ->
        val body = Path().apply { moveTo(320f, 980f); quadTo(260f, 760f, 420f, 620f); quadTo(520f, 520f, 700f, 560f); quadTo(860f, 620f, 900f, 780f); quadTo(940f, 900f, 860f, 980f); lineTo(760f, 980f); lineTo(760f, 1180f); lineTo(660f, 1180f); lineTo(660f, 1020f); lineTo(520f, 1020f); lineTo(520f, 1180f); lineTo(420f, 1180f); lineTo(420f, 980f); close() }
        c.drawPath(body, p)
        val tail = Path().apply { moveTo(320f, 900f); quadTo(160f, 860f, 140f, 700f); quadTo(220f, 760f, 320f, 800f) }; c.drawPath(tail, p)
        val head = Path().apply { moveTo(700f, 560f); quadTo(760f, 420f, 900f, 430f); quadTo(1000f, 450f, 980f, 560f); quadTo(960f, 640f, 860f, 640f) }; c.drawPath(head, p)
        val spikes = Path().apply { moveTo(430f, 620f); lineTo(470f, 520f); lineTo(520f, 600f); lineTo(570f, 500f); lineTo(630f, 570f); lineTo(700f, 490f); lineTo(740f, 560f) }; c.drawPath(spikes, p)
        c.drawCircle(900f, 520f, 26f, p); c.drawCircle(908f, 526f, 10f, p)
        val smile = Path().apply { moveTo(900f, 590f); quadTo(940f, 620f, 970f, 590f) }; c.drawPath(smile, p)
        val arm = Path().apply { moveTo(700f, 800f); quadTo(780f, 860f, 740f, 920f) }; c.drawPath(arm, p)
        c.drawCircle(500f, 760f, 45f, p); c.drawCircle(620f, 700f, 35f, p); c.drawCircle(560f, 860f, 30f, p)
        c.drawLine(420f, 1180f, 380f, 1230f, p); c.drawLine(520f, 1180f, 560f, 1230f, p); c.drawLine(660f, 1180f, 620f, 1230f, p); c.drawLine(760f, 1180f, 800f, 1230f, p)
        c.drawLine(350f, 1230f, 580f, 1230f, p); c.drawLine(600f, 1230f, 830f, 1230f, p); c.drawLine(180f, 1300f, 1020f, 1300f, p)
    }

    private fun triceratops(): Bitmap = page { c, p ->
        val body = Path().apply { moveTo(300f, 980f); quadTo(260f, 800f, 380f, 700f); quadTo(480f, 640f, 650f, 660f); quadTo(780f, 680f, 860f, 800f); quadTo(920f, 920f, 840f, 1000f); lineTo(740f, 1000f); lineTo(740f, 1200f); lineTo(640f, 1200f); lineTo(640f, 1040f); lineTo(520f, 1040f); lineTo(520f, 1200f); lineTo(420f, 1200f); lineTo(420f, 1000f); close() }
        c.drawPath(body, p)
        val frill = Path().apply { moveTo(700f, 660f); quadTo(820f, 520f, 980f, 560f); quadTo(1040f, 660f, 960f, 760f); quadTo(900f, 820f, 820f, 780f) }; c.drawPath(frill, p)
        val head = Path().apply { moveTo(380f, 700f); quadTo(320f, 640f, 260f, 700f); quadTo(220f, 760f, 280f, 840f); quadTo(340f, 900f, 420f, 860f) }; c.drawPath(head, p)
        c.drawPath(head, p)
        c.drawLine(320f, 700f, 320f, 560f, p); c.drawLine(380f, 760f, 400f, 600f, p); c.drawLine(440f, 800f, 460f, 640f, p)
        c.drawCircle(340f, 760f, 22f, p); c.drawCircle(346f, 766f, 8f, p)
        val beak = Path().apply { moveTo(260f, 780f); lineTo(200f, 800f); lineTo(280f, 830f) }; c.drawPath(beak, p)
        c.drawLine(420f, 1200f, 390f, 1260f, p); c.drawLine(520f, 1200f, 540f, 1260f, p)
        c.drawLine(640f, 1200f, 620f, 1260f, p); c.drawLine(740f, 1200f, 760f, 1260f, p)
        c.drawLine(360f, 1260f, 560f, 1260f, p); c.drawLine(600f, 1260f, 790f, 1260f, p)
        val tail = Path().apply { moveTo(860f, 900f); quadTo(1000f, 920f, 1040f, 1000f) }; c.drawPath(tail, p)
    }

    private fun longNeck(): Bitmap = page { c, p ->
        val neck = Path().apply { moveTo(520f, 900f); quadTo(420f, 700f, 460f, 450f); quadTo(480f, 320f, 560f, 300f); quadTo(640f, 320f, 640f, 420f); quadTo(620f, 600f, 700f, 820f); lineTo(760f, 900f) }; c.drawPath(neck, p)
        c.drawOval(RectF(380f, 860f, 860f, 1120f), p)
        c.drawCircle(560f, 360f, 70f, p)
        c.drawCircle(540f, 345f, 10f, p); c.drawCircle(580f, 345f, 10f, p)
        val smile = Path().apply { moveTo(535f, 385f); quadTo(560f, 405f, 585f, 385f) }; c.drawPath(smile, p)
        c.drawLine(470f, 1100f, 450f, 1360f, p); c.drawLine(560f, 1120f, 560f, 1360f, p)
        c.drawLine(660f, 1120f, 660f, 1360f, p); c.drawLine(760f, 1100f, 790f, 1360f, p)
        c.drawLine(420f, 1360f, 590f, 1360f, p); c.drawLine(630f, 1360f, 820f, 1360f, p)
        val tail = Path().apply { moveTo(840f, 960f); quadTo(1000f, 980f, 1060f, 1100f) }; c.drawPath(tail, p)
        c.drawCircle(560f, 960f, 35f, p); c.drawCircle(660f, 1000f, 28f, p)
    }

    private fun stegosaurus(): Bitmap = page { c, p ->
        val body = Path().apply { moveTo(280f, 980f); quadTo(240f, 820f, 360f, 740f); quadTo(520f, 660f, 760f, 700f); quadTo(900f, 760f, 920f, 900f); lineTo(800f, 980f); lineTo(760f, 1200f); lineTo(660f, 1200f); lineTo(660f, 1020f); lineTo(520f, 1020f); lineTo(520f, 1200f); lineTo(420f, 1200f); lineTo(420f, 980f); close() }
        c.drawPath(body, p)
        val plates = listOf(380f to 700f, 470f to 640f, 560f to 610f, 650f to 620f, 740f to 660f)
        for ((x,y) in plates) { val pl = Path().apply { moveTo(x-50f,y+60f); lineTo(x,y-80f); lineTo(x+50f,y+60f); close() }; c.drawPath(pl,p) }
        val head = Path().apply { moveTo(280f, 860f); quadTo(180f, 860f, 160f, 920f); quadTo(180f, 980f, 280f, 980f) }; c.drawPath(head, p)
        c.drawCircle(230f, 900f, 14f, p)
        val tail = Path().apply { moveTo(920f, 860f); quadTo(1040f, 880f, 1080f, 820f); moveTo(920f, 900f); quadTo(1040f, 920f, 1100f, 960f) }; c.drawPath(tail, p)
        c.drawLine(420f,1200f,390f,1260f,p); c.drawLine(520f,1200f,540f,1260f,p); c.drawLine(660f,1200f,640f,1260f,p); c.drawLine(760f,1200f,790f,1260f,p)
        c.drawLine(360f,1260f,560f,1260f,p); c.drawLine(620f,1260f,820f,1260f,p)
    }

    private fun pteranodon(): Bitmap = page { c, p ->
        val body = Path().apply { moveTo(520f, 700f); quadTo(600f, 650f, 700f, 700f); quadTo(740f, 760f, 700f, 860f); quadTo(620f, 920f, 540f, 860f); quadTo(500f, 780f, 520f, 700f) }; c.drawPath(body, p)
        val wingL = Path().apply { moveTo(520f, 740f); quadTo(320f, 620f, 120f, 700f); quadTo(280f, 780f, 520f, 820f) }; c.drawPath(wingL, p)
        val wingR = Path().apply { moveTo(700f, 740f); quadTo(900f, 620f, 1080f, 700f); quadTo(920f, 780f, 700f, 820f) }; c.drawPath(wingR, p)
        val head = Path().apply { moveTo(600f, 660f); quadTo(560f, 560f, 600f, 480f); quadTo(660f, 430f, 720f, 470f); lineTo(660f, 520f); quadTo(700f, 580f, 660f, 660f) }; c.drawPath(head, p)
        val crest = Path().apply { moveTo(620f, 480f); lineTo(560f, 360f); lineTo(680f, 460f) }; c.drawPath(crest, p)
        val beak = Path().apply { moveTo(660f, 500f); lineTo(820f, 520f); lineTo(660f, 560f) }; c.drawPath(beak, p)
        c.drawCircle(640f, 520f, 12f, p)
        c.drawLine(580f, 860f, 560f, 960f, p); c.drawLine(640f, 880f, 640f, 980f, p)
        c.drawLine(540f, 960f, 580f, 960f, p); c.drawLine(620f, 980f, 660f, 980f, p)
    }

    private fun babyDino(): Bitmap = page { c, p ->
        c.drawOval(RectF(420f, 820f, 780f, 1220f), p)
        c.drawOval(RectF(460f, 520f, 740f, 860f), p)
        c.drawCircle(520f, 640f, 30f, p); c.drawCircle(528f, 648f, 10f, p)
        c.drawCircle(680f, 640f, 30f, p); c.drawCircle(688f, 648f, 10f, p)
        c.drawCircle(560f, 730f, 26f, p); c.drawCircle(640f, 730f, 26f, p)
        val smile = Path().apply { moveTo(560f, 780f); quadTo(600f, 820f, 640f, 780f) }; c.drawPath(smile, p)
        val spikes = Path().apply { moveTo(520f, 540f); lineTo(560f, 460f); lineTo(600f, 530f); lineTo(640f, 460f); lineTo(680f, 540f) }; c.drawPath(spikes, p)
        c.drawOval(RectF(500f, 760f, 700f, 900f), p)
        c.drawOval(RectF(470f, 1160f, 580f, 1300f), p); c.drawOval(RectF(620f, 1160f, 730f, 1300f), p)
        val armL = Path().apply { moveTo(460f, 960f); quadTo(380f, 1000f, 400f, 1080f) }; c.drawPath(armL, p)
        val armR = Path().apply { moveTo(740f, 960f); quadTo(820f, 1000f, 800f, 1080f) }; c.drawPath(armR, p)
        val tail = Path().apply { moveTo(760f, 1080f); quadTo(900f, 1100f, 900f, 1220f) }; c.drawPath(tail, p)
        val eggL = Path().apply { moveTo(260f, 1300f); lineTo(300f, 1180f); lineTo(340f, 1240f); lineTo(380f, 1180f); lineTo(420f, 1300f) }; c.drawPath(eggL,p); c.drawArc(RectF(260f, 1180f, 420f, 1420f), 0f, 180f, false, p)
    }

    private fun star(): Bitmap = page { c, p ->
        val path = Path(); val cx = 600f; val cy = 760f; val outer = 420f; val inner = 180f
        for (i in 0 until 10) { val angle = Math.toRadians((-90 + i * 36).toDouble()); val radius = if (i % 2 == 0) outer else inner; val x = cx + (Math.cos(angle) * radius).toFloat(); val y = cy + (Math.sin(angle) * radius).toFloat(); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        path.close(); c.drawPath(path, p)
    }

    private fun heart(): Bitmap = page { c, p ->
        val path = Path(); path.moveTo(600f, 1250f)
        path.cubicTo(200f, 950f, 150f, 600f, 350f, 430f)
        path.cubicTo(470f, 330f, 580f, 380f, 600f, 500f)
        path.cubicTo(620f, 380f, 730f, 330f, 850f, 430f)
        path.cubicTo(1050f, 600f, 1000f, 950f, 600f, 1250f)
        path.close(); c.drawPath(path, p)
    }

    private fun flower(): Bitmap = page { c, p ->
        val cx = 600f; val cy = 560f; val petal = RectF()
        for (i in 0 until 8) { val angle = Math.toRadians((i * 45).toDouble()); val px = cx + (Math.cos(angle) * 210).toFloat(); val py = cy + (Math.sin(angle) * 210).toFloat(); petal.set(px - 130, py - 130, px + 130, py + 130); c.drawOval(petal, p) }
        c.drawCircle(cx, cy, 120f, p); c.drawCircle(cx, cy, 55f, p)
        c.drawLine(cx, cy + 120f, cx, 1380f, p)
        val leaf = Path().apply { moveTo(cx, 1000f); quadTo(cx + 220f, 900f, cx + 260f, 1120f); quadTo(cx + 120f, 1120f, cx, 1000f) }; c.drawPath(leaf, p)
        c.drawLine(cx, 1240f, 420f, 1420f, p); c.drawLine(cx, 1240f, 780f, 1420f, p)
    }

    private fun house(): Bitmap = page { c, p ->
        c.drawRect(300f, 700f, 900f, 1260f, p)
        val roof = Path().apply { moveTo(240f, 700f); lineTo(600f, 360f); lineTo(960f, 700f); close() }; c.drawPath(roof, p)
        c.drawRect(530f, 960f, 700f, 1260f, p); c.drawCircle(665f, 1110f, 14f, p)
        c.drawRect(360f, 800f, 500f, 940f, p); c.drawLine(430f, 800f, 430f, 940f, p); c.drawLine(360f, 870f, 500f, 870f, p)
        c.drawRect(720f, 800f, 860f, 940f, p); c.drawLine(790f, 800f, 790f, 940f, p); c.drawLine(720f, 870f, 860f, 870f, p)
        c.drawCircle(1020f, 330f, 90f, p)
        for (i in 0 until 8) { val a = Math.toRadians((i * 45).toDouble()); c.drawLine(1020f + (Math.cos(a) * 120).toFloat(), 330f + (Math.sin(a) * 120).toFloat(), 1020f + (Math.cos(a) * 180).toFloat(), 330f + (Math.sin(a) * 180).toFloat(), p) }
    }

    private fun car(): Bitmap = page { c, p ->
        c.drawRoundRect(RectF(160f, 760f, 1040f, 1040f), 60f, 60f, p)
        val top = Path().apply { moveTo(360f, 760f); lineTo(460f, 560f); lineTo(800f, 560f); lineTo(900f, 760f); close() }; c.drawPath(top, p)
        c.drawLine(620f, 560f, 620f, 760f, p)
        c.drawRect(430f, 620f, 580f, 740f, p); c.drawRect(660f, 620f, 810f, 740f, p)
        c.drawCircle(360f, 1080f, 110f, p); c.drawCircle(360f, 1080f, 55f, p)
        c.drawCircle(840f, 1080f, 110f, p); c.drawCircle(840f, 1080f, 55f, p)
        c.drawRoundRect(RectF(180f, 820f, 260f, 900f), 20f, 20f, p)
        c.drawRoundRect(RectF(940f, 820f, 1020f, 900f), 20f, 20f, p)
        c.drawLine(160f, 1200f, 1040f, 1200f, p)
    }

    private fun balloon(): Bitmap = page { c, p ->
        c.drawOval(RectF(380f, 260f, 820f, 820f), p)
        val knot = Path().apply { moveTo(560f, 820f); lineTo(600f, 880f); lineTo(640f, 820f) }; c.drawPath(knot, p)
        val string = Path().apply { moveTo(600f, 880f); quadTo(560f, 1000f, 620f, 1120f); quadTo(660f, 1240f, 600f, 1360f) }; c.drawPath(string, p)
        c.drawArc(RectF(470f, 360f, 560f, 500f), 200f, 80f, false, p)
        c.drawOval(RectF(480f, 980f, 520f, 1060f), p); c.drawOval(RectF(700f, 1100f, 740f, 1180f), p)
    }

    private fun rainbow(): Bitmap = page { c, p ->
        val cx = 600f; val base = 1200f
        val radii = listOf(460f, 400f, 340f, 280f, 220f, 160f)
        for (r in radii) { c.drawArc(RectF(cx-r, base-r, cx+r, base+r), 180f, 180f, false, p) }
        c.drawLine(cx-460f, base, cx-160f, base, p); c.drawLine(cx+160f, base, cx+460f, base, p)
        fun cloud(x: Float, y: Float) {
            c.drawCircle(x, y, 60f, p); c.drawCircle(x+70f, y-30f, 70f, p); c.drawCircle(x+150f, y-20f, 65f, p); c.drawCircle(x+210f, y, 55f, p)
            c.drawLine(x-50f, y+50f, x+260f, y+50f, p)
        }
        cloud(40f, 1180f); cloud(700f, 1180f)
    }

    private fun sun(): Bitmap = page { c, p ->
        c.drawCircle(600f, 760f, 220f, p)
        c.drawCircle(530f, 700f, 22f, p); c.drawCircle(670f, 700f, 22f, p)
        val smile = Path().apply { moveTo(520f, 800f); quadTo(600f, 880f, 680f, 800f) }; c.drawPath(smile, p)
        for (i in 0 until 12) {
            val a = Math.toRadians((i * 30).toDouble())
            val x1 = 600f + (Math.cos(a) * 280).toFloat(); val y1 = 760f + (Math.sin(a) * 280).toFloat()
            val x2 = 600f + (Math.cos(a) * 420).toFloat(); val y2 = 760f + (Math.sin(a) * 420).toFloat()
            c.drawLine(x1, y1, x2, y2, p)
        }
    }
}
