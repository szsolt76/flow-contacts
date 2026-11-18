package hu.flowcontacts.ui.screens

import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.QuickShortcut
import hu.flowcontacts.data.QuickShortcuts
import hu.flowcontacts.data.ShortcutAction

private fun ShortcutAction.color() = when (this) {
    ShortcutAction.CALL -> Color(0xFF21B45B)
    ShortcutAction.MESSAGE -> Color(0xFF3E91FF)
    ShortcutAction.CONTACT -> Color(0xFF8E8E93)
}

private fun ShortcutAction.icon() = when (this) {
    ShortcutAction.CALL -> Icons.Filled.Call
    ShortcutAction.MESSAGE -> Icons.AutoMirrored.Filled.Message
    ShortcutAction.CONTACT -> Icons.Filled.Person
}

/**
 * Beállítási kártya: az app ikonján hosszú nyomásra megjelenő névjegy-gyorsfunkciók.
 * Névjegy hozzáadása a rendszer telefonszám-választójával, utána a művelet kiválasztása.
 */
@Composable
fun QuickShortcutsSettings(actions: List<ShortcutAction>) {
    val context = LocalContext.current
    val list by QuickShortcuts.state.collectAsState()
    var pendingUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var editing by remember { mutableStateOf<QuickShortcut?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        if (actions.size == 1) {
            QuickShortcuts.fromPickedPhone(context, uri, actions.first())?.let { QuickShortcuts.add(context, it) }
        } else pendingUri = uri
    }

    Column {
        Text(
            "Az app ikonját hosszan nyomva ezek a névjegyek jelennek meg a menüben. Legfeljebb ${QuickShortcuts.MAX} adható meg.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 28.dp, end = 28.dp, bottom = 10.dp),
        )
        Column(
            Modifier
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            list.forEachIndexed { i, s ->
                if (i > 0) QsDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = actions.size > 1) { editing = s }
                        .padding(start = 18.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(s.action.color()),
                        contentAlignment = Alignment.Center,
                    ) { Icon(s.action.icon(), null, tint = Color.White, modifier = Modifier.size(20.dp)) }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${s.action.label} · ${s.number}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (list.size > 1) {
                        IconButton(onClick = { QuickShortcuts.move(context, s.id, -1) }, enabled = i > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Fel")
                        }
                        IconButton(onClick = { QuickShortcuts.move(context, s.id, 1) }, enabled = i < list.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, "Le")
                        }
                    }
                    IconButton(onClick = { QuickShortcuts.remove(context, s.id) }) {
                        Icon(Icons.Filled.Close, "Törlés", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (list.size < QuickShortcuts.MAX) {
                if (list.isNotEmpty()) QsDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                picker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(16.dp))
                    Text("Névjegy hozzáadása", fontSize = 17.sp, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    pendingUri?.let { uri ->
        ActionDialog(actions, actions.first(), onDismiss = { pendingUri = null }) { a ->
            QuickShortcuts.fromPickedPhone(context, uri, a)?.let { QuickShortcuts.add(context, it) }
            pendingUri = null
        }
    }
    editing?.let { s ->
        ActionDialog(actions, s.action, onDismiss = { editing = null }) { a ->
            QuickShortcuts.setAction(context, s.id, a)
            editing = null
        }
    }
}

@Composable
private fun ActionDialog(
    actions: List<ShortcutAction>,
    initial: ShortcutAction,
    onDismiss: () -> Unit,
    onConfirm: (ShortcutAction) -> Unit,
) {
    var sel by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gyorsfunkció") },
        text = {
            Column {
                actions.forEach { a ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { sel = a }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = sel == a, onClick = { sel = a })
                        Text(a.label, fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(sel) }) { Text("Kész") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Mégse") } },
    )
}

@Composable
private fun QsDivider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(0.7.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
