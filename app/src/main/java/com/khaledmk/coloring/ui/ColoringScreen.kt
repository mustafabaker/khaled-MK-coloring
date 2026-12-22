package com.khaledmk.coloring.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khaledmk.coloring.data.DrawingsStore
import com.khaledmk.coloring.data.FloodFill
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
    var tool by remember { mutableStateOf(Tool.BRUSH) }
    var brushWidth by remember { mutableStateOf(16f) }
    var filling by remember { mutableStateOf(false) }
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
    fun handleFill(px: Int, py: Int) {
        val b = base ?: return
        val o = overlay ?: return
        if (busy || filling || locked) return
        val fillColor = Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt()
        )
        filling = true
        snapshotForUndo()
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                val w = b.width
                val h = b.height
                val basePx = IntArray(w * h)
                b.getPixels(basePx, 0, w, 0, 0, w, h)
                val overlayPx = IntArray(w * h)
                o.getPixels(overlayPx, 0, w, 0, 0, w, h)
                val count = FloodFill.fillPixels(basePx, overlayPx, w, h, px, py, fillColor)
                Pair(overlayPx, count)
            }
            if (result.second > 0) {
                o.setPixels(result.first, 0, b.width, 0, 0, b.width, b.height)
                revision.intValue++
            } else if (history.isNotEmpty()) {
                history.removeAt(history.size - 1)
            }
            filling = false
        }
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
            message = ""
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

    val pageTitle = when (source) {
        is ColoringSource.Starter -> "صفحة: ${source.name}"
        is ColoringSource.FreeDraw -> "رسم حر"
        is ColoringSource.Imported -> source.label
        is ColoringSource.Saved -> "رسم محفوظ"
    }
    val controlsEnabled = !locked && !busy && !filling

    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TopIconAction(label = "رجوع", icon = AppIcons.Back, onClick = { if (!locked) onBack() }, enabled = !locked)
            Text(
                text = pageTitle,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = ComposeColor(0xFF263238)
            )
            TopIconAction(label = "تراجع", icon = AppIcons.Undo, onClick = ::undo, enabled = !locked && history.isNotEmpty())
            TopIconAction(label = "إعادة", icon = AppIcons.Redo, onClick = ::redoAction, enabled = !locked && redoStack.isNotEmpty())
            TopIconAction(
                label = "مسح",
                icon = AppIcons.Delete,
                onClick = { if (!locked) { snapshotForUndo(); overlay?.eraseColor(Color.TRANSPARENT); revision.intValue++ } },
                enabled = !locked
            )
            TopIconAction(
                label = "حفظ",
                icon = AppIcons.Save,
                onClick = {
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
                enabled = !locked && !busy
            )
            TopIconAction(label = "قفل", icon = AppIcons.Lock, onClick = onLock, enabled = !locked && !lockPending)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            DrawingCanvas(
                baseBitmap = currentBase,
                overlay = currentOverlay,
                color = Color.argb(
                    (color.alpha * 255).toInt(),
                    (color.red * 255).toInt(),
                    (color.green * 255).toInt(),
                    (color.blue * 255).toInt()
                ),
                strokeWidth = brushWidth,
                tool = tool,
                revision = revision,
                onStrokeStart = { if (!locked) snapshotForUndo() },
                onStrokeProgress = { revision.intValue++ },
                onTapFill = ::handleFill,
                modifier = Modifier.fillMaxSize()
            )
            if (message.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(6.dp)
                        .background(ComposeColor(0xE6FFFFFF), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(text = message, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ComposeColor(0xFF263238))
                }
            }
            if (pages.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(label = "السابق", onClick = { goToPage(pageIndex - 1) }, enabled = !locked && pageIndex > 0)
                    Text(
                        text = "صفحة ${pageIndex + 1}/${pages.size}",
                        modifier = Modifier
                            .background(ComposeColor(0xE6FFFFFF), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ComposeColor(0xFF263238)
                    )
                    PillButton(label = "التالي", onClick = { goToPage(pageIndex + 1) }, enabled = !locked && pageIndex < pages.size - 1)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SizePicker(
                    selected = brushWidth,
                    onSelect = { brushWidth = it },
                    enabled = controlsEnabled
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToolPill(
                        label = "فرشاة",
                        icon = AppIcons.Brush,
                        selected = tool == Tool.BRUSH,
                        onClick = { tool = Tool.BRUSH },
                        enabled = controlsEnabled
                    )
                    ToolPill(
                        label = "دلو",
                        icon = AppIcons.Fill,
                        selected = tool == Tool.FILL,
                        onClick = { tool = Tool.FILL },
                        enabled = controlsEnabled
                    )
                    ToolPill(
                        label = "ممحاة",
                        icon = AppIcons.Eraser,
                        selected = tool == Tool.ERASER,
                        onClick = { tool = Tool.ERASER },
                        enabled = controlsEnabled
                    )
                }
            }
            Spacer(Modifier.width(24.dp))
            ColorTray(
                selected = color,
                onSelect = { c ->
                    color = c
                    if (tool == Tool.ERASER) tool = Tool.BRUSH
                },
                enabled = controlsEnabled
            )
        }
        if (locked) HoldToExitButton(onExit = onExitLock)
    }
}
