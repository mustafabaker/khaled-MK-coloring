package com.khaledmk.coloring.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.khaledmk.coloring.data.DrawingsStore
import com.khaledmk.coloring.data.ImportRepository
import com.khaledmk.coloring.data.PageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

sealed interface ColoringSource {
    data class Starter(val name: String, val loader: () -> Bitmap) : ColoringSource
    data object FreeDraw : ColoringSource
    data class Imported(val bitmaps: List<Bitmap>, val label: String) : ColoringSource
    data class Saved(val file: File, val bitmap: Bitmap) : ColoringSource
}

private const val HISTORY_LIMIT = 6

@Composable
fun ColoringScreen(
    source: ColoringSource,
    repo: ImportRepository,
    store: DrawingsStore,
    onBack: () -> Unit,
    locked: Boolean,
    lockPending: Boolean,
    onLock: () -> Unit,
    onExitLock: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var overlay by remember { mutableStateOf<Bitmap?>(null) }
    var color by remember { mutableStateOf(PALETTE.first().color) }
    var eraser by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("جارٍ تجهيز الصفحة…") }
    var busy by remember { mutableStateOf(false) }
    val revision = remember { mutableIntStateOf(0) }
    val history = remember { mutableListOf<Bitmap>() }
    val redoStack = remember { mutableListOf<Bitmap>() }

    fun resetHistory() { history.clear(); redoStack.clear() }
    fun snapshotForUndo() { val current = overlay ?: return; history.add(Bitmap.createBitmap(current)); if (history.size > HISTORY_LIMIT) history.removeAt(0); redoStack.clear() }
    fun undo() { val current = overlay ?: return; if (history.isEmpty()) return; redoStack.add(current); overlay = history.removeAt(history.size - 1); revision.intValue++ }
    fun redoAction() { val current = overlay ?: return; if (redoStack.isEmpty()) return; history.add(current); if (history.size > HISTORY_LIMIT) history.removeAt(0); overlay = redoStack.removeAt(redoStack.size - 1); revision.intValue++ }

    fun overlayFile(index: Int): File = File(repo.contextCacheDir(), "overlay-$index.png")
    fun clearOverlayCache() { repo.contextCacheDir().listFiles { file -> file.name.startsWith("overlay-") }?.forEach { it.delete() } }
    fun writeOverlay(index: Int, bitmap: Bitmap) { try { FileOutputStream(overlayFile(index)).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) } } catch (_: Exception) {} }
    fun readOverlay(index: Int, baseBitmap: Bitmap): Bitmap {
        val restored = PageStore.overlayFor(baseBitmap)
        val file = overlayFile(index)
        if (!file.exists()) return restored
        val saved = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return restored
        val canvas = Canvas(restored)
        if (saved.width == baseBitmap.width && saved.height == baseBitmap.height) canvas.drawBitmap(saved, 0f, 0f, null)
        else canvas.drawBitmap(saved, null, android.graphics.Rect(0, 0, baseBitmap.width, baseBitmap.height), null)
        saved.recycle(); return restored
    }
    fun goToPage(target: Int) {
        if (target !in pages.indices || target == pageIndex) return
        val currentOverlay = overlay ?: return
        writeOverlay(pageIndex, currentOverlay)
        resetHistory()
        val next = pages[target]
        pageIndex = target; base = next; overlay = readOverlay(target, next); revision.intValue++
    }

    LaunchedEffect(source) {
        busy = true
        message = "جارٍ تجهيز الصفحة…"
        try {
            clearOverlayCache()
            val prepared = withContext(Dispatchers.Default) {
                when (source) {
                    is ColoringSource.Starter -> listOf(source.loader())
                    is ColoringSource.FreeDraw -> {
                        val b = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
                        b.eraseColor(Color.WHITE); listOf(b)
                    }
                    is ColoringSource.Imported -> source.bitmaps
                    is ColoringSource.Saved -> listOf(source.bitmap.copy(Bitmap.Config.ARGB_8888, true))
                }
            }
            resetHistory()
            pages = prepared
            pageIndex = 0
            base = prepared[0]
            overlay = PageStore.overlayFor(prepared[0])
            message = when (source) {
                is ColoringSource.Starter -> "صفحة: ${source.name}"
                is ColoringSource.FreeDraw -> "رسم حر"
                is ColoringSource.Imported -> if (prepared.size == 1) "تم استيراد صفحة واحدة" else "تم استيراد ${prepared.size} صفحات"
                is ColoringSource.Saved -> "رسم محفوظ"
            }
            revision.intValue++
        } catch (t: Throwable) {
            val fallback = Bitmap.createBitmap(720, 960, Bitmap.Config.ARGB_8888)
            fallback.eraseColor(Color.WHITE)
            pages = listOf(fallback); pageIndex = 0; base = fallback; overlay = PageStore.overlayFor(fallback)
            message = "تعذّر تحميل الصفحة، يمكنك الرسم هنا"
            revision.intValue++
        } finally { busy = false }
    }

    BackHandler { if (!locked) onBack() }

    val currentBase = base
    val currentOverlay = overlay
    if (currentBase == null || currentOverlay == null) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) { Text(message) }
        return
    }

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (!locked) onBack() }, enabled = !locked) { Text("رجوع") }
            Spacer(Modifier.width(4.dp))
            ColorPalette(selected = color, onSelect = { c -> color = c; eraser = false }, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Button(onClick = { eraser = !eraser }) { Text(if (eraser) "ممحاة مفعّلة" else "ممحاة") }
        }
        ActionButtons(
            locked = locked,
            lockPending = lockPending,
            onUndo = ::undo,
            onRedo = ::redoAction,
            onClear = { snapshotForUndo(); overlay?.eraseColor(Color.TRANSPARENT); revision.intValue++ },
            onSave = {
                if (!busy) {
                    val b = currentBase; val o = currentOverlay
                    scope.launch {
                        busy = true; message = "جارٍ الحفظ…"
                        val merged = withContext(Dispatchers.Default) { PageStore.merged(b, o) }
                        val savedFile = withContext(Dispatchers.IO) { store.save(merged) }
                        val galleryMsg = repo.savePainting(merged)
                        message = "$galleryMsg — محفوظ أيضًا في رسوماتي"
                        busy = false
                    }
                }
            },
            onImport = null,
            onStarter = null,
            onLock = onLock
        )
        if (pages.size > 1) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { goToPage(pageIndex - 1) }, enabled = pageIndex > 0) { Text("السابق") }
                Text(text = "صفحة ${pageIndex + 1}/${pages.size}", modifier = Modifier.padding(horizontal = 12.dp))
                Button(onClick = { goToPage(pageIndex + 1) }, enabled = pageIndex < pages.size - 1) { Text("التالي") }
            }
        }
        DrawingCanvas(
            baseBitmap = currentBase,
            overlay = currentOverlay,
            color = Color.argb((color.alpha * 255).toInt(), (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt()),
            strokeWidth = 16f,
            eraser = eraser,
            revision = revision,
            onStrokeStart = ::snapshotForUndo,
            onStrokeProgress = { revision.intValue++ },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        if (message.isNotEmpty()) Text(text = message, modifier = Modifier.padding(vertical = 4.dp))
        if (locked) HoldToExitButton(onExit = onExitLock)
    }
}
