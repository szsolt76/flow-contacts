package hu.flowcontacts.ui

import androidx.compose.foundation.background
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A beállítások meglévő One UI-stílusú építőelemei, a szerkesztő oldalak számára is elérhetően.

/** Szakaszcím (kiemelőszín, kis betű) és alatta a lekerekített kártya. */
@Composable
fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Text(
        title,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp),
    )
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .fillMaxWidth()
            .surfaceCard(26.dp)
    ) { content() }
}

/** Kis alcím egy kártyán belül (pl. színválasztó fölött). */
@Composable
fun SettingsSubLabel(text: String) {
    Text(
        text, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp),
    )
}

@Composable
fun SettingsDivider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(0.7.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

/** Egy választási lehetőség sora: felirat és kerek, pipás jelölő. */
@Composable
private fun RadioOptionRow(label: String, sel: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label, fontSize = 17.sp, modifier = Modifier.weight(1f),
            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (sel) FontWeight.Medium else FontWeight.Light,
        )
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .then(
                    if (sel) Modifier.background(MaterialTheme.colorScheme.primary)
                    else Modifier.border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), CircleShape)
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (sel) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

/**
 * Tömör választó (One UI-stílus): egyetlen sor a címmel és a kiválasztott értékkel,
 * koppintásra felugró listából lehet választani – így nem nyúlik meg a beállítások oldala.
 */
@Composable
fun SettingsChoiceRow(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { open = true }
            .padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
                options.getOrNull(selected) ?: "", fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Filled.UnfoldMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
    if (open) ChoicePopup(title, options, selected, onDismiss = { open = false }) { i -> open = false; onSelect(i) }
}

/** Felugró választólista lekerekített kártyán (a kiválasztás után bezárul). */
@Composable
fun ChoicePopup(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(vertical = 18.dp)
        ) {
            Text(
                title, fontSize = 19.sp, fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                options.forEachIndexed { i, label -> RadioOptionRow(label, i == selected) { onSelect(i) } }
            }
            Text(
                "Mégse", fontSize = 15.sp, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(end = 12.dp, top = 6.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Választó a szerkesztőkben. A [title] megadásával tömör sor + felugró lista;
 * cím nélkül (régi hívások) a kiválasztott érték látszik, ugyanígy felugró listával.
 */
@Composable
fun SettingsRadioList(options: List<String>, selected: Int, title: String = "Kiválasztás", onSelect: (Int) -> Unit) {
    SettingsChoiceRow(title, options, selected, onSelect)
}

@Composable
fun SettingsSwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = Color.White,
            ),
        )
    }
}

/** Kiemelőszínű művelet-sor ikonnal (pl. „Kép választása”, „Hozzáadás”). */
@Composable
fun SettingsActionRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
    }
}

/** One UI-csúszka sor: cím, érték kiemelőszínnel, alatta a csúszka (elengedéskor ment). */
@Composable
fun SettingsSliderRow(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    valueText: (Int) -> String,
    startLabel: String? = null,
    endLabel: String? = null,
    onValue: (Int) -> Unit,
) {
    var local by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(valueText(local.toInt()), fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(6.dp))
        FlowSlider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onValue(local.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
        )
        if (startLabel != null || endLabel != null) {
            Row(Modifier.fillMaxWidth()) {
                Text(startLabel.orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(endLabel.orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One UI-stílusú csúszka: vékony, lekerekített sáv kiemelőszínnel, fehér, enyhén árnyékolt fogantyú. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
) {
    val primary = MaterialTheme.colorScheme.primary
    val inactive = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        thumb = {
            Box(
                Modifier
                    .size(26.dp)
                    .shadow(3.dp, CircleShape)
                    .background(Color.White, CircleShape)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
            )
        },
        track = { state ->
            val fraction = ((state.value - state.valueRange.start) /
                (state.valueRange.endInclusive - state.valueRange.start)).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(inactive)
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(primary)
                )
            }
        },
    )
}

/**
 * Színválasztó a színséma-választó stílusában: négy oszlopos rács, kerek minták,
 * a kiválasztott körül gyűrű és pipa. A 0 érték = „Téma” / „Nincs”.
 */
@Composable
fun SettingsColorPicker(options: List<Pair<Long, String>>, selected: Long, onSelect: (Long) -> Unit) {
    Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
        options.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (c, label) ->
                    val active = c == selected
                    val color = if (c == 0L) MaterialTheme.colorScheme.primary else Color(c)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(c) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .then(
                                    if (active) Modifier.border(2.5.dp, color, CircleShape).padding(5.dp)
                                    else Modifier.padding(5.dp)
                                )
                                .clip(CircleShape)
                                .background(if (c == 0L) MaterialTheme.colorScheme.surfaceVariant else color)
                                .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val light = c != 0L && (Color(c).red + Color(c).green + Color(c).blue) > 2.2f
                            when {
                                active -> Icon(
                                    Icons.Filled.Check, null, modifier = Modifier.size(20.dp),
                                    tint = if (c == 0L) MaterialTheme.colorScheme.primary else if (light) Color(0xFF19191C) else Color.White,
                                )
                                c == 0L -> Icon(Icons.Filled.Close, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            label, fontSize = 12.sp, maxLines = 1,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
