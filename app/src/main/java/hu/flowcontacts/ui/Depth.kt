package hu.flowcontacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** Térhatású (3D) megjelenés: lebegő, árnyékolt mezők és domború ikonok (a zs-profil mintájára). */
val LocalDepth = staticCompositionLocalOf { false }

/** A kedvencek (gyorshívó) ikonjainak formája. */
enum class IconShape(val label: String) {
    CIRCLE("Kör"),
    SQUIRCLE("Squircle (One UI)"),
    ROUNDED("Lekerekített négyzet"),
    SQUARE("Négyzet"),
    DROP("Csepp"),
    HEXAGON("Hatszög"),
}

val LocalIconShape = staticCompositionLocalOf { IconShape.CIRCLE }

private val SquircleShape = GenericShape { size, _ ->
    val n = 4.0
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0..96) {
        val t = 2 * Math.PI * i / 96
        val c = cos(t)
        val s = sin(t)
        val x = cx + cx * (abs(c).pow(2 / n) * sign(c)).toFloat()
        val y = cy + cy * (abs(s).pow(2 / n) * sign(s)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private val HexagonShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0 until 6) {
        val a = Math.toRadians(-90.0 + 60.0 * i)
        val x = cx + cx * cos(a).toFloat()
        val y = cy + cy * sin(a).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun IconShape.toShape(): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> SquircleShape
    IconShape.ROUNDED -> RoundedCornerShape(22)
    IconShape.SQUARE -> RoundedCornerShape(8)
    IconShape.DROP -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 50)
    IconShape.HEXAGON -> HexagonShape
}

/**
 * Lágy, lefelé eső „lebegő” árnyék. Kézzel rajzolt, elmosott lekerekített téglalap:
 * a rendszer-árnyékkal ellentétben világos és sötét háttéren is jól látszik.
 */
@Composable
fun Modifier.depthShadow(
    cornerRadius: Dp,
    blur: Dp = 22.dp,
    offsetY: Dp = 10.dp,
    inset: Dp = 6.dp,
    tint: Color? = null,
): Modifier {
    val dark = isDarkSurface()
    val color = tint?.copy(alpha = if (dark) 0.55f else 0.40f)
        ?: if (dark) Color.Black.copy(alpha = 0.80f) else Color(0xFF1E2850).copy(alpha = 0.24f)
    return this.drawBehind {
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            maskFilter = android.graphics.BlurMaskFilter(blur.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        val r = cornerRadius.toPx()
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRoundRect(
                inset.toPx(), offsetY.toPx(), size.width - inset.toPx(), size.height + offsetY.toPx() * 0.6f,
                r, r, paint,
            )
        }
    }
}

/** Domború fény a tartalom fölött: felül világosabb, alul kicsit sötétebb. */
@Composable
fun Modifier.convexLight(strength: Float = 1f): Modifier {
    val dark = isDarkSurface()
    val top = (if (dark) 0.07f else 0.06f) * strength
    val brush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = top),
        0.6f to Color.Transparent,
        1f to Color.Black.copy(alpha = 0.04f * strength),
    )
    return this.drawWithContent {
        drawContent()
        drawRect(brush)
    }
}

/**
 * Önálló, kiemelt mező (3D lista sora, beállítás-kártya): árnyék + felületszín + domború fény,
 * sötét témában halvány világos perem felül.
 */
@Composable
fun Modifier.raisedField(radius: Dp = 20.dp, shape: Shape = RoundedCornerShape(radius)): Modifier {
    val dark = isDarkSurface()
    val base = this
        .depthShadow(radius, blur = 16.dp, offsetY = 7.dp, inset = 6.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
        .convexLight()
    return if (dark) base.border(
        0.8.dp,
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)),
        shape,
    ) else base
}

/** 3D-ben lebegő árnyék (opcionálisan színes) egy elem alá – gombokhoz, buborékokhoz; egyébként semmi. */
@Composable
fun Modifier.raised(radius: Dp, color: Color? = null, blur: Dp = 10.dp, offsetY: Dp = 4.dp): Modifier =
    if (LocalDepth.current) this.depthShadow(radius, blur = blur, offsetY = offsetY, inset = 3.dp, tint = color) else this

/** 3D-ben domború fény a tartalom fölött; egyébként semmi. */
@Composable
fun Modifier.convexIfDepth(strength: Float = 1f): Modifier =
    if (LocalDepth.current) this.convexLight(strength) else this

/** Kártya: 3D-ben kiemelt, lebegő mező; egyébként sima, lekerekített felület. */
@Composable
fun Modifier.surfaceCard(radius: Dp = 26.dp): Modifier =
    if (LocalDepth.current) this.raisedField(radius)
    else this.clip(RoundedCornerShape(radius)).background(MaterialTheme.colorScheme.surface)

/**
 * Kerek műveletgomb (Hívás / Üzenet / Kedvenc / Adatok): 3D-ben tömör színes, domború kör
 * színes árnyékkal és fehér ikonnal; egyébként halvány színes kör színes ikonnal.
 */
@Composable
fun ActionCircle(
    icon: ImageVector,
    description: String?,
    color: Color,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    enabled: Boolean = true,
) {
    val alpha = if (enabled) 1f else 0.35f
    val depth = LocalDepth.current
    Box(
        Modifier
            .size(size)
            .then(if (depth && enabled) Modifier.depthShadow(size / 2, blur = 10.dp, offsetY = 4.dp, inset = 3.dp, tint = color) else Modifier)
            .clip(CircleShape)
            .background(if (depth) color.copy(alpha = alpha) else color.copy(alpha = 0.14f * alpha))
            .then(if (depth) Modifier.convexLight(4f) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (depth) Color.White.copy(alpha = if (enabled) 1f else 0.7f) else color.copy(alpha = alpha),
            modifier = Modifier.size(iconSize))
    }
}

/** Keresőmező: 3D-ben önálló, kiemelt, domború mező (a TextField konténere ilyenkor átlátszó). */
@Composable
fun Modifier.searchField3d(): Modifier = if (LocalDepth.current) this.raisedField(26.dp) else this

/** A keresőmező konténerszíne: 3D-ben átlátszó (a kiemelt mező adja a felületet). */
@Composable
fun searchContainer(default: Color): Color = if (LocalDepth.current) Color.Transparent else default
