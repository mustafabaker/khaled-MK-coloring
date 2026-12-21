package com.khaledmk.coloring.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeoutOrNull

data class PaletteColor(val color: Color, val name: String)

val PALETTE = listOf(
    PaletteColor(Color(0xFFE53935), "أحمر"),
    PaletteColor(Color(0xFFFB8C00), "برتقالي"),
    PaletteColor(Color(0xFFFDD835), "أصفر"),
    PaletteColor(Color(0xFF43A047), "أخضر"),
    PaletteColor(Color(0xFF1E88E5), "أزرق"),
    PaletteColor(Color(0xFF8E24AA), "بنفسجي"),
    PaletteColor(Color(0xFFEC407A), "وردي"),
    PaletteColor(Color(0xFF6D4C41), "بني"),
    PaletteColor(Color(0xFF000000), "أسود")
)

@Composable
fun ColorPalette(
    selected: Color,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.horizontalScroll(rememberScrollState())
    ) {
        PALETTE.forEach { entry ->
            val c = entry.color
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (selected == c) 3.dp else 1.dp,
                        color = if (selected == c) Color(0xFF212121) else Color(0xFFBDBDBD),
                        shape = CircleShape
                    )
                    .semantics {
                        contentDescription = "لون ${entry.name}"
                        role = Role.Button
                    }
                    .clickable { onSelect(c) }
            )
        }
    }
}

@Composable
fun ActionButtons(
    locked: Boolean,
    lockPending: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onImport: (() -> Unit)? = null,
    onStarter: (() -> Unit)? = null,
    onLock: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(rememberScrollState())
    ) {
        Button(onClick = onUndo, modifier = Modifier.padding(4.dp)) { Text("تراجع") }
        Button(onClick = onRedo, modifier = Modifier.padding(4.dp)) { Text("إعادة") }
        Button(onClick = onClear, modifier = Modifier.padding(4.dp)) { Text("مسح") }
        Button(onClick = onSave, modifier = Modifier.padding(4.dp)) { Text("حفظ") }
        if (onImport != null) Button(onClick = onImport, enabled = !locked, modifier = Modifier.padding(4.dp)) { Text("استيراد") }
        if (onStarter != null) Button(onClick = onStarter, enabled = !locked, modifier = Modifier.padding(4.dp)) { Text("صفحات جاهزة") }
        Button(
            onClick = onLock,
            enabled = !locked && !lockPending,
            modifier = Modifier.padding(4.dp)
        ) {
            Text(
                when {
                    locked -> "القفل مفعّل"
                    lockPending -> "بانتظار التأكيد…"
                    else -> "قفل الطفل"
                }
            )
        }
    }
}

@Composable
fun HoldToExitButton(onExit: () -> Unit, modifier: Modifier = Modifier) {
    var holding by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (holding) Color(0xFFB71C1C) else Color(0xFF37474F))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        val released = withTimeoutOrNull(3000) { tryAwaitRelease() }
                        holding = false
                        if (released == null) onExit()
                    }
                )
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (holding) "استمر بالضغط للخروج…" else "خروج البالغ: اضغط مطولًا 3 ثوانٍ",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
