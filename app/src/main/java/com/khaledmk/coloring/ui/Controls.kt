package com.khaledmk.coloring.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeoutOrNull

enum class Tool { BRUSH, FILL, ERASER }

data class PaletteColor(val color: Color, val name: String)

/** Crayon colours: bright, two rows of six, thumb-sized targets. */
val PALETTE = listOf(
    PaletteColor(Color(0xFFE53935), "أحمر"),
    PaletteColor(Color(0xFFFF8F00), "برتقالي"),
    PaletteColor(Color(0xFFFDD835), "أصفر"),
    PaletteColor(Color(0xFF8BC34A), "أخضر فاتح"),
    PaletteColor(Color(0xFF2E9D4A), "أخضر"),
    PaletteColor(Color(0xFF29B6F6), "سماوي"),
    PaletteColor(Color(0xFF2962FF), "أزرق"),
    PaletteColor(Color(0xFF8E24AA), "بنفسجي"),
    PaletteColor(Color(0xFFFF6FB0), "وردي"),
    PaletteColor(Color(0xFF8D5524), "بني"),
    PaletteColor(Color(0xFFFFCC99), "خوخي"),
    PaletteColor(Color(0xFF263238), "أسود")
)

data class BrushSize(val width: Float, val label: String, val dot: Dp)

/** Stroke widths in page pixels; the dots are how a child tells them apart. */
val BRUSH_SIZES = listOf(
    BrushSize(8f, "صغير", 8.dp),
    BrushSize(16f, "وسط", 16.dp),
    BrushSize(28f, "كبير", 26.dp)
)

@Composable
fun ColorTray(
    selected: Color,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PALETTE.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { entry ->
                    val c = entry.color
                    val isSelected = selected == c
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (isSelected) 4.dp else 2.dp,
                                color = if (isSelected) Color(0xFF212121) else Color(0xFFE0E0E0),
                                shape = CircleShape
                            )
                            .semantics {
                                contentDescription = "لون ${entry.name}"
                                role = Role.Button
                            }
                            .clickable(enabled = enabled) { onSelect(c) }
                    )
                }
            }
        }
    }
}

@Composable
fun ToolPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val background = if (selected) Color(0xFFFFE0B2) else Color(0xFFF1F3F4)
    val ring = if (selected) Color(0xFFEF6C00) else Color(0xFFDADCE0)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .border(if (selected) 2.dp else 1.dp, ring, RoundedCornerShape(26.dp))
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = Color(0xFF37474F))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF263238))
    }
}

@Composable
fun SizePicker(
    selected: Float,
    onSelect: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BRUSH_SIZES.forEach { size ->
            val isSelected = selected == size.width
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) Color(0xFFE3F2FD) else Color(0xFFF1F3F4))
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) Color(0xFF1565C0) else Color(0xFFDADCE0),
                        CircleShape
                    )
                    .semantics {
                        contentDescription = "حجم ${size.label}"
                        role = Role.Button
                    }
                    .clickable(enabled = enabled) { onSelect(size.width) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(size.dot)
                        .clip(CircleShape)
                        .background(Color(0xFF37474F))
                )
            }
        }
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFFF1F3F4))
                .border(1.dp, Color(0xFFDADCE0), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = Color(0xFF37474F))
        }
    }
}

@Composable
fun TopIconAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(20.dp))
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = Color(0xFF37474F))
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF37474F))
    }
}

@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFFF1F3F4))
            .border(1.dp, Color(0xFFDADCE0), RoundedCornerShape(24.dp))
            .semantics {
                contentDescription = label
                role = Role.Button
            }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF37474F))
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
