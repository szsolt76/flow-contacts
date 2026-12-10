package hu.flowcontacts.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Palette
import hu.flowcontacts.ui.ActionCircle
import hu.flowcontacts.ui.surfaceCard
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.ContactAccount
import hu.flowcontacts.data.ContactDetails
import hu.flowcontacts.data.ContactEditor
import hu.flowcontacts.data.ContactsRepository
import hu.flowcontacts.data.EmailTypes
import hu.flowcontacts.data.Labeled
import hu.flowcontacts.data.PhoneTypes
import hu.flowcontacts.telecom.CallActions
import hu.flowcontacts.ui.Avatar
import hu.flowcontacts.ui.LocalNavOverlay
import hu.flowcontacts.ui.theme.OneUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ======================================================================
// Navigáció: a képernyők ezen keresztül nyitják meg a névjegy-oldalakat
// ======================================================================

class ContactNav(
    val openDetail: (Long) -> Unit = {},
    val openDetailByNumber: (String) -> Unit = {},
    val openEditor: (contactId: Long?, prefillNumber: String?) -> Unit = { _, _ -> },
)

val LocalContactNav = staticCompositionLocalOf { ContactNav() }

sealed interface ContactRoute {
    data class Detail(val contactId: Long) : ContactRoute
    data class Edit(val contactId: Long?, val prefillNumber: String?) : ContactRoute
}

// ======================================================================
// Adatlap
// ======================================================================

/** Betölti a névjegyet és megjeleníti az adatlapot. */
@Composable
fun ContactDetailRoute(
    contactId: Long,
    reloadTick: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var details by remember { mutableStateOf<ContactDetails?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(contactId, reloadTick) {
        details = withContext(Dispatchers.IO) { ContactEditor.load(context, contactId) }
        loaded = true
    }
    val d = details
    if (d == null) {
        if (loaded) LaunchedEffect(Unit) { onBack() }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    ContactDetailScreen(
        d,
        onBack = onBack,
        onEdit = onEdit,
        onToggleStar = {
            scope.launch {
                withContext(Dispatchers.IO) { ContactsRepository.setStarred(context, contactId, !d.starred) }
                details = d.copy(starred = !d.starred)
                onChanged()
            }
        },
        onDelete = {
            scope.launch {
                withContext(Dispatchers.IO) { ContactEditor.delete(context, contactId) }
                Toast.makeText(context, "Névjegy törölve", Toast.LENGTH_SHORT).show()
                onDeleted()
            }
        },
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ContactDetailScreen(
    d: ContactDetails,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    val phoneApp = remember { isFlowPhoneInstalled(context) }
    val firstNumber = d.phones.firstOrNull()?.value
    val firstEmail = d.emails.firstOrNull()?.value

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 4.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Vissza", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onToggleStar) {
                        Icon(
                            if (d.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            if (d.starred) "Eltávolítás a kedvencekből" else "Kedvenc",
                            tint = if (d.starred) Color(0xFFFFB300) else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
            // --- fejléc ---
            item {
                Column(
                    Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Avatar(d.title, (d.contactId ?: 0L).toString(), 120.dp, d.photoUri)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        d.title, fontSize = 30.sp, fontWeight = FontWeight.Light, lineHeight = 36.sp,
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                    val sub = listOf(d.jobTitle, d.company).filter { it.isNotBlank() }.joinToString(" · ")
                    if (sub.isNotBlank()) {
                        Text(sub, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // --- gyorsgombok ---
            item {
                Row(
                    Modifier
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth()
                        .surfaceCard(OneUi.CardRadius)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    QuickAction(Icons.Outlined.Call, "Hívás", OneUi.CallGreen, firstNumber != null) {
                        firstNumber?.let { CallActions.placeCall(context, it) }
                    }
                    QuickAction(Icons.AutoMirrored.Outlined.Message, "Üzenet", MaterialTheme.colorScheme.primary, firstNumber != null) {
                        firstNumber?.let { CallActions.sendSms(context, it) }
                    }
                    QuickAction(Icons.Outlined.Email, "E-mail", Color(0xFFFF7043), firstEmail != null) {
                        firstEmail?.let { sendEmail(context, it) }
                    }
                }
            }
            // --- telefonszámok ---
            if (d.phones.isNotEmpty()) {
                item { DetailLabel("Telefonszámok") }
                item {
                    Card {
                        d.phones.forEachIndexed { i, p ->
                            if (i > 0) ThinDivider()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    // koppintás: hívás; hosszú nyomás: a szám a vágólapra
                                    .combinedClickable(
                                        onClick = { CallActions.placeCall(context, p.value) },
                                        onLongClick = { CallActions.copyNumber(context, p.value) },
                                    )
                                    .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.value, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text(PhoneTypes.label(p.type), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { CallActions.shareNumber(context, p.value, d.title) }) {
                                    Icon(Icons.Outlined.Share, "Szám megosztása", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { CallActions.sendSms(context, p.value) }) {
                                    Icon(Icons.AutoMirrored.Outlined.Message, "Üzenet", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { CallActions.placeCall(context, p.value) }) {
                                    Icon(Icons.Outlined.Call, "Hívás", tint = OneUi.CallGreen)
                                }
                            }
                        }
                    }
                }
            }
            // --- egyedi csörgés- és hívásképernyő (a FlowPhone-ban) ---
            if (phoneApp && d.contactId != null) {
                item { DetailLabel("Hívás megjelenése") }
                item {
                    Card {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { openCallLook(context, d.contactId) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Palette, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Csörgés- és hívásképernyő", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text("Egyedi megjelenés beállítása a FlowPhone-ban", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // --- e-mailek ---
            if (d.emails.isNotEmpty()) {
                item { DetailLabel("E-mail") }
                item {
                    Card {
                        d.emails.forEachIndexed { i, e ->
                            if (i > 0) ThinDivider()
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { sendEmail(context, e.value) }
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                            ) {
                                Text(e.value, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                Text(EmailTypes.label(e.type), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            // --- további adatok ---
            val extras = buildList {
                if (d.company.isNotBlank() || d.jobTitle.isNotBlank())
                    add(Triple(Icons.Outlined.Work, "Munkahely", listOf(d.company, d.jobTitle).filter { it.isNotBlank() }.joinToString(", ")))
                if (d.address.isNotBlank()) add(Triple(Icons.Outlined.Place, "Cím", d.address))
                if (d.birthday.isNotBlank()) add(Triple(Icons.Outlined.Cake, "Születésnap", d.birthday))
                if (d.note.isNotBlank()) add(Triple(Icons.Outlined.Notes, "Megjegyzés", d.note))
            }
            if (extras.isNotEmpty()) {
                item { DetailLabel("Adatok") }
                item {
                    Card {
                        extras.forEachIndexed { i, (icon, label, value) ->
                            if (i > 0) ThinDivider()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .then(if (icon == Icons.Outlined.Place) Modifier.clickable { openMap(context, value) } else Modifier)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(16.dp))
                                Column {
                                    Text(value, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            d.account?.let { acc ->
                item {
                    Text(
                        "Tárolva: ${acc.label}", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        // --- alsó műveletsáv (One UI) ---
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            BottomAction(Icons.Outlined.Edit, "Szerkesztés", onClick = onEdit)
            BottomAction(Icons.Outlined.Delete, "Törlés") { confirmDelete = true }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Névjegy törlése") },
            text = { Text("Biztosan törlöd: ${d.title}? A művelet nem vonható vissza.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Törlés", color = Color(0xFFE53935))
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Mégse") } },
        )
    }
}

// ======================================================================
// Szerkesztő (új névjegy + meglévő szerkesztése)
// ======================================================================

@Composable
fun ContactEditRoute(
    contactId: Long?,
    prefillNumber: String?,
    onCancel: () -> Unit,
    onSaved: (Long?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var initial by remember { mutableStateOf<ContactDetails?>(null) }
    var accounts by remember { mutableStateOf<List<ContactAccount>>(emptyList()) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(contactId) {
        initial = withContext(Dispatchers.IO) {
            if (contactId != null) ContactEditor.load(context, contactId, rawOnly = true)
            else ContactDetails(
                phones = listOf(Labeled(prefillNumber.orEmpty(), PhoneTypes.options.first().first)),
            )
        }
        if (contactId == null) accounts = withContext(Dispatchers.IO) { ContactEditor.accounts(context) }
    }
    val init = initial
    if (init == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    ContactEditScreen(
        initial = init,
        accounts = accounts,
        saving = saving,
        onCancel = onCancel,
        onSave = { details, photo, removePhoto, account ->
            saving = true
            scope.launch {
                val id = runCatching {
                    withContext(Dispatchers.IO) { ContactEditor.save(context, details, photo, removePhoto, account) }
                }.onFailure {
                    Toast.makeText(context, "Mentés sikertelen: ${it.message}", Toast.LENGTH_LONG).show()
                }.getOrNull()
                saving = false
                if (id != null || details.contactId != null) {
                    Toast.makeText(context, "Névjegy mentve", Toast.LENGTH_SHORT).show()
                    onSaved(id ?: details.contactId)
                }
            }
        },
    )
}

@Composable
fun ContactEditScreen(
    initial: ContactDetails,
    accounts: List<ContactAccount>,
    saving: Boolean = false,
    onCancel: () -> Unit,
    onSave: (ContactDetails, ByteArray?, Boolean, ContactAccount?) -> Unit,
) {
    val context = LocalContext.current
    val isNew = initial.contactId == null
    var family by remember { mutableStateOf(initial.familyName) }
    var given by remember { mutableStateOf(initial.givenName.ifBlank { if (initial.familyName.isBlank()) initial.displayName else "" }) }
    var company by remember { mutableStateOf(initial.company) }
    var jobTitle by remember { mutableStateOf(initial.jobTitle) }
    var address by remember { mutableStateOf(initial.address) }
    var birthday by remember { mutableStateOf(initial.birthday) }
    var note by remember { mutableStateOf(initial.note) }
    val phones = remember { mutableStateListOf<Labeled>().apply { addAll(initial.phones.ifEmpty { listOf(Labeled("", PhoneTypes.options.first().first)) }) } }
    val emails = remember { mutableStateListOf<Labeled>().apply { addAll(initial.emails) } }
    var newPhoto by remember { mutableStateOf<ByteArray?>(null) }
    var removePhoto by remember { mutableStateOf(false) }
    var account by remember(accounts) { mutableStateOf(accounts.firstOrNull()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            newPhoto = ContactEditor.readPhoto(context, uri)
            removePhoto = false
        }
    }
    val canSave = !saving && (family.isNotBlank() || given.isNotBlank() || phones.any { it.value.isNotBlank() })

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        // --- felső sáv ---
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) { Text("Mégse", fontSize = 16.sp) }
            Text(
                if (isNew) "Új névjegy" else "Szerkesztés",
                fontSize = 18.sp, fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            TextButton(
                enabled = canSave,
                onClick = {
                    onSave(
                        initial.copy(
                            familyName = family, givenName = given, displayName = "",
                            phones = phones.toList(), emails = emails.toList(),
                            company = company, jobTitle = jobTitle, address = address,
                            birthday = birthday, note = note,
                        ),
                        newPhoto, removePhoto, account,
                    )
                },
            ) { Text("Mentés", fontSize = 16.sp, fontWeight = FontWeight.Normal) }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 32.dp + LocalNavOverlay.current)) {
            // --- kép ---
            item {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        val bmp = remember(newPhoto) {
                            newPhoto?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                        }
                        if (bmp != null) {
                            Image(bmp, null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(112.dp).clip(CircleShape))
                        } else {
                            Avatar(
                                listOf(family, given).firstOrNull { it.isNotBlank() },
                                (initial.contactId ?: 0L).toString(), 112.dp,
                                if (removePhoto) null else initial.photoUri,
                            )
                        }
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.CameraAlt, "Kép választása", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    }
                    if (newPhoto != null || (initial.photoUri != null && !removePhoto)) {
                        TextButton(onClick = { newPhoto = null; removePhoto = true }) {
                            Text("Kép eltávolítása", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // --- mentés helye (csak új névjegynél) ---
            if (isNew && accounts.size > 1) {
                item {
                    Card {
                        var open by remember { mutableStateOf(false) }
                        Box {
                            Row(
                                Modifier.fillMaxWidth().clickable { open = true }.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Mentés helye", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(account?.label ?: "Telefon", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Icon(Icons.Filled.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                                accounts.forEach { a ->
                                    DropdownMenuItem(text = { Text(a.label) }, onClick = { account = a; open = false })
                                }
                            }
                        }
                    }
                }
            }
            // --- név ---
            item {
                Card {
                    EditField("Vezetéknév", family, { family = it }, capitalize = true)
                    ThinDivider()
                    EditField("Keresztnév", given, { given = it }, capitalize = true)
                }
            }
            // --- telefonszámok ---
            item { DetailLabel("Telefonszám") }
            item {
                Card {
                    phones.forEachIndexed { i, p ->
                        if (i > 0) ThinDivider()
                        LabeledEditRow(
                            value = p.value,
                            typeLabel = PhoneTypes.label(p.type),
                            types = PhoneTypes.options,
                            placeholder = "Telefonszám",
                            keyboardType = KeyboardType.Phone,
                            onValue = { phones[i] = p.copy(value = it) },
                            onType = { phones[i] = p.copy(type = it) },
                            onRemove = { phones.removeAt(i) },
                        )
                    }
                    if (phones.isNotEmpty()) ThinDivider()
                    AddRow("Telefonszám hozzáadása") { phones += Labeled("", PhoneTypes.options.first().first) }
                }
            }
            // --- e-mailek ---
            item { DetailLabel("E-mail") }
            item {
                Card {
                    emails.forEachIndexed { i, e ->
                        if (i > 0) ThinDivider()
                        LabeledEditRow(
                            value = e.value,
                            typeLabel = EmailTypes.label(e.type),
                            types = EmailTypes.options,
                            placeholder = "E-mail cím",
                            keyboardType = KeyboardType.Email,
                            onValue = { emails[i] = e.copy(value = it) },
                            onType = { emails[i] = e.copy(type = it) },
                            onRemove = { emails.removeAt(i) },
                        )
                    }
                    if (emails.isNotEmpty()) ThinDivider()
                    AddRow("E-mail hozzáadása") { emails += Labeled("", EmailTypes.options.first().first) }
                }
            }
            // --- egyéb ---
            item { DetailLabel("További adatok") }
            item {
                Card {
                    EditField("Cég", company, { company = it }, capitalize = true)
                    ThinDivider()
                    EditField("Beosztás", jobTitle, { jobTitle = it }, capitalize = true)
                    ThinDivider()
                    EditField("Cím", address, { address = it }, capitalize = true)
                    ThinDivider()
                    EditField("Születésnap (ÉÉÉÉ-HH-NN)", birthday, { birthday = it }, keyboardType = KeyboardType.Number)
                    ThinDivider()
                    EditField("Megjegyzés", note, { note = it }, singleLine = false, capitalize = true)
                }
            }
        }
    }
}

// ======================================================================
// Segéd-komponensek
// ======================================================================

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .surfaceCard(OneUi.CardRadius)
    ) { content() }
}

@Composable
private fun ThinDivider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(0.7.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun DetailLabel(text: String) {
    Text(
        text, fontSize = 13.sp, fontWeight = FontWeight.Normal,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 28.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, color: Color, enabled: Boolean, onClick: () -> Unit) {
    val alpha = if (enabled) 1f else 0.35f
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ActionCircle(icon, label, color, 48.dp, 24.dp, enabled)
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
    }
}

@Composable
private fun BottomAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
private fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)

@Composable
private fun EditField(
    label: String,
    value: String,
    onValue: (String) -> Unit,
    singleLine: Boolean = true,
    capitalize: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    TextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(
            capitalization = if (capitalize) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            keyboardType = keyboardType,
        ),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    )
}

@Composable
private fun LabeledEditRow(
    value: String,
    typeLabel: String,
    types: List<Pair<Int, String>>,
    placeholder: String,
    keyboardType: KeyboardType,
    onValue: (String) -> Unit,
    onType: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextField(
            value = value,
            onValueChange = onValue,
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = fieldColors(),
            modifier = Modifier.weight(1f),
        )
        Box {
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { open = true }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(typeLabel, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Icon(Icons.Filled.ArrowDropDown, null, tint = MaterialTheme.colorScheme.primary)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                types.forEach { (t, l) ->
                    DropdownMenuItem(text = { Text(l) }, onClick = { onType(t); open = false })
                }
            }
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Outlined.RemoveCircleOutline, "Eltávolítás", tint = Color(0xFFE53935))
        }
    }
}

@Composable
private fun AddRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
    }
}

private fun sendEmail(context: android.content.Context, address: String) {
    hu.flowcontacts.data.EmailApps.compose(context, address, hu.flowcontacts.data.SettingsStore.state.value.emailPackage)
}

private fun openMap(context: android.content.Context, address: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(address)}"))) }
}


private const val FLOWPHONE_PKG = "hu.zsphone.dialer"

private fun isFlowPhoneInstalled(context: android.content.Context): Boolean = runCatching {
    context.packageManager.getPackageInfo(FLOWPHONE_PKG, 0); true
}.getOrDefault(false)

/** A FlowPhone névjegyenkénti hívásmegjelenés-szerkesztőjének megnyitása. */
private fun openCallLook(context: android.content.Context, contactId: Long) {
    val intent = android.content.Intent("hu.zsphone.dialer.action.EDIT_CALL_LOOK")
        .setPackage(FLOWPHONE_PKG)
        .putExtra("contact_id", contactId)
    runCatching { context.startActivity(intent) }.onFailure {
        android.widget.Toast.makeText(context, "A FlowPhone nem nyitható meg – frissítsd a legújabb verzióra.", android.widget.Toast.LENGTH_LONG).show()
    }
}
