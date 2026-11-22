package hu.flowcontacts.ui

import hu.flowcontacts.ui.depthShadow
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.NavStyle
import hu.flowcontacts.data.TabAnimation

// Alsó fülsáv a FlowPhone mintájára (szöveg / ikonok / ikon + szöveg / lebegő / üveg)

private val TABS = listOf("Névjegyek", "Kedvencek")
private val TAB_ICONS = listOf(
    Icons.Outlined.Person to Icons.Filled.Person,
    Icons.Outlined.StarBorder to Icons.Filled.Star,
)

fun tabTransition(anim: TabAnimation, from: Int, to: Int): ContentTransform = when (anim) {
    TabAnimation.NONE -> EnterTransition.None togetherWith ExitTransition.None
    TabAnimation.FADE -> fadeIn(tween(220)) togetherWith fadeOut(tween(150))
    TabAnimation.SLIDE -> {
        val dir = if (to > from) 1 else -1
        (slideInHorizontally(tween(280)) { w -> dir * w / 3 } + fadeIn(tween(280))) togetherWith
            (slideOutHorizontally(tween(280)) { w -> -dir * w / 3 } + fadeOut(tween(180)))
    }
}

/** One UI-stílusú alsó fülsáv: szöveg, ikon vagy ikon + szöveg. */
@Composable
internal fun BottomTabs(selected: Int, style: NavStyle = NavStyle.TEXT, onSelect: (Int) -> Unit) {
    if (style == NavStyle.GLASS) {
        GlassTabs(selected, onSelect); return
    }
    if (style == NavStyle.FLOATING) {
        FloatingTabs(selected, onSelect); return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(if (style == NavStyle.ICONS_AND_TEXT) 68.dp else 60.dp)
            .background(MaterialTheme.colorScheme.background),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TABS.forEachIndexed { i, res ->
            val active = i == selected
            val color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
            val label = res
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (style != NavStyle.TEXT) {
                    val icon: ImageVector = if (active) TAB_ICONS[i].second else TAB_ICONS[i].first
                    Icon(icon, label, tint = color, modifier = Modifier.size(if (style == NavStyle.ICONS) 28.dp else 24.dp))
                }
                if (style != NavStyle.ICONS) {
                    Text(
                        label,
                        fontSize = if (style == NavStyle.TEXT) 15.sp else 12.sp,
                        fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
                        color = color,
                    )
                }
                if (style == NavStyle.TEXT) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(if (active) 28.dp else 0.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onBackground)
                    )
                }
            }
        }
    }
}

/** One UI 8.5-szerű keskeny, lebegő „pirula” navigáció csak ikonokkal. */
@Composable
private fun FloatingTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .then(if (hu.flowcontacts.ui.LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .border(0.7.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f), CircleShape)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { i, res ->
                val active = i == selected
                Box(
                    Modifier
                        .size(width = 58.dp, height = 50.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (active) TAB_ICONS[i].second else TAB_ICONS[i].first,
                        res,
                        tint = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/** Üveg (Liquid Glass) lebegő navigáció: elmosott háttér, ikon + felirat, kiválasztott elem üvegbuborékban. */
@Composable
private fun GlassTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (hu.flowcontacts.ui.LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .glass(CircleShape)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { i, res ->
                val active = i == selected
                val label = res
                Column(
                    Modifier
                        .weight(1f)
                        .height(58.dp)
                        .then(if (active) Modifier.glass(CircleShape, blur = false, strength = 1.4f) else Modifier.clip(CircleShape))
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    Icon(if (active) TAB_ICONS[i].second else TAB_ICONS[i].first, label, tint = color, modifier = Modifier.size(24.dp))
                    Text(label, fontSize = 11.sp, color = color, maxLines = 1)
                }
            }
        }
    }
}
