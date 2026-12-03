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

@Composable
internal fun BottomTabs(selected: Int, style: NavStyle = NavStyle.TEXT, animate: Boolean = true, onSelect: (Int) -> Unit) {
    val tabs = TABS.mapIndexed { i, label -> NavTab(label, TAB_ICONS[i].first, TAB_ICONS[i].second) }
    FlowBottomTabs(tabs, selected, style, animate, onSelect)
}
