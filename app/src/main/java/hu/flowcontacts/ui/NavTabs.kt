package hu.flowcontacts.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.NavStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/** Egy alsó fül: felirat, alap és kiválasztott ikon. */
data class NavTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/**
 * Közös alsó navigáció (szöveg / ikonok / ikon + szöveg / lebegő / üveg).
 * Ha [animate] igaz, a kijelölés rugósan átcsúszik az új fülre, a színek átúsznak,
 * az új ikon pedig egy kicsit „felpattan”; különben azonnal átugrik.
 */
@Composable
fun FlowBottomTabs(tabs: List<NavTab>, selected: Int, style: NavStyle, animate: Boolean, onSelect: (Int) -> Unit) {
    val pos by tabPosition(selected, animate)
    when (style) {
        NavStyle.GLASS -> GlassTabs(tabs, pos, selected, animate, onSelect)
        NavStyle.FLOATING -> FloatingTabs(tabs, pos, selected, animate, onSelect)
        else -> PlainTabs(tabs, pos, selected, style, animate, onSelect)
    }
}

/** A kijelölés folyamatos helye (0 … n-1); animálva rugóval követi a kiválasztott fület. */
@Composable
private fun tabPosition(selected: Int, animate: Boolean): State<Float> {
    val a = remember { Animatable(selected.toFloat()) }
    LaunchedEffect(selected, animate) {
        if (animate) a.animateTo(selected.toFloat(), spring(dampingRatio = 0.72f, stiffness = 380f))
        else a.snapTo(selected.toFloat())
    }
    return a.asState()
}

/** Mennyire „aktív” az i. fül a kijelölés aktuális helyén (0 … 1). */
private fun activeness(pos: Float, i: Int): Float = (1f - abs(pos - i)).coerceIn(0f, 1f)

/** Átmenet közben a kijelölés kissé megnyúlik, mint egy csepp. */
private fun stretch(pos: Float): Float = sin(PI.toFloat() * (pos - floor(pos)))

/** Az újonnan kiválasztott fül ikonja kicsit összehúzódik, majd rugósan visszaugrik. */
@Composable
private fun bounceScale(active: Boolean, animate: Boolean): Float {
    val s = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (first) { first = false; return@LaunchedEffect }
        if (active && animate) {
            s.snapTo(0.78f)
            s.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return s.value
}


@Composable
private fun PlainTabs(tabs: List<NavTab>, pos: Float, selected: Int, style: NavStyle, animate: Boolean, onSelect: (Int) -> Unit) {
    // témánál a kijelölt fül (ikon, felirat, csík) a téma kiemelőszínét kapja
    val on = if (LocalThemeSpec.current?.dynamic == false) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    val density = LocalDensity.current
    var rowTop by remember { mutableStateOf(0f) }
    var lineY by remember { mutableStateOf<Float?>(null) }
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(if (style == NavStyle.ICONS_AND_TEXT) 68.dp else 60.dp)
            .themedNavBackground()
            .onGloballyPositioned { rowTop = it.positionInRoot().y },
    ) {
        val itemW = maxWidth / tabs.size
        Row(
            Modifier.fillMaxWidth().height(maxHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { i, tab ->
                val f = activeness(pos, i)
                val color = lerp(off, on, f)
                val active = i == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onSelect(i) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (style != NavStyle.TEXT) {
                        val sc = bounceScale(active, animate)
                        Icon(
                            if (f > 0.5f) tab.selectedIcon else tab.icon, tab.label, tint = color,
                            modifier = Modifier
                                .size(if (style == NavStyle.ICONS) 28.dp else 24.dp)
                                .graphicsLayer { scaleX = sc; scaleY = sc },
                        )
                    }
                    if (style != NavStyle.ICONS) {
                        Text(
                            tab.label,
                            fontSize = if (style == NavStyle.TEXT) 15.sp else 12.sp,
                            fontWeight = if (f > 0.5f) FontWeight.Medium else FontWeight.Light,
                            color = color,
                        )
                    }
                    if (style == NavStyle.TEXT) {
                        Spacer(Modifier.height(4.dp))
                        // helyfoglaló: ide csúszik be a közös aláhúzás
                        Spacer(
                            Modifier.height(3.dp).width(28.dp).then(
                                if (i == 0) Modifier.onGloballyPositioned { lineY = it.positionInRoot().y } else Modifier
                            )
                        )
                    }
                }
            }
        }
        if (style == NavStyle.TEXT) {
            lineY?.let { y ->
                val w = 28.dp + 22.dp * stretch(pos)
                Box(
                    Modifier
                        .offset(
                            x = itemW * pos + (itemW - w) / 2,
                            y = with(density) { (y - rowTop).toDp() },
                        )
                        .width(w)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(on)
                )
            }
        }
    }
}

/** One UI 8.5-szerű keskeny, lebegő „pirula” navigáció csak ikonokkal. */
@Composable
private fun FloatingTabs(tabs: List<NavTab>, pos: Float, selected: Int, animate: Boolean, onSelect: (Int) -> Unit) {
    val itemW = 58.dp
    val gap = 4.dp
    val on = MaterialTheme.colorScheme.onBackground
    val off = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .then(if (LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .border(0.7.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f), CircleShape)
                .padding(5.dp),
        ) {
            val extra = 14.dp * stretch(pos)
            Box(
                Modifier
                    .offset(x = (itemW + gap) * pos - extra / 2)
                    .size(width = itemW + extra, height = 50.dp)
                    .clip(CircleShape)
                    .background(off.copy(alpha = 0.16f))
            )
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, tab ->
                    val f = activeness(pos, i)
                    val sc = bounceScale(i == selected, animate)
                    Box(
                        Modifier.size(width = itemW, height = 50.dp).clip(CircleShape).clickable { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (f > 0.5f) tab.selectedIcon else tab.icon, tab.label,
                            tint = lerp(off, on, f),
                            modifier = Modifier.size(24.dp).graphicsLayer { scaleX = sc; scaleY = sc },
                        )
                    }
                }
            }
        }
    }
}

/** Üveg (Liquid Glass) lebegő navigáció: elmosott háttér, ikon + felirat, a kijelölő üvegbuborék átcsúszik. */
@Composable
private fun GlassTabs(tabs: List<NavTab>, pos: Float, selected: Int, animate: Boolean, onSelect: (Int) -> Unit) {
    val gap = 4.dp
    val on = MaterialTheme.colorScheme.primary
    val off = MaterialTheme.colorScheme.onBackground
    Box(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .then(if (LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .glass(CircleShape)
                .padding(5.dp),
        ) {
            val itemW: Dp = (maxWidth - gap * (tabs.size - 1)) / tabs.size
            val extra = 18.dp * stretch(pos)
            Box(
                Modifier
                    .offset(x = (itemW + gap) * pos - extra / 2)
                    .size(width = itemW + extra, height = 58.dp)
                    .glass(CircleShape, blur = false, strength = 1.4f)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { i, tab ->
                    val f = activeness(pos, i)
                    val color = lerp(off, on, f)
                    val sc = bounceScale(i == selected, animate)
                    Column(
                        Modifier.weight(1f).height(58.dp).clip(CircleShape).clickable { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            if (f > 0.5f) tab.selectedIcon else tab.icon, tab.label, tint = color,
                            modifier = Modifier.size(24.dp).graphicsLayer { scaleX = sc; scaleY = sc },
                        )
                        Text(tab.label, fontSize = 11.sp, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}
