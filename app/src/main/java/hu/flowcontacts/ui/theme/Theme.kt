package hu.flowcontacts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.platform.LocalContext
import hu.flowcontacts.data.AccentColor
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Samsung One UI-szerű színek és formák. */
object OneUi {
    val CallGreen = Color(0xFF21B45B)
    val EndRed = Color(0xFFEF4444)
    val Missed = Color(0xFFE53935)
    val Incoming = Color(0xFF2C8CF4)
    val Outgoing = Color(0xFF21B45B)

    val CardRadius = 26.dp
    val CardShape = RoundedCornerShape(CardRadius)

    private val avatarPalette = listOf(
        Color(0xFF7CB3F2), Color(0xFF8CCB8A), Color(0xFFF2A97C), Color(0xFFC59AE8),
        Color(0xFFF28B9B), Color(0xFF6FC9C4), Color(0xFFE8C267), Color(0xFF9AA8E8),
    )

    fun avatarColor(key: String): Color =
        avatarPalette[(key.hashCode() and Int.MAX_VALUE) % avatarPalette.size]
}

private val Light = lightColorScheme(
    primary = Color(0xFF0A7CFF),
    background = Color(0xFFF6F6F6),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFEDEDED),
    onSurfaceVariant = Color(0xFF8C8C8C),
    outlineVariant = Color(0xFFE8E8E8),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF3E91FF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF171717),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF252525),
    onSurfaceVariant = Color(0xFF9A9A9A),
    outlineVariant = Color(0xFF2A2A2A),
)

/** One UI-szerű vékony betűk: minden szöveg alapból Light, a címkék (gombok) Normal. */
private val ThinTypography: Typography = Typography().let { b ->
    fun TextStyle.light() = copy(fontWeight = FontWeight.Light)
    fun TextStyle.regular() = copy(fontWeight = FontWeight.Normal)
    b.copy(
        displayLarge = b.displayLarge.light(), displayMedium = b.displayMedium.light(), displaySmall = b.displaySmall.light(),
        headlineLarge = b.headlineLarge.light(), headlineMedium = b.headlineMedium.light(), headlineSmall = b.headlineSmall.light(),
        titleLarge = b.titleLarge.light(), titleMedium = b.titleMedium.light(), titleSmall = b.titleSmall.light(),
        bodyLarge = b.bodyLarge.light(), bodyMedium = b.bodyMedium.light(), bodySmall = b.bodySmall.light(),
        labelLarge = b.labelLarge.regular(), labelMedium = b.labelMedium.regular(), labelSmall = b.labelSmall.regular(),
    )
}

@Composable
fun ZsPhoneTheme(
    dark: Boolean = isSystemInDarkTheme(),
    accent: AccentColor = AccentColor.BLUE,
    flow: hu.flowcontacts.ui.FlowTheme = hu.flowcontacts.ui.FlowTheme.CUSTOM,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val primary = when {
        accent == AccentColor.DYNAMIC && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
        else -> Color(if (dark) accent.dark else accent.light)
    }
    val spec = flow.spec
    if (spec == null) {
        val scheme = (if (dark) Dark else Light).copy(primary = primary)
        MaterialTheme(colorScheme = scheme, typography = ThinTypography, content = content)
        return
    }
    // közös téma (mindhárom appban ugyanaz)
    val scheme = if (spec.dynamic && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        (if (spec.dark) Dark else Light).copy(
            primary = spec.accent,
            background = spec.bg,
            onBackground = spec.text,
            surface = spec.surface,
            onSurface = spec.text,
            surfaceVariant = spec.surfaceVariant,
            onSurfaceVariant = spec.subText,
            outlineVariant = spec.outline,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(hu.flowcontacts.ui.LocalThemeSpec provides spec) {
        MaterialTheme(colorScheme = scheme, typography = ThinTypography, content = content)
    }
}
