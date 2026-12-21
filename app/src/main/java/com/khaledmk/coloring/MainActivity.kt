package com.khaledmk.coloring

import android.app.ActivityManager
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.khaledmk.coloring.data.DrawingsStore
import com.khaledmk.coloring.data.ImportRepository
import com.khaledmk.coloring.data.ImportedSource
import com.khaledmk.coloring.ui.ColoringScreen
import com.khaledmk.coloring.ui.ColoringSource
import com.khaledmk.coloring.ui.GalleryScreen
import com.khaledmk.coloring.ui.HomeScreen
import com.khaledmk.coloring.ui.MyDrawingsScreen
import com.khaledmk.coloring.ui.ParentGateDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Screen {
    data object Home : Screen
    data object Gallery : Screen
    data object MyDrawings : Screen
    data class Coloring(val source: ColoringSource) : Screen
}

class MainActivity : ComponentActivity() {
    private lateinit var repo: ImportRepository
    private lateinit var drawingsStore: DrawingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        repo = ImportRepository(this)
        drawingsStore = DrawingsStore(this)
        setContent { AppRoot() }
    }

    private fun isLockTaskActive(): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val state = am.lockTaskModeState
        return state == ActivityManager.LOCK_TASK_MODE_PINNED || state == ActivityManager.LOCK_TASK_MODE_LOCKED
    }

    private fun activateChildLock(): Boolean {
        if (isLockTaskActive()) return true
        return try { startLockTask(); true } catch (_: Exception) { false }
    }

    private fun exitLockedMode() { try { stopLockTask() } catch (_: Exception) {} }

    @androidx.compose.runtime.Composable
    private fun AppRoot() {
        val scope = rememberCoroutineScope()
        var screen by remember { mutableStateOf<Screen>(Screen.Home) }
        var showParentGate by remember { mutableStateOf(false) }
        var parentUnlocked by remember { mutableStateOf(false) }
        var locked by remember { mutableStateOf(false) }
        var lockPending by remember { mutableStateOf(false) }
        var lockMessage by remember { mutableStateOf("") }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                when (val result = withContext(Dispatchers.IO) { repo.load(uri) }) {
                    is ImportedSource.Image -> screen = Screen.Coloring(ColoringSource.Imported(result.bitmaps, "صورة مستوردة"))
                    is ImportedSource.PdfError -> lockMessage = result.message
                }
            }
        }

        LaunchedEffect(Unit) {
            while (true) {
                val active = isLockTaskActive()
                if (active && !locked) { locked = true; lockPending = false }
                else if (!active && locked) { locked = false }
                if (lockPending && active) lockPending = false
                delay(400)
            }
        }

        fun requestLock() {
            if (locked || lockPending) return
            val requested = activateChildLock()
            if (!requested) { lockMessage = "تعذّر تفعيل القفل على هذا الجهاز" }
            else if (isLockTaskActive()) { locked = true; lockPending = false }
            else { lockPending = true; lockMessage = "اضغط «موافق» في نافذة النظام لتأكيد القفل" }
        }

        fun exitLock() { exitLockedMode(); locked = false; lockPending = false }

        when (val s = screen) {
            is Screen.Home -> HomeScreen(
                onColoring = { screen = Screen.Gallery },
                onFreeDraw = { screen = Screen.Coloring(ColoringSource.FreeDraw) },
                onImport = { picker.launch(arrayOf("image/*", "application/pdf")) },
                onMyDrawings = { screen = Screen.MyDrawings },
                onParentGate = { showParentGate = true },
                lockVisible = true,
                onLock = { requestLock() }
            )
            is Screen.Gallery -> GalleryScreen(
                onBack = { if (!locked) screen = Screen.Home },
                onOpenPage = { page -> screen = Screen.Coloring(ColoringSource.Starter(page.titleAr, page.draw)) }
            )
            is Screen.MyDrawings -> MyDrawingsScreen(
                store = drawingsStore,
                onBack = { if (!locked) screen = Screen.Home },
                onOpen = { saved -> scope.launch { val bmp = withContext(Dispatchers.IO) { drawingsStore.load(saved.file) }; if (bmp != null) screen = Screen.Coloring(ColoringSource.Saved(saved.file, bmp)) } }
            )
            is Screen.Coloring -> ColoringScreen(
                source = s.source,
                repo = repo,
                store = drawingsStore,
                onBack = { if (!locked) screen = Screen.Home },
                locked = locked,
                lockPending = lockPending,
                onLock = { requestLock() },
                onExitLock = { exitLock() }
            )
        }

        if (showParentGate) {
            ParentGateDialog(
                onDismiss = { showParentGate = false },
                onUnlock = { showParentGate = false; parentUnlocked = true; if (locked) exitLock() }
            )
        }

        LaunchedEffect(lockMessage) {
            if (lockMessage.isNotEmpty()) {
                android.widget.Toast.makeText(this@MainActivity, lockMessage, android.widget.Toast.LENGTH_SHORT).show()
                lockMessage = ""
            }
        }
    }
}
