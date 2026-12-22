package com.khaledmk.coloring.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface ImportedSource {
    data class Image(val bitmaps: List<Bitmap>) : ImportedSource
    data class PdfError(val message: String) : ImportedSource
}

class ImportRepository(private val context: Context) {
    fun contextCacheDir(): File = context.cacheDir

    suspend fun load(uri: Uri): ImportedSource = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri) ?: ""
        when {
            mime.startsWith("image/") -> {
                val bitmap = try {
                    decodeScaled(uri)
                } catch (_: Exception) {
                    null
                }
                if (bitmap != null) ImportedSource.Image(listOf(LineArt.toLineArt(bitmap)))
                else ImportedSource.PdfError("تعذّر قراءة الصورة")
            }
            mime == "application/pdf" -> loadPdf(uri)
            else -> ImportedSource.PdfError("صيغة غير مدعومة: $mime")
        }
    }

    private fun decodeScaled(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            while (bounds.outWidth / sample > MAX_DIM || bounds.outHeight / sample > MAX_DIM) {
                sample *= 2
            }
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        if (decoded.width <= MAX_DIM && decoded.height <= MAX_DIM) return decoded
        val scale = MAX_DIM.toFloat() / maxOf(decoded.width, decoded.height)
        val w = maxOf(1, (decoded.width * scale).toInt())
        val h = maxOf(1, (decoded.height * scale).toInt())
        return Bitmap.createScaledBitmap(decoded, w, h, true)
    }

    private fun loadPdf(uri: Uri): ImportedSource = try {
        val fd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: return ImportedSource.PdfError("تعذّر فتح ملف PDF")
        fd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount == 0) return ImportedSource.PdfError("ملف PDF فارغ")
                val list = mutableListOf<Bitmap>()
                val count = minOf(renderer.pageCount, MAX_PDF_PAGES)
                for (i in 0 until count) {
                    val page = renderer.openPage(i)
                    val scale = minOf(1f, MAX_DIM.toFloat() / maxOf(page.width, page.height))
                    val width = maxOf(1, (page.width * scale).toInt())
                    val height = maxOf(1, (page.height * scale).toInt())
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    list.add(bitmap)
                }
                ImportedSource.Image(list)
            }
        }
    } catch (e: Exception) {
        ImportedSource.PdfError(e.message ?: "خطأ في قراءة PDF")
    }

    suspend fun savePainting(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "khaled-coloring-${UUID.randomUUID()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/KhaledMKColoring")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext "تعذّر الحفظ"
                val saved = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false
                if (!saved) {
                    resolver.delete(uri, null, null)
                    return@withContext "تعذّر الحفظ"
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "تم الحفظ في الصور"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
                val file = File(dir, "painting-${UUID.randomUUID()}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                "تم الحفظ داخل مجلد التطبيق"
            }
        } catch (_: Exception) {
            "تعذّر الحفظ"
        }
    }

    companion object {
        const val MAX_DIM = 1400
        const val MAX_PDF_PAGES = 8
    }
}
