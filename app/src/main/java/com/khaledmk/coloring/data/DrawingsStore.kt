package com.khaledmk.coloring.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SavedDrawing(val file: File, val lastModified: Long)

class DrawingsStore(private val context: Context) {
    private val dir: File by lazy { File(context.filesDir, "drawings").apply { mkdirs() } }

    fun list(): List<SavedDrawing> =
        (dir.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".png") }
            .sortedByDescending { it.lastModified() }
            .map { SavedDrawing(it, it.lastModified()) }

    fun save(bitmap: Bitmap): File {
        val file = File(dir, "drawing-${UUID.randomUUID()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        return file
    }

    fun load(file: File): Bitmap? = try { BitmapFactory.decodeFile(file.absolutePath) } catch (_: Exception) { null }

    fun delete(file: File) { runCatching { file.delete() } }
}
