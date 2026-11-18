package hu.flowcontacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** Üveg-elmosás erőssége 0–1 (beállításból). */
val LocalGlassBlur = staticCompositionLocalOf { 0.6f }

/** A lebegő üvegelemek ebből a HazeState-ből mossák el a mögöttük lévő tartalmat. */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }

@Composable
fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * „Liquid Glass”-szerű üvegfelület: elmosott háttér (ha van [LocalHazeState] és [blur]),
 * áttetsző fehéres töltés, felülről lefelé halványuló fényes perem.
 */
@Composable
fun Modifier.glass(shape: Shape, blur: Boolean = true, strength: Float = 1f): Modifier {
    val dark = isDarkSurface()
    val fill = Color.White.copy(alpha = (if (dark) 0.10f else 0.42f) * strength)
    // elmosott háttérnél erősebb, „matt” színezés, hogy a mögötte lévő szöveg ne zavarjon
    val level = LocalGlassBlur.current.coerceIn(0f, 1f)
    val blurTint = if (dark) Color(0xFF1C1C1E).copy(alpha = 0.20f + 0.50f * level)
    else Color.White.copy(alpha = 0.25f + 0.50f * level)
    val haze = LocalHazeState.current
    var m = this.clip(shape)
    m = if (blur && haze != null) {
        m.hazeEffect(
            state = haze,
            style = HazeStyle(
                backgroundColor = MaterialTheme.colorScheme.background,
                tints = listOf(HazeTint(blurTint)),
                blurRadius = (4f + 46f * level).dp,
                noiseFactor = 0f,
            ),
        )
    } else m.background(fill)
    val sheen = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.10f else 0.30f), Color.Transparent)
    )
    val rim = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (dark) 0.50f else 0.95f),
            Color.White.copy(alpha = if (dark) 0.08f else 0.30f),
        )
    )
    return m.background(sheen).border(1.dp, rim, shape)
}

/** Üvegperem önmagában (színes gombokra, pl. hívás / bontás). */
@Composable
fun Modifier.glassRim(shape: Shape): Modifier = this.border(
    1.dp,
    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.05f))),
    shape,
)
