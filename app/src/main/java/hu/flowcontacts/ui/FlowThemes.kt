package hu.flowcontacts.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as ACanvas
import android.graphics.Paint as APaint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// =====================================================================================
//  Közös témák (FlowPhone, FlowContacts, FlowMessage)
// =====================================================================================

/** A háttér rajzolata. */
enum class BgArt { NONE, CARBON, LEATHER, METAL, TITAN, NIGHT, PASTEL, KOI, LEMON }

/** A tárcsázó billentyűinek díszítése. */
enum class KeyDeco { NONE, NEON_BOX, STITCH, CHROME, GRID_LINES, SOFT, LILY, LEMON, PILL, RAZR }

/**
 * Egy téma teljes leírása. A színek a felületekre (háttér, kártyák, szöveg), a [keyDeco] a tárcsázó
 * gombjaira, a [navStyle] az alsó sávra (az appok NavStyle nevei), a buborék-/hívásszínek a
 * FlowMessage-re és a hívásképernyőre vonatkoznak.
 */
data class ThemeSpec(
    val dark: Boolean,
    val accent: Color,
    val bg: Color,
    val bg2: Color,
    val art: BgArt,
    val surface: Color,
    val surfaceVariant: Color,
    val text: Color,
    val subText: Color,
    val outline: Color,
    val navBg: Color,
    val navStyle: String,
    val keyDeco: KeyDeco,
    val keyText: Color,
    val keyLetters: Color,
    val keyFill: Color = Color.Transparent,
    val keyLine: Color = Color.Transparent,
    val lettersSide: Boolean = false,
    val glowText: Boolean = false,
    /** A számlap mögötti fémrács-panel. */
    val meshPad: Boolean = false,
    val answer: Color = Color(0xFF21B45B),
    val end: Color = Color(0xFFE53935),
    val bubbleOut: Color,
    val bubbleOut2: Color = bubbleOut,
    val bubbleIn: Color,
    /** A FlowMessage buborékformájának neve (BubbleShape). */
    val bubbleShape: String = "ROUNDED",
    /** A hívásképernyő gombformája (ActionShape) és kinézete (ActionLook). */
    val actionShape: String = "CIRCLE",
    val actionLook: String = "SOLID",
    /** Pixel: a színek a háttérképből (Material You). */
    val dynamic: Boolean = false,
)

private fun c(hex: Long) = Color(hex)

enum class FlowTheme(val label: String, val desc: String) {
    CUSTOM("Egyedi", "A saját beállításaid"),
    PENGE("Penge", "Motorola RAZR stílus, neon ívek"),
    TITAN("Titán", "Éjkék, fémrács, kék fény"),
    KARBON("Karbon neon", "Szénszál, neonkék keretek"),
    BOR("Varrott bőr", "Fekete bőr, varrott gombok"),
    KROM("Króm", "Fényes fekete, ezüst keret"),
    FEMRACS("Fémrács", "Perforált fém, finom vonalak"),
    SMARAGD("Smaragd", "Grafit és smaragdzöld"),
    KEKVONAL("Kék vonal", "Letisztult sötétkék"),
    EJSZAKA("Éjszakai hegyek", "Csillagos ég, havas csúcsok"),
    PASZTELL("Pasztell", "Világos, lágy színek"),
    KOI("Koi Garden", "Tavirózsák és koi halak"),
    LIMONE("Amalfi Limone", "Citromok, krém és olíva"),
    PIXEL("Pixel", "Material You, a háttérkép színeivel");

    val spec: ThemeSpec? get() = SPECS[this]

    companion object {
        fun of(name: String?): FlowTheme = entries.firstOrNull { it.name == name } ?: CUSTOM
    }
}

private val SPECS: Map<FlowTheme, ThemeSpec> = mapOf(
    FlowTheme.PENGE to ThemeSpec(
        dark = true, accent = c(0xFF60B0FF), bg = c(0xFF26282D), bg2 = c(0xFF121316), art = BgArt.CARBON,
        surface = c(0xEE16181C), surfaceVariant = c(0xFF23262C), text = c(0xFFCDE1FA), subText = c(0xFF6E96C8), outline = c(0xFF2C3440),
        navBg = c(0xFF0C0C0E), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.RAZR, keyText = c(0xFF78C4FF), keyLetters = c(0xFF6EA6E6),
        keyLine = c(0xFF60B0FF), lettersSide = true, glowText = true, answer = c(0xFF5ADC78), end = c(0xFFE1323A),
        bubbleOut = c(0xFF1E5096), bubbleIn = c(0xFF0A0E16), bubbleShape = "SQUARE", actionShape = "PILL", actionLook = "SOLID",
    ),
    FlowTheme.TITAN to ThemeSpec(
        dark = true, accent = c(0xFF4096FF), bg = c(0xFF141A28), bg2 = c(0xFF080B12), art = BgArt.TITAN,
        surface = c(0xE61A2030), surfaceVariant = c(0xFF242C3C), text = c(0xFFE8EEF8), subText = c(0xFF828EA2), outline = c(0xFF2A3446),
        navBg = c(0xFF181C24), navStyle = "TEXT", keyDeco = KeyDeco.GRID_LINES, keyText = c(0xFFE8EEF8), keyLetters = c(0xFF828EA2),
        keyLine = c(0xFF46526A), meshPad = true, end = c(0xFFE1323C),
        bubbleOut = c(0xFF3C8CFA), bubbleOut2 = c(0xFF1E60D2), bubbleIn = c(0xFF2A3242), actionLook = "SOLID",
    ),
    FlowTheme.KARBON to ThemeSpec(
        dark = true, accent = c(0xFF6EBEFF), bg = c(0xFF1E2024), bg2 = c(0xFF101114), art = BgArt.CARBON,
        surface = c(0xE61A1D22), surfaceVariant = c(0xFF262A30), text = c(0xFFDCECFF), subText = c(0xFF6EA0D2), outline = c(0xFF28466E),
        navBg = c(0xFF101114), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.NEON_BOX, keyText = c(0xFF82C8FF), keyLetters = c(0xFF6EAAE6),
        keyLine = c(0xFF6EBEFF), lettersSide = true, answer = c(0xFF5ADC8C),
        bubbleOut = c(0xFF1E5AA0), bubbleIn = c(0xFF14181E), actionLook = "OUTLINE",
    ),
    FlowTheme.BOR to ThemeSpec(
        dark = true, accent = c(0xFFD2AA6E), bg = c(0xFF1C1A18), bg2 = c(0xFF0E0D0C), art = BgArt.LEATHER,
        surface = c(0xE0141210), surfaceVariant = c(0xFF26221E), text = c(0xFFECECEC), subText = c(0xFFA0A0A0), outline = c(0xFF3A342C),
        navBg = c(0xFF0E0D0C), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.STITCH, keyText = c(0xFFF0F0F0), keyLetters = c(0xFFC8C8C8),
        keyLine = c(0xFFC8C6BE), lettersSide = true,
        bubbleOut = c(0xFF6A4E2E), bubbleIn = c(0xFF24201C), bubbleShape = "TAIL",
    ),
    FlowTheme.KROM to ThemeSpec(
        dark = true, accent = c(0xFFBEC4CE), bg = c(0xFF060608), bg2 = c(0xFF000000), art = BgArt.NONE,
        surface = c(0xFF16161A), surfaceVariant = c(0xFF26262C), text = c(0xFFECECF0), subText = c(0xFF96969C), outline = c(0xFF2C2C30),
        navBg = c(0xFF0A0A0C), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.CHROME, keyText = c(0xFFECECF0), keyLetters = c(0xFFAAAAB0),
        lettersSide = true, bubbleOut = c(0xFF5A5E68), bubbleOut2 = c(0xFF2A2C32), bubbleIn = c(0xFF1C1C20), actionLook = "DEPTH",
    ),
    FlowTheme.FEMRACS to ThemeSpec(
        dark = true, accent = c(0xFF7AAAF0), bg = c(0xFF141A28), bg2 = c(0xFF0A0E16), art = BgArt.NONE,
        surface = c(0xFF1A2130), surfaceVariant = c(0xFF262E3E), text = c(0xFFECF0F8), subText = c(0xFF8C96A6), outline = c(0xFF32394A),
        navBg = c(0xFF1E222A), navStyle = "TEXT", keyDeco = KeyDeco.GRID_LINES, keyText = c(0xFFF0F4FA), keyLetters = c(0xFFAAB2C0),
        keyLine = c(0xFF5A6474), meshPad = true,
        bubbleOut = c(0xFF4A5A78), bubbleIn = c(0xFF222A38), actionLook = "DEPTH",
    ),
    FlowTheme.SMARAGD to ThemeSpec(
        dark = true, accent = c(0xFF28D296), bg = c(0xFF222630), bg2 = c(0xFF181A22), art = BgArt.NONE,
        surface = c(0xFF2A2F3A), surfaceVariant = c(0xFF343A46), text = c(0xFFECF0F6), subText = c(0xFF8C96A6), outline = c(0xFF363C48),
        navBg = c(0xFF1C1F27), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.NONE, keyText = c(0xFFECF0F6), keyLetters = c(0xFF8C96A6),
        answer = c(0xFF1EB482), end = c(0xFFF0465A),
        bubbleOut = c(0xFF28C88C), bubbleOut2 = c(0xFF12967A), bubbleIn = c(0xFF2E3440), bubbleShape = "PILL",
    ),
    FlowTheme.KEKVONAL to ThemeSpec(
        dark = true, accent = c(0xFF3C8CFF), bg = c(0xFF161A22), bg2 = c(0xFF0C0E14), art = BgArt.NONE,
        surface = c(0xFF1A1F29), surfaceVariant = c(0xFF242A36), text = c(0xFFECF0F8), subText = c(0xFF828CA0), outline = c(0xFF2A3A58),
        navBg = c(0xFF12151C), navStyle = "TEXT", keyDeco = KeyDeco.NONE, keyText = c(0xFFECF0F8), keyLetters = c(0xFF828CA0),
        bubbleOut = c(0xFF2C6EE0), bubbleIn = c(0xFF222836), actionLook = "OUTLINE",
    ),
    FlowTheme.EJSZAKA to ThemeSpec(
        dark = true, accent = c(0xFF60AAFF), bg = c(0xFF0E1A36), bg2 = c(0xFF0A142C), art = BgArt.NIGHT,
        surface = c(0xB80E1E40), surfaceVariant = c(0xCC1A2C54), text = c(0xFFF0F4FF), subText = c(0xFFA0B4D7), outline = c(0x5578AAFF),
        navBg = c(0xD00C1630), navStyle = "GLASS", keyDeco = KeyDeco.SOFT, keyText = c(0xFFF0F4FF), keyLetters = c(0xFFA0B4D7),
        keyFill = c(0x700E1E40), keyLine = c(0x5578AAFF),
        bubbleOut = c(0xFF286EDC), bubbleIn = c(0xCC10244C), actionLook = "GLASS",
    ),
    FlowTheme.PASZTELL to ThemeSpec(
        dark = false, accent = c(0xFFC45AAA), bg = c(0xFFFCECF2), bg2 = c(0xFFDEF0FA), art = BgArt.PASTEL,
        surface = c(0xD9FFFFFF), surfaceVariant = c(0xE6FFFFFF), text = c(0xFF282034), subText = c(0xFF786C8C), outline = c(0x33786C8C),
        navBg = c(0xE6FFFFFF), navStyle = "FLOATING", keyDeco = KeyDeco.SOFT, keyText = c(0xFF282034), keyLetters = c(0xFF786C8C),
        keyFill = c(0xB3FFFFFF), keyLine = c(0x00000000), answer = c(0xFF3CB478), end = c(0xFFE65A78),
        bubbleOut = c(0xFFCE78BE), bubbleIn = c(0xFFFFFFFF), bubbleShape = "PILL", actionShape = "SQUIRCLE",
    ),
    FlowTheme.KOI to ThemeSpec(
        dark = true, accent = c(0xFFCE5646), bg = c(0xFF123C3A), bg2 = c(0xFF082626), art = BgArt.KOI,
        surface = c(0xC8164640), surfaceVariant = c(0xD01E554C), text = c(0xFFECF6F0), subText = c(0xFFA0C8BA), outline = c(0x6678AA96),
        navBg = c(0xE60C302E), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.LILY, keyText = c(0xFFF0FAF0), keyLetters = c(0xFFD2EAD8),
        keyFill = c(0xFF468260), keyLine = c(0xFF6EAA82), answer = c(0xFF5AAA6E), end = c(0xFFCE5646),
        bubbleOut = c(0xFF468260), bubbleIn = c(0xCC164640), bubbleShape = "LEAF", actionShape = "SQUIRCLE",
    ),
    FlowTheme.LIMONE to ThemeSpec(
        dark = false, accent = c(0xFF6E8232), bg = c(0xFFFCF6DE), bg2 = c(0xFFF4ECCC), art = BgArt.LEMON,
        surface = c(0xE6FFFCEE), surfaceVariant = c(0xFFF6F0D4), text = c(0xFF3C3C22), subText = c(0xFF82805A), outline = c(0x55B4AA6E),
        navBg = c(0xF2FFFCEE), navStyle = "FLOATING", keyDeco = KeyDeco.LEMON, keyText = c(0xFF46461E), keyLetters = c(0xFF6E6C3C),
        keyFill = c(0xFFF4D650), answer = c(0xFF6E8232), end = c(0xFFD2643C),
        bubbleOut = c(0xFF8CA03C), bubbleIn = c(0xFFFFF6C8), bubbleShape = "ROUNDED", actionShape = "SQUIRCLE",
    ),
    FlowTheme.PIXEL to ThemeSpec(
        dark = false, accent = c(0xFF65558F), bg = c(0xFFFEF7FF), bg2 = c(0xFFFEF7FF), art = BgArt.NONE,
        surface = c(0xFFF3EDF7), surfaceVariant = c(0xFFECE6F0), text = c(0xFF1D1B20), subText = c(0xFF49454F), outline = c(0xFFCAC4D0),
        navBg = c(0xFFF3EDF7), navStyle = "ICONS_AND_TEXT", keyDeco = KeyDeco.PILL, keyText = c(0xFF1D1B20), keyLetters = c(0xFF49454F),
        keyFill = c(0xFFECE6F0), answer = c(0xFF2E7D32), end = c(0xFFBA1A1A),
        bubbleOut = c(0xFF65558F), bubbleIn = c(0xFFECE6F0), bubbleShape = "PILL", actionShape = "PILL", dynamic = true,
    ),
)

/** Az aktuális téma (null = Egyedi). */
val LocalThemeSpec = staticCompositionLocalOf<ThemeSpec?> { null }

// -------------------------------------------------------------------------------------
//  Szinkron a három app között: a témaváltás a másik kettőben is megtörténik
// -------------------------------------------------------------------------------------

object ThemeSync {
    const val ACTION = "hu.flow.action.THEME_CHANGED"
    const val EXTRA = "theme"
    val PACKAGES = listOf("hu.zsphone.dialer", "hu.zsmessage", "hu.flowcontacts")

    fun broadcast(context: Context, theme: FlowTheme) {
        PACKAGES.filter { it != context.packageName }.forEach { pkg ->
            runCatching {
                context.sendBroadcast(Intent(ACTION).setPackage(pkg).putExtra(EXTRA, theme.name).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES))
            }
        }
    }
}

// -------------------------------------------------------------------------------------
//  Textúrák (egyszer generált, ismétlődő csempék)
// -------------------------------------------------------------------------------------

private object Textures {
    val carbon: ImageBitmap by lazy {
        val cell = 14; val n = cell * 2
        val px = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) {
            val cx = (x / cell + y / cell) % 2
            val fx = (x % cell) / cell.toFloat(); val fy = (y % cell) / cell.toFloat()
            val s = if (cx == 0) 0.5f + 0.5f * sin(fx * PI.toFloat()) else 0.5f + 0.5f * sin(fy * PI.toFloat())
            val v = (20 + 30 * s).toInt()
            px[y * n + x] = (0xFF shl 24) or (v shl 16) or ((v * 1.03f).toInt().coerceAtMost(255) shl 8) or (v * 1.1f).toInt().coerceAtMost(255)
        }
        Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    val leather: ImageBitmap by lazy {
        val n = 192; val r = Random(1)
        var f = FloatArray(n * n) { r.nextFloat() }
        repeat(3) { // simítás
            val g = FloatArray(n * n)
            for (y in 0 until n) for (x in 0 until n) {
                var s = 0f
                for (dy in -1..1) for (dx in -1..1) s += f[((y + dy + n) % n) * n + (x + dx + n) % n]
                g[y * n + x] = s / 9f
            }
            f = g
        }
        val px = IntArray(n * n)
        for (y in 0 until n) for (x in 0 until n) {
            val e = f[y * n + x] - f[((y + 1) % n) * n + (x + 1) % n]
            val v = (28 + 260 * e + 30 * (f[y * n + x] - 0.5f)).toInt().coerceIn(6, 70)
            px[y * n + x] = (0xFF shl 24) or (v shl 16) or ((v * 0.97f).toInt() shl 8) or (v * 0.94f).toInt()
        }
        Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    val brushed: ImageBitmap by lazy {
        val w = 256; val h = 128; val r = Random(3)
        val rows = FloatArray(h) { r.nextFloat() }
        val px = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            val v = (46 + 22 * rows[y] + 8 * r.nextFloat()).toInt()
            px[y * w + x] = (0xFF shl 24) or (v shl 16) or ((v + 4) shl 8) or (v + 12)
        }
        Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }

    /** Perforált lemez: átlátszó csempe sötét lyukakkal (eltolt sorokkal). */
    val holes: ImageBitmap by lazy {
        val s = 16
        val b = Bitmap.createBitmap(s, s * 2, Bitmap.Config.ARGB_8888)
        val cv = ACanvas(b); val p = APaint(APaint.ANTI_ALIAS_FLAG).apply { color = 0xFF0C0E12.toInt() }
        val hl = APaint(APaint.ANTI_ALIAS_FLAG).apply { color = 0x33FFFFFF }
        cv.drawCircle(s / 2f, s / 2f + 0.8f, s * 0.29f, hl); cv.drawCircle(s / 2f, s / 2f, s * 0.29f, p)
        cv.drawCircle(0f, s * 1.5f + 0.8f, s * 0.29f, hl); cv.drawCircle(0f, s * 1.5f, s * 0.29f, p)
        cv.drawCircle(s.toFloat(), s * 1.5f + 0.8f, s * 0.29f, hl); cv.drawCircle(s.toFloat(), s * 1.5f, s * 0.29f, p)
        b.asImageBitmap()
    }

    fun brush(img: ImageBitmap) = ShaderBrush(ImageShader(img, TileMode.Repeated, TileMode.Repeated))
}

// -------------------------------------------------------------------------------------
//  Háttér
// -------------------------------------------------------------------------------------

/** A képernyők háttere: a téma rajzolata, vagy (Egyedi) a sima háttérszín. */
@Composable
fun Modifier.themedBackground(): Modifier {
    val spec = LocalThemeSpec.current ?: return this.background(MaterialTheme.colorScheme.background)
    if (spec.dynamic) return this.background(MaterialTheme.colorScheme.background)
    return this.themeArt(spec)
}

/** Az alsó sáv háttere (téma: saját sávszín). */
@Composable
fun Modifier.themedNavBackground(): Modifier {
    val spec = LocalThemeSpec.current
    return if (spec == null || spec.dynamic) this.background(MaterialTheme.colorScheme.background) else this.background(spec.navBg)
}

fun Modifier.themeArt(spec: ThemeSpec): Modifier = this.drawBehind { drawThemeArt(spec) }

fun DrawScope.drawThemeArt(spec: ThemeSpec) {
    drawRect(Brush.verticalGradient(listOf(spec.bg, spec.bg2)))
    when (spec.art) {
        BgArt.NONE -> Unit
        BgArt.CARBON -> {
            drawRect(Textures.brush(Textures.carbon))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.04f), Color.Black.copy(alpha = 0.35f))))
        }
        BgArt.LEATHER -> {
            drawRect(Textures.brush(Textures.leather))
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), center = center, radius = size.maxDimension * 0.75f))
        }
        BgArt.METAL -> drawRect(Textures.brush(Textures.brushed))
        BgArt.TITAN -> drawTitan()
        BgArt.NIGHT -> drawNight()
        BgArt.PASTEL -> drawPastel()
        BgArt.KOI -> drawKoi()
        BgArt.LEMON -> drawLemon()
    }
}

private fun DrawScope.streak(x0: Float, wd: Float, color: Color) {
    val w = size.width; val h = size.height
    val p = Path().apply {
        moveTo(w * x0, 0f); lineTo(w * (x0 + wd), 0f); lineTo(w * (x0 + wd - 0.55f), h); lineTo(w * (x0 - 0.55f), h); close()
    }
    drawPath(p, Brush.horizontalGradient(listOf(Color.Transparent, color, Color.Transparent), startX = w * (x0 - 0.3f), endX = w * (x0 + wd - 0.2f)))
}

private fun DrawScope.drawTitan() {
    streak(0.55f, 0.2f, Color(0x2E4A78B4)); streak(0.82f, 0.12f, Color(0x224A78B4)); streak(0.12f, 0.16f, Color(0x184A78B4))
}

private fun DrawScope.drawNight() {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(0f to Color(0xFF081028), 0.45f to Color(0xFF1A3668), 0.7f to Color(0xFF264A82), 1f to Color(0xFF0A142C)))
    val r = Random(7)
    repeat(110) {
        val x = r.nextFloat() * w; val y = r.nextFloat() * h * 0.5f
        drawCircle(Color.White.copy(alpha = 0.4f + r.nextFloat() * 0.6f), radius = (0.6f + r.nextFloat() * 1.4f) * density, center = Offset(x, y))
    }
    fun range(pts: List<Pair<Float, Float>>, col: Color) {
        val p = Path().apply { moveTo(0f, h); pts.forEach { (x, y) -> lineTo(w * x, h * y) }; lineTo(w, h); close() }
        drawPath(p, col)
    }
    range(listOf(0f to .62f, .12f to .52f, .25f to .58f, .42f to .44f, .58f to .56f, .74f to .47f, .9f to .55f, 1f to .5f), Color(0xFF2C4C80))
    listOf(.42f to .44f, .74f to .47f).forEach { (x, y) ->
        val p = Path().apply {
            moveTo(w * x, h * y); lineTo(w * (x + .045f), h * (y + .035f)); lineTo(w * (x + .015f), h * (y + .03f))
            lineTo(w * (x - .01f), h * (y + .04f)); lineTo(w * (x - .05f), h * (y + .035f)); close()
        }
        drawPath(p, Color(0xFF96B4DC))
    }
    range(listOf(0f to .74f, .18f to .64f, .36f to .72f, .55f to .63f, .78f to .73f, 1f to .66f), Color(0xFF162A50))
    range(listOf(0f to .86f, .3f to .78f, .6f to .86f, .85f to .8f, 1f to .84f), Color(0xFF0A162E))
}

private fun DrawScope.blob(x: Float, y: Float, r: Float, col: Color) {
    val cc = Offset(size.width * x, size.height * y)
    drawCircle(Brush.radialGradient(listOf(col, col.copy(alpha = 0f)), center = cc, radius = size.width * r), radius = size.width * r, center = cc)
}

private fun DrawScope.drawPastel() {
    blob(.15f, .2f, .6f, Color(0xFFFFD2E1)); blob(.85f, .45f, .65f, Color(0xFFD2DCFF)); blob(.3f, .85f, .6f, Color(0xFFCDF0EB))
}

private fun DrawScope.koi(cx: Float, cy: Float, len: Float, deg: Float) {
    rotate(deg, Offset(cx, cy)) {
        val body = Path().apply { addOval(androidx.compose.ui.geometry.Rect(cx - len, cy - len * 0.32f, cx + len, cy + len * 0.32f)) }
        drawPath(body, Color(0xFFF07A3C))
        val tail = Path().apply {
            moveTo(cx - len * 0.9f, cy); lineTo(cx - len * 1.5f, cy + len * 0.35f); lineTo(cx - len * 1.35f, cy); lineTo(cx - len * 1.5f, cy - len * 0.35f); close()
        }
        drawPath(tail, Color(0xFFF07A3C))
        drawOval(Color(0xFFFAF6F0), Offset(cx + len * 0.05f, cy - len * 0.12f), Size(len * 0.32f, len * 0.24f))
    }
}

private fun DrawScope.drawKoi() {
    val w = size.width; val h = size.height; val r = Random(4)
    repeat(14) {
        val x = r.nextFloat() * w; val y = r.nextFloat() * h; val rr = w * (0.05f + r.nextFloat() * 0.09f)
        drawOval(Color(0xFF2A6E64).copy(alpha = 0.7f), Offset(x - rr, y - rr * 0.45f), Size(rr * 2, rr * 0.9f), style = Stroke(1.2f * density))
    }
    // tavirózsa-levelek a háttérben
    listOf(Triple(.12f, .72f, .13f), Triple(.88f, .3f, .11f), Triple(.7f, .92f, .1f)).forEach { (x, y, s) ->
        drawArc(Color(0xFF2E6A50).copy(alpha = 0.8f), startAngle = 300f, sweepAngle = 320f, useCenter = true,
            topLeft = Offset(w * x - w * s, h * y - w * s), size = Size(w * s * 2, w * s * 2))
    }
    koi(w * .78f, h * .16f, w * .07f, 200f); koi(w * .18f, h * .42f, w * .055f, 30f); koi(w * .84f, h * .66f, w * .062f, 150f)
}

private fun DrawScope.drawLemon() {
    val w = size.width; val h = size.height; val r = Random(5)
    repeat(10) {
        val x = r.nextFloat() * w; val y = r.nextFloat() * h; val s = w * (0.035f + r.nextFloat() * 0.03f); val a = r.nextFloat() * 360f
        rotate(a, Offset(x, y)) { drawOval(Color(0xFFD6DEAA), Offset(x - s * 2, y - s * 0.6f), Size(s * 4, s * 1.2f)) }
    }
    listOf(Triple(.85f, .12f, .07f), Triple(.1f, .55f, .06f), Triple(.8f, .82f, .065f)).forEach { (x, y, s) ->
        val cc = Offset(w * x, h * y); val rad = w * s
        drawCircle(Color(0xFFF4D650).copy(alpha = 0.55f), rad, cc)
        drawCircle(Color(0xFFFFF4C0).copy(alpha = 0.6f), rad * 0.78f, cc)
        for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4
            drawLine(Color(0xFFF4D650).copy(alpha = 0.6f), cc, Offset(cc.x + rad * 0.78f * cos(a), cc.y + rad * 0.78f * sin(a)), 1.2f * density)
        }
    }
}

/** A számlap mögötti perforált fémpanel (Titán, Fémrács) – felül fénylő éllel. */
fun Modifier.meshPanel(spec: ThemeSpec): Modifier = this.drawBehind {
    drawRect(Textures.brush(Textures.brushed))
    drawRect(Textures.brush(Textures.holes))
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)), center = Offset(size.width / 2, size.height * 0.45f), radius = size.maxDimension * 0.7f))
    drawLine(spec.accent.copy(alpha = 0.7f), Offset(0f, 0f), Offset(size.width, 0f), 1.2f * density)
    drawLine(Color.White.copy(alpha = 0.18f), Offset(0f, 1.6f * density), Offset(size.width, 1.6f * density), 0.8f * density)
}

// -------------------------------------------------------------------------------------
//  Billentyűk
// -------------------------------------------------------------------------------------

/** Egy tárcsázó-billentyű díszítése a téma szerint ([row], [col]: a helye a 4×3-as rácsban). */
fun Modifier.keyDecoration(spec: ThemeSpec, row: Int, col: Int): Modifier = this.drawBehind {
    val d = density
    when (spec.keyDeco) {
        KeyDeco.NONE, KeyDeco.RAZR -> Unit
        KeyDeco.NEON_BOX -> {
            val inset = 3 * d; val cr = CornerRadius(16 * d)
            for (k in 3 downTo 1) {
                drawRoundRect(spec.keyLine.copy(alpha = 0.10f * k), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), cr, style = Stroke((1.6f + k * 2.5f) * d))
            }
            drawRoundRect(spec.keyLine, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), cr, style = Stroke(1.6f * d))
        }
        KeyDeco.STITCH -> {
            val inset = 5 * d
            drawRect(Color.Black.copy(alpha = 0.18f), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset))
            drawRect(spec.keyLine, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                style = Stroke(1.1f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * d, 3.5f * d), 0f)))
        }
        KeyDeco.CHROME -> {
            val inset = 2 * d; val cr = CornerRadius(9 * d)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFDCDEE4), Color(0xFF46484E))), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), cr)
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3C3E44), Color(0xFF08080A))), Offset(inset + 3 * d, inset + 3 * d), Size(size.width - 2 * inset - 6 * d, size.height - 2 * inset - 6 * d), CornerRadius(7 * d))
            drawRoundRect(Color.White.copy(alpha = 0.13f), Offset(inset + 5 * d, inset + 5 * d), Size(size.width - 2 * inset - 10 * d, (size.height - 2 * inset) * 0.42f), CornerRadius(6 * d))
        }
        KeyDeco.GRID_LINES -> {
            val lc = spec.keyLine.copy(alpha = 0.8f)
            if (col < 2) drawLine(lc, Offset(size.width, 12 * d), Offset(size.width, size.height - 12 * d), 0.8f * d)
            if (row < 3) drawLine(lc, Offset(12 * d, size.height), Offset(size.width - 12 * d, size.height), 0.8f * d)
        }
        KeyDeco.SOFT -> {
            val r = minOf(size.width, size.height) * 0.44f
            drawCircle(spec.keyFill, r, center)
            if (spec.keyLine.alpha > 0f) drawCircle(spec.keyLine, r, center, style = Stroke(1 * d))
        }
        KeyDeco.PILL -> {
            val wd = size.width * 0.86f; val ht = size.height * 0.78f
            drawRoundRect(spec.keyFill, Offset((size.width - wd) / 2, (size.height - ht) / 2), Size(wd, ht), CornerRadius(ht / 2))
        }
        KeyDeco.LILY -> {
            val r = minOf(size.width, size.height) * 0.46f
            drawArc(spec.keyFill, 300f, 320f, true, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r))
            for (k in 0 until 7) {
                val a = Math.toRadians((330 + k * 40).toDouble()).toFloat()
                drawLine(spec.keyLine.copy(alpha = 0.7f), center, Offset(center.x + r * 0.85f * cos(a), center.y + r * 0.85f * sin(a)), 0.8f * d)
            }
        }
        KeyDeco.LEMON -> {
            val rx = minOf(size.width * 0.46f, size.height * 0.6f); val ry = rx * 0.74f
            val p = Path()
            for (i in 0..60) {
                val t = i / 60f * 2 * PI.toFloat()
                var x = cos(t); val y = sin(t) * ry
                x *= 1f + 0.16f * Math.pow(abs(cos(t)).toDouble(), 8.0).toFloat()
                val px = center.x + rx * x; val py = center.y + y
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close(); drawPath(p, spec.keyFill)
            drawPath(p, Color.White.copy(alpha = 0.25f), style = Stroke(1 * d))
        }
    }
}

/** Lenyomáskor a gomb mérete (0 = elengedve … 1 = lenyomva): a levél/citrom rugózik, a króm benyomódik. */
fun ThemeSpec.pressScale(p: Float): Float = when (keyDeco) {
    KeyDeco.LILY, KeyDeco.LEMON -> 1f - 0.12f * p
    KeyDeco.PILL, KeyDeco.SOFT -> 1f - 0.07f * p
    KeyDeco.CHROME, KeyDeco.STITCH -> 1f - 0.04f * p
    else -> 1f - 0.02f * p
}

/** A levél/citrom gombok rugalmasabban (pattogósabban) mozognak. */
val ThemeSpec.bouncyPress: Boolean get() = keyDeco == KeyDeco.LILY || keyDeco == KeyDeco.LEMON

/**
 * Lenyomás-effekt a díszítés fölött (a szöveg alatt): neon felizzás, fényfolt, benyomódás, kivilágosodás.
 * A modifier-láncban a [keyDecoration] után kell állnia.
 */
fun Modifier.keyPressFx(spec: ThemeSpec, p: Float): Modifier = this.drawBehind {
    if (p <= 0.01f) return@drawBehind
    val d = density
    when (spec.keyDeco) {
        KeyDeco.NEON_BOX -> {
            val inset = 3 * d; val cr = CornerRadius(16 * d)
            drawRoundRect(spec.keyLine.copy(alpha = 0.16f * p), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), cr)
            for (k in 1..3) drawRoundRect(spec.keyLine.copy(alpha = 0.22f * p), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), cr, style = Stroke((2f + k * 3f) * d))
        }
        KeyDeco.RAZR, KeyDeco.GRID_LINES, KeyDeco.NONE -> {
            val r = minOf(size.width, size.height) * 0.62f
            drawCircle(Brush.radialGradient(listOf(spec.accent.copy(alpha = 0.42f * p), spec.accent.copy(alpha = 0f)), center = center, radius = r), r, center)
        }
        KeyDeco.CHROME -> {
            val inset = 5 * d
            drawRoundRect(Color.Black.copy(alpha = 0.4f * p), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(7 * d))
            drawRoundRect(spec.accent.copy(alpha = 0.5f * p), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(7 * d), style = Stroke(1.2f * d))
        }
        KeyDeco.STITCH -> {
            val inset = 5 * d
            drawRect(Color.Black.copy(alpha = 0.35f * p), Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset))
        }
        KeyDeco.SOFT, KeyDeco.LILY, KeyDeco.LEMON -> {
            drawCircle(Color.White.copy(alpha = 0.22f * p), minOf(size.width, size.height) * 0.44f, center)
        }
        KeyDeco.PILL -> {
            val wd = size.width * 0.86f; val ht = size.height * 0.78f
            drawRoundRect(spec.accent.copy(alpha = 0.22f * p), Offset((size.width - wd) / 2, (size.height - ht) / 2), Size(wd, ht), CornerRadius(ht / 2))
        }
    }
}

/** RAZR-szerű ívelt neonvonalak a teljes számlapon (4 sor, 3 oszlop). */
fun Modifier.razrLines(spec: ThemeSpec, rows: Int = 4): Modifier = this.drawBehind {
    val d = density; val w = size.width; val rowH = size.height / rows.toFloat(); val dip = 10 * d
    fun smooth(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3 - 2 * x) }
    fun bump(xn: Float) = smooth((xn - 0.22f) / 0.14f) * (1 - smooth((xn - 0.64f) / 0.14f))
    fun yl(i: Int, x: Float) = i * rowH + dip * bump(x / w)
    val paths = ArrayList<Path>()
    for (i in 0 until rows) {
        paths += Path().apply { moveTo(0f, yl(i, 0f) + 2 * d); var x = 0f; while (x <= w) { lineTo(x, yl(i, x) + 2 * d); x += 3 * d } }
    }
    for (i in 0 until rows) for (cc in listOf(0.335f, 0.665f)) {
        val xa = w * cc; val top = yl(i, xa) + 9 * d; val bot = if (i < rows - 1) yl(i + 1, xa) - 5 * d else yl(i, xa) + rowH - 8 * d
        val sgn = if (cc < 0.5f) -1f else 1f
        paths += Path().apply {
            for (k in 0..16) {
                val t = k / 16f; val x = xa + sgn * 5 * d * sin(PI.toFloat() * t); val y = top + (bot - top) * t
                if (k == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
    }
    paths.forEach { p ->
        drawPath(p, spec.keyLine.copy(alpha = 0.14f), style = Stroke(7 * d))
        drawPath(p, spec.keyLine.copy(alpha = 0.25f), style = Stroke(3.5f * d))
        drawPath(p, spec.keyLine, style = Stroke(1.6f * d))
    }
}

/** A billentyű-szám stílusa (fénylő témáknál ragyogással). */
fun ThemeSpec.digitStyle(size: Int): TextStyle = TextStyle(
    color = keyText, fontSize = size.sp,
    fontWeight = if (lettersSide) FontWeight.Medium else FontWeight.Light,
    shadow = if (glowText) Shadow(keyText.copy(alpha = 0.8f), Offset.Zero, 18f) else null,
)

// -------------------------------------------------------------------------------------
//  Témaválasztó
// -------------------------------------------------------------------------------------

/** Kis előnézet egy témáról: háttér, néhány billentyű, a téma neve. */
@Composable
fun ThemePreviewCard(theme: FlowTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val spec = theme.spec
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
            .clickable(onClick = onClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .then(if (spec != null && !spec.dynamic) Modifier.themeArt(spec) else Modifier.background(if (spec != null) spec.bg else MaterialTheme.colorScheme.surfaceVariant)),
        ) {
            if (spec != null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .then(if (spec.meshPad) Modifier.clip(RoundedCornerShape(10.dp)).meshPanel(spec) else Modifier)
                        .then(if (spec.keyDeco == KeyDeco.RAZR) Modifier.razrLines(spec) else Modifier),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEachIndexed { r, row ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            row.forEachIndexed { cIdx, k ->
                                Box(Modifier.weight(1f).fillMaxSize().keyDecoration(spec, r, cIdx), contentAlignment = Alignment.Center) {
                                    Text(k, style = spec.digitStyle(18))
                                }
                            }
                        }
                    }
                }
            } else {
                Text("Aa", fontSize = 34.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.Center))
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
            }
        }
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(theme.label, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(theme.desc, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** Kétoszlopos témarács (a beállítások listájába sorokként illeszthető). */
@Composable
fun ThemeGridRow(themes: List<FlowTheme>, selected: FlowTheme, onSelect: (FlowTheme) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        themes.forEach { t -> ThemePreviewCard(t, t == selected, { onSelect(t) }, Modifier.weight(1f)) }
        if (themes.size == 1) Spacer(Modifier.weight(1f))
    }
}
