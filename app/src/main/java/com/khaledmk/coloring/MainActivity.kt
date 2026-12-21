package com.khaledmk.coloring

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.khaledmk.coloring.data.ImportRepository
import com.khaledmk.coloring.data.ImportedSource
import com.khaledmk.coloring.data.PageStore
import com.khaledmk.coloring.ui.ActionButtons
import com.khaledmk.coloring.ui.ColorPalette
import com.khaledmk.coloring.ui.DrawingCanvas
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var repo: ImportRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = ImportRepository(this)
        setContent { ColoringApp(repo, this::activateChildLock, this::exitLockedMode) }
    }

    private fun activateChildLock() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        if (am.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE) return
        try {
            startLockTask()
        } catch (_: Exception) {
            // Device does not allow lock task for a non-device-owner app; full-screen remains.
        }
    }

    private fun exitLockedMode() {
        try { stopLockTask() } catch (_: Exception) { }
    }
}

@Composable
private fun ColoringApp(
    repo: ImportRepository,
    onLock: () -> Unit,
    onExitLock: () -> Unit
) {
    val defaultBitmap = remember {
        Bitmap.createBitmap(600, 900, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.WHITE)
        }
    }
    var base by remember { mutableStateOf(defaultBitmap) }
    var overlay by remember { mutableStateOf(PageStore.overlayFor(defaultBitmap)) }
    var color by remember { mutableStateOf(Color(0xFFE53935)) }
    var eraser by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var pageIndex by remember { mutableStateOf(0) }
    val history = remember { mutableListOf<Bitmap>() }
    val redoStack = remember { mutableListOf<Bitmap>() }

    val picker: ManagedActivityResultLauncher<Array<String>, Uri?> =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                when (val result = repo.load(uri)) {
                    is ImportedSource.Image -> {
                        pages = result.bitmaps
                        pageIndex = 0
                        base = result.bitmaps[0]
                        overlay = PageStore.overlayFor(base)
                        history.clear()
                        redoStack.clear()
                        message = "تم استيراد ${result.bitmaps.size} صفحة"
                    }
                    is ImportedSource.PdfError -> message = result.message
                }
            }
        }

    fun snapshotForUndo() {
        history.add(Bitmap.createBitmap(overlay))
        if (history.size > 20) history.removeAt(0)
        redoStack.clear()
    }

    fun undo() {
        if (history.isEmpty()) return
        redoStack.add(Bitmap.createBitmap(overlay))
        overlay = history.removeAt(history.size - 1)
    }

    fun redoAction() {
        if (redoStack.isEmpty()) return
        history.add(Bitmap.createBitmap(overlay))
        overlay = redoStack.removeAt(redoStack.size - 1)
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            ColorPalette(color) { c -> color = c; eraser = false }
            Button(onClick = { eraser = !eraser }, modifier = Modifier.padding(4.dp)) {
                Text(if (eraser) "ممحاة: on" else "ممحاة: off")
            }
        }
        ActionButtons(
            onUndo = ::undo,
            onRedo = ::redoAction,
            onClear = {
                snapshotForUndo()
                overlay.eraseColor(android.graphics.Color.TRANSPARENT)
            },
            onSave = { repo.savePainting(PageStore.merged(base, overlay)); message = "تم الحفظ" },
            onImport = { picker.launch(arrayOf("image/*", "application/pdf")) },
            onLock = onLock
        )
        if (pages.size > 1) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = {
                    if (pageIndex > 0) {
                        pageIndex--
                        base = pages[pageIndex]
                        overlay = PageStore.overlayFor(base)
                    }
                }) { Text("السابق") }
                Text("صفحة ${pageIndex + 1}/${pages.size}", modifier = Modifier.padding(8.dp))
                Button(onClick = {
                    if (pageIndex < pages.size - 1) {
                        pageIndex++
                        base = pages[pageIndex]
                        overlay = PageStore.overlayFor(base)
                    }
                }) { Text("التالي") }
            }
        }
        DrawingCanvas(
            baseBitmap = base,
            overlay = overlay,
            color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(), (color.red * 255).toInt(),
                (color.green * 255).toInt(), (color.blue * 255).toInt()
            ),
            strokeWidth = 14f,
            eraser = eraser,
            onStrokeStart = ::snapshotForUndo,
            modifier = Modifier.weight(1f)
        )
        if (message.isNotEmpty()) Text(message, modifier = Modifier.padding(4.dp))
        Button(onClick = onExitLock, modifier = Modifier.fillMaxWidth()) { Text("خروج البالغ") }
    }
}
