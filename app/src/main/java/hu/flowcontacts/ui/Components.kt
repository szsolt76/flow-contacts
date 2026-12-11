package hu.flowcontacts.ui

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.staticCompositionLocalOf
import hu.flowcontacts.data.AvatarStyle
import hu.flowcontacts.ui.theme.OneUi

/** Kör alakú avatar: névjegykép, ha van; különben kezdőbetű vagy ember ikon. */
@Composable
fun Avatar(name: String?, key: String, size: Dp = 44.dp, photoUri: String? = null, shape: Shape = CircleShape) {
    // 3D: domború, lebegő ikon (a teljes képernyős hívásképeknél nem)
    val raised = LocalDepth.current && size <= 140.dp
    Box(
        modifier = Modifier
            .size(size)
            .then(if (raised) Modifier.depthShadow(size * 0.4f, blur = 8.dp, offsetY = 4.dp, inset = 3.dp) else Modifier)
            .clip(shape)
            .background(OneUi.avatarColor(key))
            .then(if (raised) Modifier.convexLight(4.5f) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        val def = LocalAvatarDefault.current
        when {
            photoUri != null -> Unit
            def.style == AvatarStyle.CUSTOM && def.path != null -> {
                AsyncImage(
                    model = java.io.File(def.path),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
            def.style == AvatarStyle.ICON -> AvatarFallback(null, size)
            else -> AvatarFallback(name, size)
        }
        if (photoUri != null) {
            AvatarFallback(name, size)
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun AvatarFallback(name: String?, size: Dp) {
    run {
        val initial = name?.trim()?.firstOrNull { it.isLetter() }?.uppercaseChar()
        if (initial != null) {
            Text(
                initial.toString(),
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            Icon(Icons.Filled.Person, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/**
 * One UI csoportosított kártya: az egymás után következő sorok egy közös,
 * lekerekített kártyát alkotnak (csak az első/utolsó sor sarka kerek).
 */
@Composable
fun Modifier.groupedCard(index: Int, count: Int): Modifier {
    // 3D: minden sor önálló, kiemelt mező (nincs elválasztó vonal)
    if (LocalDepth.current) {
        return this
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .raisedField(20.dp)
    }
    val r = OneUi.CardRadius
    val shape = RoundedCornerShape(
        topStart = if (index == 0) r else 0.dp,
        topEnd = if (index == 0) r else 0.dp,
        bottomStart = if (index == count - 1) r else 0.dp,
        bottomEnd = if (index == count - 1) r else 0.dp,
    )
    // közös téma: áttetsző sorok, a téma háttere átlátszik
    val spec = LocalThemeSpec.current
    if (spec != null && !spec.dynamic) {
        return this
            .padding(horizontal = 12.dp)
            .clip(shape)
            .background(spec.surface.copy(alpha = spec.surface.alpha * 0.6f))
    }
    return this
        .padding(horizontal = 12.dp)
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface)
}

/** One UI nagy címsor a lista tetején (a képernyő felső harmada). */
@Composable
fun LargeTitle(title: String, subtitle: String? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .height(160.dp)
            .padding(horizontal = 28.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom,
    ) {
        Text(title, fontSize = 34.sp, color = MaterialTheme.colorScheme.onBackground)
        if (subtitle != null) {
            Text(subtitle, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
fun SectionLabel(text: String) {
    Row(Modifier.padding(start = 28.dp, top = 18.dp, bottom = 8.dp)) {
        Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
fun RowDivider() {
    if (LocalDepth.current) return
    val spec = LocalThemeSpec.current
    // neon témák (Penge, Karbon neon): fénylő elválasztó vonal
    val neon = spec != null && (spec.keyDeco == KeyDeco.RAZR || spec.keyDeco == KeyDeco.NEON_BOX)
    Box(
        Modifier
            .padding(start = 76.dp, end = 20.dp)
            .fillMaxWidth()
            .height(if (neon) 1.2.dp else 0.7.dp)
            .background(if (neon) spec!!.keyLine.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outlineVariant)
    )
}

/** Ennyi hely kell alul a lebegő navigációs sáv miatt (a listák ezzel tolják meg az alsó paddingot). */
val LocalNavOverlay = staticCompositionLocalOf { 0.dp }

/** Kép nélküli névjegyek alapértelmezett megjelenése (beállításból). */
data class AvatarDefault(val style: AvatarStyle = AvatarStyle.INITIAL, val path: String? = null)

val LocalAvatarDefault = staticCompositionLocalOf { AvatarDefault() }
