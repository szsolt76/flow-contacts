package hu.flowcontacts.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.R

/** Egy választható app-ikon: a manifestben „.Icon<key>” nevű activity-alias tartozik hozzá. */
data class IconOption(val key: String, val label: String, @DrawableRes val bg: Int, @DrawableRes val fg: Int)

/** Alternatív app-ikonok (az indítóban látható ikon cseréje activity-aliasokkal). */
object AppIcons {
    val all = listOf(
        IconOption("Flow", "Flow hullám", R.drawable.ic_launcher_flow_background, R.drawable.ic_launcher_flow_foreground),
        IconOption("Classic", "Klasszikus", R.drawable.ic_launcher_classic_background, R.drawable.ic_launcher_classic_foreground),
        IconOption("Gradient", "Színátmenet", R.drawable.ic_launcher_gradient_background, R.drawable.ic_launcher_gradient_foreground),
        IconOption("Depth", "3D", R.drawable.ic_launcher_depth_background, R.drawable.ic_launcher_depth_foreground),
        IconOption("Glass", "Üveg", R.drawable.ic_launcher_glass_background, R.drawable.ic_launcher_glass_foreground),
        IconOption("Dark", "Sötét", R.drawable.ic_launcher_dark_background, R.drawable.ic_launcher_dark_foreground),
        IconOption("Light", "Világos", R.drawable.ic_launcher_light_background, R.drawable.ic_launcher_light_foreground),
        IconOption("Neon", "Neon", R.drawable.ic_launcher_neon_background, R.drawable.ic_launcher_neon_foreground),
    )
    const val DEFAULT = "Flow"

    private fun component(ctx: Context, key: String) = ComponentName(ctx.packageName, "hu.flowcontacts.Icon$key")

    /** Az aktuálisan engedélyezett ikon kulcsa. */
    fun current(ctx: Context): String {
        val pm = ctx.packageManager
        return all.firstOrNull { opt ->
            when (pm.getComponentEnabledSetting(component(ctx, opt.key))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> opt.key == DEFAULT
                else -> false
            }
        }?.key ?: DEFAULT
    }

    /** Ikon cseréje: a választott alias be, a többi ki. A launcher pár másodperc alatt frissül. */
    fun set(ctx: Context, key: String) {
        val pm = ctx.packageManager
        // előbb a választottat kapcsoljuk be, hogy egy pillanatra se maradjon ikon nélkül az app
        pm.setComponentEnabledSetting(component(ctx, key), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        all.filter { it.key != key }.forEach {
            pm.setComponentEnabledSetting(component(ctx, it.key), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}

/** Ikon-előnézet úgy, ahogy az indító mutatja: a 108 dp-s vászon középső része, lekerekített maszkkal. */
@Composable
fun AppIconPreview(opt: IconOption, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.3f))) {
        Image(painterResource(opt.bg), null, Modifier.fillMaxSize().scale(1.5f), contentScale = ContentScale.FillBounds)
        Image(painterResource(opt.fg), null, Modifier.fillMaxSize().scale(1.5f), contentScale = ContentScale.FillBounds)
    }
}

/** „App ikon” választó: négyoszlopos rács, a kiválasztott kiemelve, pipával. */
@Composable
fun AppIconPicker(onChanged: () -> Unit = {}) {
    val context = LocalContext.current
    var current by remember { mutableStateOf(AppIcons.current(context)) }
    Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
        AppIcons.all.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { opt ->
                    val sel = opt.key == current
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (!sel) {
                                    AppIcons.set(context, opt.key)
                                    current = opt.key
                                    onChanged()
                                }
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            AppIconPreview(
                                opt, 58.dp,
                                Modifier
                                    .raised(18.dp, blur = 8.dp, offsetY = 3.dp)
                                    .then(if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(58.dp * 0.3f)) else Modifier),
                            )
                            if (sel) Box(
                                Modifier
                                    .padding(2.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp)) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            opt.label, fontSize = 12.sp, maxLines = 1,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            "Az indító pár másodperc alatt frissíti az ikont. A kezdőképernyőre korábban kitett ikont egyes indítók eltávolítják – ilyenkor tedd ki újra.",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
