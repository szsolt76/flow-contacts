package hu.flowcontacts

import hu.flowcontacts.ui.themedBackground
import hu.flowcontacts.ui.raised
import hu.flowcontacts.ui.convexIfDepth
import hu.flowcontacts.ui.LocalDepth
import hu.flowcontacts.ui.surfaceCard
import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import hu.flowcontacts.data.AvatarStyle
import hu.flowcontacts.data.AddButtonStyle
import hu.flowcontacts.data.ContactsStart
import hu.flowcontacts.data.NavStyle
import hu.flowcontacts.ui.BottomTabs
import hu.flowcontacts.data.TabAnimation
import hu.flowcontacts.ui.tabTransition
import hu.flowcontacts.ui.screens.FavoritesTabScreen
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.ui.draw.shadow
import hu.flowcontacts.data.Contact
import hu.flowcontacts.data.ContactEditor
import hu.flowcontacts.data.ContactsRepository
import hu.flowcontacts.data.QuickShortcuts
import hu.flowcontacts.data.SettingsStore
import hu.flowcontacts.data.ThemeMode
import hu.flowcontacts.telecom.CallActions
import hu.flowcontacts.ui.AvatarDefault
import hu.flowcontacts.ui.LocalAvatarDefault
import hu.flowcontacts.ui.LocalHazeState
import hu.flowcontacts.ui.LocalNavOverlay
import hu.flowcontacts.ui.glass
import hu.flowcontacts.ui.glassRim
import hu.flowcontacts.ui.screens.ContactDetailRoute
import hu.flowcontacts.ui.screens.ContactEditRoute
import hu.flowcontacts.ui.screens.ContactNav
import hu.flowcontacts.ui.screens.ContactRoute
import hu.flowcontacts.ui.screens.ContactsScreen
import hu.flowcontacts.ui.screens.LocalContactNav
import hu.flowcontacts.ui.screens.SettingsScreen
import hu.flowcontacts.ui.theme.OneUi
import hu.flowcontacts.ui.theme.ZsPhoneTheme
import hu.flowcontacts.util.applyRefreshRate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Kívülről érkező kérés: adatlap, szerkesztő vagy új névjegy megnyitása. */
sealed interface OpenRequest {
    data class Detail(val contactId: Long) : OpenRequest
    data class Edit(val contactId: Long) : OpenRequest
    data class New(val number: String?) : OpenRequest
}

class MainActivity : ComponentActivity() {

    private var refreshTick by mutableIntStateOf(0)
    private var request by mutableStateOf<Pair<OpenRequest, Int>?>(null)
    private var requestSeq = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SettingsStore.init(this)
        QuickShortcuts.init(this, MainActivity::class.java)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by SettingsStore.state.collectAsStateWithLifecycle()
            val sysDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // közös téma: a téma dönti el a sötét/világos módot (Pixel: a rendszer szerint)
            val flowTheme = hu.flowcontacts.ui.FlowTheme.of(settings.flowTheme)
            val dark = flowTheme.spec?.let { sp -> if (sp.dynamic) sysDark else sp.dark } ?: sysDark
            LaunchedEffect(settings.highRefreshRate) { applyRefreshRate(settings.highRefreshRate) }
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            ZsPhoneTheme(dark = dark, accent = settings.accent, flow = flowTheme) {
                CompositionLocalProvider(
                    LocalAvatarDefault provides AvatarDefault(settings.avatarStyle, settings.customAvatarPath),
                    hu.flowcontacts.ui.LocalDepth provides (settings.depth && flowTheme == hu.flowcontacts.ui.FlowTheme.CUSTOM),
                    hu.flowcontacts.ui.LocalIconShape provides settings.iconShape,
                    hu.flowcontacts.ui.LocalGlassBlur provides settings.glassBlur / 100f,
                ) {
                    ContactsApp(refreshTick, request)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshTick++
    }

    private fun open(r: OpenRequest) {
        request = r to ++requestSeq
    }

    private fun handleIntent(i: Intent?) {
        i ?: return
        when (i.action) {
            // Ikon hosszú nyomására megjelenő névjegy-gyorsfunkció
            QuickShortcuts.ACTION -> {
                val number = i.getStringExtra(QuickShortcuts.EXTRA_NUMBER).orEmpty()
                when (i.getStringExtra(QuickShortcuts.EXTRA_ACTION)) {
                    "CALL" -> CallActions.placeCall(this, number)
                    "MESSAGE" -> CallActions.sendSms(this, number)
                    else -> i.getLongExtra(QuickShortcuts.EXTRA_CONTACT_ID, 0L).takeIf { it > 0 }
                        ?.let { open(OpenRequest.Detail(it)) }
                }
            }
            // Más appokból: névjegy megtekintése / szerkesztése / új névjegy
            Intent.ACTION_VIEW -> contactIdOf(i.data)?.let { open(OpenRequest.Detail(it)) }
            Intent.ACTION_EDIT -> contactIdOf(i.data)?.let { open(OpenRequest.Edit(it)) }
            Intent.ACTION_INSERT, Intent.ACTION_INSERT_OR_EDIT ->
                open(OpenRequest.New(i.getStringExtra(ContactsContract.Intents.Insert.PHONE)))
        }
    }

    /** contacts/123, contacts/lookup/KEY[/123] vagy raw_contacts/123 URI → névjegy-azonosító. */
    private fun contactIdOf(uri: Uri?): Long? {
        uri ?: return null
        val text = uri.toString()
        fun queryLong(u: Uri, column: String): Long? = runCatching {
            contentResolver.query(u, arrayOf(column), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
        }.getOrNull()
        return when {
            text.contains("raw_contacts") -> queryLong(uri, ContactsContract.RawContacts.CONTACT_ID)
            text.contains("/lookup/") -> runCatching { ContactsContract.Contacts.lookupContact(contentResolver, uri) }
                .getOrNull()?.let { queryLong(it, ContactsContract.Contacts._ID) }
            else -> uri.lastPathSegment?.toLongOrNull() ?: queryLong(uri, ContactsContract.Contacts._ID)
        }
    }
}

@Composable
private fun ContactsApp(refreshTick: Int, request: Pair<OpenRequest, Int>?) {
    val context = LocalContext.current
    val settings by SettingsStore.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable {
        mutableIntStateOf(
            when (settings.contactsStart) {
                ContactsStart.CONTACTS -> 0
                ContactsStart.FAVORITES -> 1
                ContactsStart.LAST -> settings.lastTab.coerceIn(0, 1)
            }
        )
    }
    LaunchedEffect(tab) { SettingsStore.update { it.copy(lastTab = tab) } }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var permTick by remember { mutableIntStateOf(0) }
    var contacts by remember { mutableStateOf(emptyList<Contact>()) }
    var hasPermission by remember { mutableStateOf(true) }

    val permissions = remember {
        arrayOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.CALL_PHONE,
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permTick++
    }
    LaunchedEffect(Unit) { permLauncher.launch(permissions) }
    LaunchedEffect(refreshTick, permTick) {
        hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS,
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        contacts = withContext(Dispatchers.IO) { ContactsRepository.load(context, includeAll = true) }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    // ---- Névjegy-oldalak (adatlap / szerkesztő) veremként ----
    val scope = rememberCoroutineScope()
    val routes = remember { mutableStateListOf<ContactRoute>() }
    var contactReload by remember { mutableIntStateOf(0) }
    val contactNav = remember {
        ContactNav(
            openDetail = { id -> routes += ContactRoute.Detail(id) },
            openDetailByNumber = { n ->
                scope.launch {
                    val id = withContext(Dispatchers.IO) { ContactEditor.findContactId(context, n) }
                    if (id != null) routes += ContactRoute.Detail(id)
                }
            },
            openEditor = { id, n -> routes += ContactRoute.Edit(id, n) },
        )
    }
    BackHandler(enabled = routes.isNotEmpty()) { routes.removeAt(routes.lastIndex) }

    // Kívülről érkező kérés (gyorsfunkció, más app „Névjegy megtekintése/hozzáadása”)
    LaunchedEffect(request) {
        val r = request?.first ?: return@LaunchedEffect
        showSettings = false
        routes.clear()
        routes += when (r) {
            is OpenRequest.Detail -> ContactRoute.Detail(r.contactId)
            is OpenRequest.Edit -> ContactRoute.Edit(r.contactId, null)
            is OpenRequest.New -> ContactRoute.Edit(null, r.number)
        }
    }

    val emailApps = remember { hu.flowcontacts.data.EmailApps.list(context) }

    // Saját alapértelmezett névjegykép kiválasztása (kép nélküli névjegyekhez)
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) {
                val bytes = ContactEditor.readPhoto(context, uri) ?: return@withContext null
                context.filesDir.listFiles { f -> f.name.startsWith("default_avatar_") }?.forEach { it.delete() }
                val f = java.io.File(context.filesDir, "default_avatar_${System.currentTimeMillis()}.jpg")
                f.writeBytes(bytes)
                f.absolutePath
            }
            if (path != null) SettingsStore.update { it.copy(avatarStyle = AvatarStyle.CUSTOM, customAvatarPath = path) }
        }
    }

    CompositionLocalProvider(LocalContactNav provides contactNav) {
    Box(Modifier.fillMaxSize().themedBackground()) {
    // ---- Fő felület: névjegylista ----
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, "Továbbiak", tint = MaterialTheme.colorScheme.onBackground)
                }
                hu.flowcontacts.ui.FlowMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    glass = settings.navStyle == NavStyle.GLASS || settings.addButton == AddButtonStyle.GLASS,
                ) {
                    hu.flowcontacts.ui.FlowMenuItem("Új névjegy") {
                        menuOpen = false
                        routes += ContactRoute.Edit(null, null)
                    }
                    hu.flowcontacts.ui.FlowMenuItem("Beállítások") {
                        menuOpen = false
                        showSettings = true
                    }
                }
            }
        }

        if (!hasPermission) PermissionBanner { permLauncher.launch(permissions) }

        // közös téma: az alsó sáv stílusát is a téma adja
        // A téma a sáv formáját adja; a sima sávos témáknál a tartalom (szöveg / ikonok / ikon + szöveg)
        // a felhasználó beállítását követi. A lebegő és az üveg témák megtartják a saját formájukat.
        val navStyle = hu.flowcontacts.ui.LocalThemeSpec.current?.let { sp ->
            val t = runCatching { NavStyle.valueOf(sp.navStyle) }.getOrNull()
            val own = settings.navStyle
            when {
                t == null -> own
                t == NavStyle.GLASS || t == NavStyle.FLOATING -> t
                own == NavStyle.GLASS || own == NavStyle.FLOATING -> t
                else -> own
            }
        } ?: settings.navStyle
        val floating = navStyle == NavStyle.FLOATING || navStyle == NavStyle.GLASS
        val navOverlay = if (floating) (if (navStyle == NavStyle.GLASS) 88.dp else 76.dp) else 0.dp
        val hazeState = remember { HazeState() }
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(
                // a lista alja a lebegő sáv és az „Új névjegy” gomb fölé is felgörgethető legyen
                LocalNavOverlay provides navOverlay + 72.dp,
                LocalHazeState provides hazeState,
            ) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { tabTransition(settings.tabAnimation, initialState, targetState) },
                    label = "tabs",
                    modifier = Modifier.fillMaxSize().hazeSource(hazeState),
                ) { t ->
                    if (t == 0) {
                        ContactsScreen(
                            contacts,
                            showFavorites = settings.showFavorites,
                            favoritesView = settings.favoritesView,
                            favoriteTap = settings.favoriteTap,
                            favoritesOrder = settings.favoritesOrder,
                            swipeEnabled = settings.swipeActions,
                            onFavoritesViewChange = { v -> SettingsStore.update { it.copy(favoritesView = v) } },
                            onFavoritesOrderChange = { ids -> SettingsStore.update { it.copy(favoritesOrder = ids) } },
                            onChanged = { permTick++ },
                            openDetailOnTap = true,
                        )
                    } else {
                        FavoritesTabScreen(
                            contacts,
                            favoritesView = settings.favoritesView,
                            favoriteTap = settings.favoriteTap,
                            favoritesOrder = settings.favoritesOrder,
                            swipeEnabled = settings.swipeActions,
                            onFavoritesViewChange = { v -> SettingsStore.update { it.copy(favoritesView = v) } },
                            onFavoritesOrderChange = { ids -> SettingsStore.update { it.copy(favoritesOrder = ids) } },
                            onChanged = { permTick++ },
                        )
                    }
                }
                // „Új névjegy” gomb a beállított stílusban (a lebegő sáv fölött)
                AddButton(
                    style = settings.addButton,
                    modifier = Modifier
                        .align(if (settings.addButton == AddButtonStyle.DEFAULT) Alignment.BottomEnd else Alignment.BottomCenter)
                        .padding(bottom = navOverlay),
                ) { routes += ContactRoute.Edit(null, null) }
            }
            // Lebegő navigáció a tartalom fölött; a HazeState-tel valóban elmossa a mögötte lévő listát
            if (floating) {
                Box(Modifier.align(Alignment.BottomCenter)) {
                    CompositionLocalProvider(LocalHazeState provides hazeState) {
                        BottomTabs(tab, navStyle, animate = settings.tabAnimation != TabAnimation.NONE, onSelect = { tab = it })
                    }
                }
            }
        }
        if (!floating) BottomTabs(tab, navStyle, animate = settings.tabAnimation != TabAnimation.NONE, onSelect = { tab = it })
    }

    // ---- Beállítások: jobbról becsúszó réteg ----
    AnimatedVisibility(
        visible = showSettings,
        enter = slideInHorizontally(tween(300)) { it } + fadeIn(tween(200)),
        exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(200)),
    ) {
        OverlayPage {
            SettingsScreen(
                settings = settings,
                isDefaultDialer = true,
                versionName = BuildConfig.VERSION_NAME,
                onChange = { SettingsStore.update(it) },
                onRequestDefault = {},
                onBack = { showSettings = false },
                emailApps = emailApps,
                onPickDefaultAvatar = {
                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
            )
        }
    }

    // ---- Névjegy-oldalak: veremszerű, animált navigáció ----
    AnimatedContent(
        targetState = routes.size to routes.lastOrNull(),
        transitionSpec = {
            val push = targetState.first >= initialState.first
            val t = if (push) {
                (slideInHorizontally(tween(300)) { it } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it / 5 } + fadeOut(tween(250)))
            } else {
                (slideInHorizontally(tween(300)) { -it / 5 } + fadeIn(tween(250))) togetherWith
                    (slideOutHorizontally(tween(280)) { it } + fadeOut(tween(220)))
            }
            t.targetContentZIndex = if (push) 1f else 0f
            t
        },
        contentKey = { it.second },
        label = "contactRoutes",
        modifier = Modifier.fillMaxSize(),
    ) { (_, r) ->
        when (r) {
            null -> Box(Modifier.fillMaxSize())
            is ContactRoute.Detail -> OverlayPage {
                ContactDetailRoute(
                    contactId = r.contactId,
                    reloadTick = contactReload,
                    onBack = { if (routes.isNotEmpty()) routes.removeAt(routes.lastIndex) },
                    onEdit = { routes += ContactRoute.Edit(r.contactId, null) },
                    onDeleted = { routes.clear(); permTick++ },
                    onChanged = { permTick++ },
                )
            }
            is ContactRoute.Edit -> OverlayPage {
                ContactEditRoute(
                    contactId = r.contactId,
                    prefillNumber = r.prefillNumber,
                    onCancel = { if (routes.isNotEmpty()) routes.removeAt(routes.lastIndex) },
                    onSaved = { newId ->
                        if (routes.isNotEmpty()) routes.removeAt(routes.lastIndex)
                        permTick++
                        contactReload++
                        if (r.contactId == null && newId != null) routes += ContactRoute.Detail(newId)
                    },
                )
            }
        }
    }
    }
    }
}

/** Teljes képernyős, átlátszatlan réteg (beállítások, névjegy-oldalak). */
@Composable
private fun OverlayPage(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .themedBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) { content() }
}

/** „Új névjegy” gomb a beállított stílusban (a FlowMessage „Új üzenet” gombjának mintájára). */
@Composable
private fun AddButton(style: AddButtonStyle, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val icon = Icons.Outlined.PersonAdd
    when (style) {
        AddButtonStyle.DEFAULT -> Box(
            modifier
                .padding(end = 22.dp, bottom = 22.dp)
                .size(60.dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(primary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, "Új névjegy", tint = Color.White, modifier = Modifier.size(26.dp)) }

        AddButtonStyle.GLASS -> Row(
            modifier
                .padding(bottom = 14.dp)
                .glass(CircleShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, "Új névjegy", tint = primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Új névjegy", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Normal)
        }

        else -> {
            val colored = style == AddButtonStyle.FLOAT_ICON_COLOR || style == AddButtonStyle.FLOAT_ICON_TEXT_COLOR
            val withText = style == AddButtonStyle.FLOAT_ICON_TEXT || style == AddButtonStyle.FLOAT_ICON_TEXT_COLOR
            val fg = if (colored) Color.White else primary
            Box(
                modifier
                    .padding(bottom = 14.dp)
                    .raised(30.dp, blur = 14.dp, offsetY = 6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = if (LocalDepth.current) 0.96f else 0.78f))
                    .convexIfDepth()
                    .border(0.7.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f), CircleShape)
                    .padding(5.dp),
            ) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(if (colored) primary else Color.Transparent)
                        .then(if (colored) Modifier.convexIfDepth(2.5f) else Modifier)
                        .clickable(onClick = onClick)
                        .padding(horizontal = if (withText) 22.dp else 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, "Új névjegy", tint = fg, modifier = Modifier.size(if (withText) 20.dp else 24.dp))
                    if (withText) {
                        Spacer(Modifier.width(10.dp))
                        Text("Új névjegy", color = fg, fontSize = 15.sp, fontWeight = FontWeight.Normal)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(onClick: () -> Unit) {
    Column(
        Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .surfaceCard(OneUi.CardRadius)
            .padding(20.dp)
    ) {
        Text("Hozzáférés a névjegyekhez", fontSize = 16.sp, fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text("A névjegyek megjelenítéséhez és szerkesztéséhez engedély szükséges.",
            fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick, modifier = Modifier.align(Alignment.End)) { Text("Engedélyezés") }
    }
}
