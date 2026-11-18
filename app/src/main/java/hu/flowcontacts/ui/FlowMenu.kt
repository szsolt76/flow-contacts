package hu.flowcontacts.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MenuShape = RoundedCornerShape(24.dp)

/**
 * One UI-stílusú felugró menü (a ⋮ gombhoz): lekerekített kártya az app felületszínével,
 * vékony peremmel. [glass] = üveg stílus: áttetszőbb háttér, fényes, átmenetes perem.
 */
@Composable
fun FlowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    glass: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isDarkSurface()
    val surface = MaterialTheme.colorScheme.surface
    val container = if (glass) {
        (if (dark) Color(0xFF2A2C31) else Color.White).copy(alpha = if (dark) 0.90f else 0.93f)
    } else surface
    val border = if (glass) {
        BorderStroke(
            1.dp,
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (dark) 0.35f else 0.9f), Color.White.copy(alpha = 0.06f))
            ),
        )
    } else BorderStroke(0.7.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f))
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(min = 210.dp),
        offset = DpOffset((-8).dp, 0.dp),
        shape = MenuShape,
        containerColor = container,
        tonalElevation = 0.dp,
        shadowElevation = if (glass) 18.dp else 10.dp,
        border = border,
        content = content,
    )
}

/** A [FlowMenu] egy sora: One UI-szerű, könnyed betű, bővebb belső margó. */
@Composable
fun FlowMenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface)
        },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 24.dp),
        modifier = Modifier.height(52.dp),
    )
}
