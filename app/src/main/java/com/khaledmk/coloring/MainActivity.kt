package com.khaledmk.coloring

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.graphics.Bitmap
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.khaledmk.coloring.data.ImportRepository
import com.khaledmk.coloring.data.ImportedSource
import com.khaledmk.coloring.data.PageStore
import com.khaledmk.coloring.data.StarterPages
import com.khaledmk.coloring.ui.ActionButtons
import com.khaledmk.coloring.ui.ColorPalette
import com.khaledmk.coloring.ui.DrawingCanvas
import com.khaledmk.coloring.ui.HoldToExitButton
import com.khaledmk.coloring.ui.PALETTE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var repo: ImportRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        repo = ImportRepository(this)
        setContent { ColoringApp(repo, this::activateChildLock, this::exitLockedMode) }
    }

    private fun activateChildLock(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) return true
        return try {
            startLockTask()
            true
        } catch (_: Exception) {
            // Device does not allow lock task for a non-device-owner app; full-screen remains.
            false
        }
    }

    private fun exitLockedMode() {
        try {
            stopLockTask()
        } catch (_: Exception) {
        }
    }
}

private const val HISTORY_LIMIT = 6

@Composable
private fun ColoringApp(
    repo: ImportRepository,
    onLock: () -> Boolean,
    onExitLock: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var overlay by remember { mutableStateOf<Bitmap?>(null) }
    var color by remember { mutableStateOf(PALETTE.first().color) }
    var eraser by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("جارٍ تجهيز الصفحات…") }
    var busy by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    val revision = remember { mutableIntStateOf(0) }
    val history = remember { mutableListOf<Bitmap>() }
    val redoStack = remember { mutableListOf<Bitmap>() }

    fun resetHistory() {
        history.clear()
        redoStack.clear()
    }

    fun snapshotForUndo() {
        val current = overlay ?: return
        history.add(Bitmap.createBitmap(current))
        if (history.size > HISTORY_LIMIT) history.removeAt(0)
        redoStack.clear()
    }

    fun undo() {
        val current = overlay ?: return
        if (history.isEmpty()) return
        redoStack.add(current)
        overlay = history.removeAt(history.size - 1)
        revision.intValue++
    }

    fun redoAction() {
        val current = overlay ?: return
        if (redoStack.isEmpty()) return
        history.add(current)
        if (history.size > HISTORY_LIMIT) history.removeAt(0)
        overlay = redoStack.removeAt(redoStack.size - 1)
        revision.intValue++
    }

    fun commitCurrentPage() {
        val currentBase = base ?: return
        val currentOverlay = overlay ?: return
        if (pages.isEmpty() || pageIndex !in pages.indices) return
        val merged = PageStore.merged(currentBase, currentOverlay)
        val updated = pages.toMutableList()
        updated[pageIndex] = merged
        pages = updated
        base = merged
    }

    fun goToPage(target: Int) {
        if (target !in pages.indices || target == pageIndex) return
        commitCurrentPage()
        resetHistory()
        val next = pages[target]
        pageIndex = target
        base = next
        overlay = PageStore.overlayFor(next)
        revision.intValue++
    }

    fun showStarters() {
        scope.launch {
            busy = true
            message = "جارٍ تجهيز الصفحات…"
            val prepared = withContext(Dispatchers.Default) { StarterPages.create() }
            resetHistory()
            pages = prepared
            pageIndex = 0
            base = prepared[0]
            overlay = PageStore.overlayFor(prepared[0])
            revision.intValue++
            message = "اختر لوناً وابدأ التلوين"
            busy = false
        }
    }

    val picker: ManagedActivityResultLauncher<Array<String>, Uri?> =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null || busy) return@rememberLauncherForActivityResult
            scope.launch {
                busy = true
                message = "جارٍ استيراد الملف…"
                when (val result = repo.load(uri)) {
                    is ImportedSource.Image -> {
                        resetHistory()
                        val list = result.bitmaps
                        pages = list
                        pageIndex = 0
                        base = list[0]
                        overlay = PageStore.overlayFor(list[0])
                        revision.intValue++
                        message = if (list.size == 1) {
                            "تم استيراد صفحة واحدة"
                        } else {
                            "تم استيراد ${list.size} صفحات"
                        }
                    }
                    is ImportedSource.PdfError -> message = result.message
                }
                busy = false
            }
        }

    LaunchedEffect(Unit) {
        val prepared = withContext(Dispatchers.Default) { StarterPages.create() }
        if (pages.isEmpty()) {
            pages = prepared
            pageIndex = 0
            base = prepared[0]
            overlay = PageStore.overlayFor(prepared[0])
            message = "اختر لوناً وابدأ التلوين"
            revision.intValue++
        }
    }

    BackHandler(enabled = locked) {
        // Block back navigation while the child lock is active.
    }

    val currentBase = base
    val currentOverlay = overlay
    if (currentBase == null || currentOverlay == null) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Text("جارٍ تجهيز الصفحات…")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ColorPalette(
                selected = color,
                onSelect = { c ->
                    color = c
                    eraser = false
                },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { eraser = !eraser }) {
                Text(if (eraser) "ممحاة مفعّلة" else "ممحاة")
            }
        }
        ActionButtons(
            locked = locked,
            onUndo = ::undo,
            onRedo = ::redoAction,
            onClear = {
                snapshotForUndo()
                overlay?.eraseColor(android.graphics.Color.TRANSPARENT)
                revision.intValue++
            },
            onSave = {
                if (!busy) {
                    val b = currentBase
                    val o = currentOverlay
                    scope.launch {
                        busy = true
                        message = "جارٍ الحفظ…"
                        val merged = withContext(Dispatchers.Default) { PageStore.merged(b, o) }
                        message = repo.savePainting(merged)
                        merged.recycle()
                        busy = false
                    }
                }
            },
            onImport = {
                if (!busy) picker.launch(arrayOf("image/*", "application/pdf"))
            },
            onStarter = {
                if (!busy) showStarters()
            },
            onLock = {
                if (!locked) {
                    val ok = onLock()
                    locked = ok
                    message = if (ok) "تم تفعيل قفل الطفل" else "تعذّر تفعيل القفل على هذا الجهاز"
                }
            }
        )
        if (pages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = { goToPage(pageIndex - 1) }, enabled = pageIndex > 0) {
                    Text("السابق")
                }
                Text(
                    text = "صفحة ${pageIndex + 1}/${pages.size}",
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Button(onClick = { goToPage(pageIndex + 1) }, enabled = pageIndex < pages.size - 1) {
                    Text("التالي")
                }
            }
        }
        DrawingCanvas(
            baseBitmap = currentBase,
            overlay = currentOverlay,
            color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt()
            ),
            strokeWidth = 16f,
            eraser = eraser,
            revision = revision,
            onStrokeStart = ::snapshotForUndo,
            onStrokeProgress = { revision.intValue++ },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        if (message.isNotEmpty()) {
            Text(text = message, modifier = Modifier.padding(vertical = 4.dp))
        }
        if (locked) {
            HoldToExitButton(
                onExit = {
                    onExitLock()
                    locked = false
                    message = "تم إلغاء قفل الطفل"
                }
            )
        }
    }
}
