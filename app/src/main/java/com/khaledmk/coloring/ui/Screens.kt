package com.khaledmk.coloring.ui

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khaledmk.coloring.data.ColoringPage
import com.khaledmk.coloring.data.DrawingsStore
import com.khaledmk.coloring.data.ImportRepository
import com.khaledmk.coloring.data.ImportedSource
import com.khaledmk.coloring.data.PageCategory
import com.khaledmk.coloring.data.PageStore
import com.khaledmk.coloring.data.SavedDrawing
import com.khaledmk.coloring.data.StarterPages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    onColoring: () -> Unit,
    onFreeDraw: () -> Unit,
    onImport: () -> Unit,
    onMyDrawings: () -> Unit,
    onParentGate: () -> Unit,
    lockVisible: Boolean,
    onLock: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("تلوين خالد", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Row {
                TextButton(onClick = onParentGate) { Text("للأهل") }
                if (lockVisible) TextButton(onClick = onLock) { Text("قفل") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("اختر ماذا تريد", fontSize = 20.sp, color = Color(0xFF455A64))
        Spacer(Modifier.height(24.dp))
        HomeBigButton("تلوين جاهز", AppIcons.Palette, Color(0xFFFFF3E0), onColoring)
        HomeBigButton("رسم حر", AppIcons.Brush, Color(0xFFE8F5E9), onFreeDraw)
        HomeBigButton("صورة من الجهاز", AppIcons.Image, Color(0xFFE3F2FD), onImport)
        HomeBigButton("رسوماتي", AppIcons.Folder, Color(0xFFF3E5F5), onMyDrawings)
    }
}

@Composable
private fun HomeBigButton(label: String, icon: ImageVector, bg: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = bg),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(34.dp), tint = Color(0xFF37474F))
            Spacer(Modifier.width(14.dp))
            Text(label, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    onOpenPage: (ColoringPage) -> Unit
) {
    var category by remember { mutableStateOf<PageCategory?>(null) }
    val assets = LocalContext.current.assets
    val pages = remember(category, assets) { category?.let { StarterPages.byCategory(it, assets) } ?: emptyList() }
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (category == null) onBack() else category = null }) { Text("رجوع") }
            Spacer(Modifier.width(8.dp))
            Text(if (category == null) "اختر فئة" else category!!.titleAr, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        if (category == null) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                PageCategory.values().forEach { cat ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { category = cat },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F7F7))
                    ) {
                        Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(cat.titleAr, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.weight(1f))
                            Text("${StarterPages.byCategory(cat, assets).size} صفحات", color = Color(0xFF616161))
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 160.dp), contentPadding = PaddingValues(4.dp)) {
                items(pages, key = { it.id }) { page ->
                    PageThumb(page = page, onClick = { onOpenPage(page) })
                }
            }
        }
    }
}

@Composable
private fun PageThumb(page: ColoringPage, onClick: () -> Unit) {
    var bmp by remember(page.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(page.id) {
        bmp = withContext(Dispatchers.Default) { page.draw() }
    }
    Card(
        modifier = Modifier.padding(8.dp).fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val b = bmp
            if (b != null) {
                Image(bitmap = b.asImageBitmap(), contentDescription = page.titleAr, modifier = Modifier.fillMaxWidth().aspectRatio(0.75f).background(Color.White), contentScale = ContentScale.Fit)
            } else {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.75f), contentAlignment = Alignment.Center) { Text("...") }
            }
            Text(page.titleAr, modifier = Modifier.padding(8.dp), fontSize = 18.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun MyDrawingsScreen(
    store: DrawingsStore,
    onBack: () -> Unit,
    onOpen: (SavedDrawing) -> Unit
) {
    var items by remember { mutableStateOf<List<SavedDrawing>>(emptyList()) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) { items = withContext(Dispatchers.IO) { store.list() } }
    Column(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Spacer(Modifier.width(8.dp))
            Text("رسوماتي", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("لا توجد رسومات محفوظة بعد", fontSize = 20.sp, color = Color.Gray) }
        } else {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 160.dp), contentPadding = PaddingValues(4.dp)) {
                items(items, key = { it.file.absolutePath }) { item ->
                    var bmp by remember(item.file.absolutePath) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(item.file.absolutePath) { bmp = withContext(Dispatchers.IO) { store.load(item.file) } }
                    Card(modifier = Modifier.padding(8.dp).fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val b = bmp
                            if (b != null) Image(bitmap = b.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(0.75f).clickable { onOpen(item) }.background(Color.White), contentScale = ContentScale.Fit)
                            else Box(Modifier.fillMaxWidth().aspectRatio(0.75f), contentAlignment = Alignment.Center) { Text("...") }
                            Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { onOpen(item) }) { Text("فتح") }
                                TextButton(onClick = { store.delete(item.file); refresh++ }) { Text("حذف") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentGateDialog(onDismiss: () -> Unit, onUnlock: () -> Unit) {
    val a = remember { (2..9).random() }
    val b = remember { (2..9).random() }
    var answer by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("للأهل") },
        text = {
            Column {
                Text("لحماية الإعدادات، اكتب ناتج: $a + $b")
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { answer = (answer.toIntOrNull()?.let { it - 1 } ?: 0).coerceAtLeast(0).toString() }) { Text("-") }
                    Text(answer.ifEmpty { "0" }, modifier = Modifier.padding(horizontal = 16.dp), fontSize = 24.sp)
                    OutlinedButton(onClick = { answer = ((answer.toIntOrNull() ?: 0) + 1).toString() }) { Text("+") }
                }
                if (wrong) Text("إجابة غير صحيحة", color = Color(0xFFD32F2F))
            }
        },
        confirmButton = { TextButton(onClick = { if ((answer.toIntOrNull() ?: -1) == a + b) onUnlock() else wrong = true }) { Text("متابعة") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
