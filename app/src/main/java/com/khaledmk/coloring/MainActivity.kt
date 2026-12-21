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
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {
    private lateinit var repo: ImportRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        repo = ImportRepository(this)
        setContent {
            ColoringApp(repo, this::activateChildLock, this::isLockTaskActive, this::exitLockedMode)
        }
    }

    private fun isLockTaskActive(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val state = am.lockTaskModeState
        return state == ActivityManager.LOCK_TASK_MODE_PINNED ||
            state == ActivityManager.LOCK_TASK_MODE_LOCKED
    }

    private fun activateChildLock(): Boolean {
        if (isLockTaskActive()) return true
        return try {
            // The system may show a confirmation dialog; state is observed by the UI.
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
    onLockActive: () -> Boolean,
    onExitLock: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var overlay by remember { mutableStateOf<Bitmap?>(null) }
    var color by remember { mutableStateOf(PALETTE.first().color) }
    var eraser by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("جارٍ تجهيز الصفحات…") }
    var busy by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var lockPending by remember { mutableStateOf(false) }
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

    fun overlayFile(index: Int) = File(context.cacheDir, "overlay-$index.png")

    fun clearOverlayCache() {
        context.cacheDir.listFiles { file -> file.name.startsWith("overlay-") }?.forEach { it.delete() }
    }

    fun writeOverlay(index: Int, bitmap: Bitmap) {
        try {
            FileOutputStream(overlayFile(index)).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } catch (_: Exception) {
        }
    }

    fun readOverlay(index: Int, baseBitmap: Bitmap): Bitmap {
        val restored = PageStore.overlayFor(baseBitmap)
        val file = overlayFile(index)
        if (!file.exists()) return restored
        val saved = android.graphics.BitmapFactory.decodeFile(file.absolutePath) ?: return restored
        val canvas = android.graphics.Canvas(restored)
        if (saved.width == baseBitmap.width && saved.height == baseBitmap.height) {
            canvas.drawBitmap(saved, 0f, 0f, null)
        } else {
            val target = android.graphics.Rect(0, 0, baseBitmap.width, baseBitmap.height)
            canvas.drawBitmap(saved, null, target, null)
        }
        saved.recycle()
        return restored
    }

    fun goToPage(target: Int) {
        if (target !in pages.indices || target == pageIndex) return
        val currentOverlay = overlay ?: return
        writeOverlay(pageIndex, currentOverlay)
        resetHistory()
        val next = pages[target]
        pageIndex = target
        base = next
        overlay = readOverlay(target, next)
        revision.intValue++
    }

    fun showStarters() {
        scope.launch {
            busy = true
            message = "جارٍ تجهيز الصفحات…"
            val prepared = withContext(Dispatchers.Default) { StarterPages.create() }
            clearOverlayCache()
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
                        clearOverlayCache()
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
        clearOverlayCache()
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

    // Screen pinning can require a system confirmation dialog and can also be ended
    // outside the app, so the system lock state is the source of truth for the UI.
    LaunchedEffect(Unit) {
        var pendingMs = 0
        while (true) {
            val active = onLockActive()
            if (active && !locked) {
                locked = true
                lockPending = false
                message = "تم تفعيل قفل الطفل"
            } else if (!active && locked) {
                locked = false
                message = "تم إلغاء قفل الطفل"
            }
            if (lockPending) {
                if (active) {
                    lockPending = false
                } else {
                    pendingMs += 400
                    if (pendingMs >= 15_000) {
                        lockPending = false
                        message = "لم يتم تأكيد قفل الطفل"
                    }
                }
            } else {
                pendingMs = 0
            }
            delay(400)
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
            lockPending = lockPending,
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
                if (!locked && !lockPending) {
                    val requested = onLock()
                    if (!requested) {
                        message = "تعذّر تفعيل القفل على هذا الجهاز"
                    } else if (onLockActive()) {
                        locked = true
                        message = "تم تفعيل قفل الطفل"
                    } else {
                        lockPending = true
                        message = "اضغط «موافق» في نافذة النظام لتأكيد القفل"
                    }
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
                    lockPending = false
                    message = "تم إلغاء قفل الطفل"
                }
            )
        }
    }
}
