package com.khaledmk.coloring.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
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

    suspend fun load(uri: Uri): ImportedSource = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri) ?: ""
        when {
            mime.startsWith("image/") -> {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val bitmap = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                if (bitmap != null) ImportedSource.Image(listOf(bitmap)) else ImportedSource.PdfError("تعذّر قراءة الصورة")
            }
            mime == "application/pdf" -> loadPdf(uri)
            else -> ImportedSource.PdfError("صيغة غير مدعومة: $mime")
        }
    }

    private fun loadPdf(uri: Uri): ImportedSource = try {
        val fd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: return ImportedSource.PdfError("تعذّر فتح ملف PDF")
        fd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount == 0) return ImportedSource.PdfError("ملف PDF فارغ")
                val list = mutableListOf<Bitmap>()
                val count = minOf(renderer.pageCount, 12)
                for (i in 0 until count) {
                    val page = renderer.openPage(i)
                    val scale = minOf(1f, 1600f / maxOf(page.width, page.height))
                    val width = maxOf(1, (page.width * scale).toInt())
                    val height = maxOf(1, (page.height * scale).toInt())
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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

    fun savePainting(bitmap: Bitmap, prefix: String = "painting"): File {
        val file = File(context.filesDir, "${prefix}-${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        return file
    }
}
