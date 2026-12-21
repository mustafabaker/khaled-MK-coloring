package com.khaledmk.coloring.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val PALETTE = listOf(
    Color(0xFFE53935), Color(0xFFFB8C00), Color(0xFFFDD835),
    Color(0xFF43A047), Color(0xFF1E88E5), Color(0xFF8E24AA),
    Color(0xFF000000)
)

@Composable
fun ColorPalette(selected: Color, onSelect: (Color) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PALETTE.forEach { c ->
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(if (selected == c) 3.dp else 1.dp, Color.White)
                    .clickable { onSelect(c) }
            )
        }
    }
}

@Composable
fun ActionButtons(
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onImport: () -> Unit,
    onLock: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onUndo, modifier = Modifier.padding(4.dp)) { Text("تراجع") }
        Button(onClick = onRedo, modifier = Modifier.padding(4.dp)) { Text("إعادة") }
        Button(onClick = onClear, modifier = Modifier.padding(4.dp)) { Text("مسح") }
        Button(onClick = onSave, modifier = Modifier.padding(4.dp)) { Text("حفظ") }
        Button(onClick = onImport, modifier = Modifier.padding(4.dp)) { Text("استيراد") }
        Button(onClick = onLock, modifier = Modifier.padding(4.dp)) { Text("قفل الطفل") }
    }
}
