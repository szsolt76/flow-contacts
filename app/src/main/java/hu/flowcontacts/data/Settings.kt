package hu.flowcontacts.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class NavStyle { TEXT, ICONS, ICONS_AND_TEXT, FLOATING, GLASS }
enum class TabAnimation { NONE, SLIDE, FADE }
enum class FavoritesView { LIST, GRID, FRAME, CARD }
enum class FavoriteTap { EXPAND, CALL, MESSAGE, DETAILS }
enum class StartScreen { KEYPAD, RECENTS, CONTACTS, LAST }
/** Színséma (kiemelőszín) – világos és sötét változat. DYNAMIC = háttérkép alapján (Android 12+). */
enum class AccentColor(val light: Long, val dark: Long, val label: String) {
    BLUE(0xFF0A7CFF, 0xFF3E91FF, "Kék"),
    GREEN(0xFF15965A, 0xFF3CC57A, "Zöld"),
    PURPLE(0xFF7C5CFF, 0xFF9D85FF, "Lila"),
    PINK(0xFFE0457B, 0xFFFF6E9C, "Rózsa"),
    ORANGE(0xFFE86F00, 0xFFFF9A3C, "Narancs"),
    TEAL(0xFF00897B, 0xFF2EC4B6, "Türkiz"),
    GRAPHITE(0xFF4A5568, 0xFFA7B3C6, "Grafit"),
    DYNAMIC(0xFF0A7CFF, 0xFF3E91FF, "Háttérkép"),
}

/** Kép nélküli névjegyek megjelenése. */
enum class AvatarStyle { INITIAL, ICON, CUSTOM }

/** Billentyűhang a tárcsázón. SYSTEM = a telefon „Tárcsázási hangok” beállítása + csengőmód szerint. */
enum class KeypadTone { SYSTEM, ON, OFF }

/** Bejövő hívás fogadásának módja. */
enum class AnswerStyle(val label: String) {
    SWIPE("Elhúzás bármerre (Samsung-stílus)"),
    TAP("Koppintás a gombra"),
    FLICK_UP("Pöccintés felfelé (Huawei-stílus)"),
    DRAG_TO_TARGET("Kör ráhúzása a gombra (Asus-stílus)"),
}

enum class InCallPhoto { ICON, SMALL, LARGE, FULLSCREEN, HALF }

/** Az „Új névjegy” gomb megjelenése (a FlowMessage „Új üzenet” gombjának mintájára). */
enum class AddButtonStyle(val label: String) {
    DEFAULT("Alapértelmezett"),
    FLOAT_ICON("Lebegő ikon"),
    FLOAT_ICON_TEXT("Lebegő ikon és szöveg"),
    FLOAT_ICON_COLOR("Lebegő ikon, színes"),
    FLOAT_ICON_TEXT_COLOR("Lebegő ikon és szöveg, színes"),
    GLASS("Üveg (Liquid Glass)"),
}

/** Indításkor megnyíló lap a Névjegyek appban. */
enum class ContactsStart(val label: String) {
    CONTACTS("Névjegyek"),
    FAVORITES("Kedvencek"),
    LAST("Utoljára használt"),
}

data class AppSettings(
    /** Közös téma a három appban („CUSTOM” = egyedi beállítások). */
    val flowTheme: String = "CUSTOM",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val navStyle: NavStyle = NavStyle.TEXT,
    val tabAnimation: TabAnimation = TabAnimation.SLIDE,
    val showFavorites: Boolean = true,
    val favoritesView: FavoritesView = FavoritesView.GRID,
    val favoriteTap: FavoriteTap = FavoriteTap.EXPAND,
    val favoritesOrder: List<Long> = emptyList(),
    val swipeActions: Boolean = true,
    val startScreen: StartScreen = StartScreen.KEYPAD,
    val lastTab: Int = 0,
    val inCallPhoto: InCallPhoto = InCallPhoto.SMALL,
    val accent: AccentColor = AccentColor.BLUE,
    val avatarStyle: AvatarStyle = AvatarStyle.INITIAL,
    val customAvatarPath: String? = null,
    /** Levelezőalkalmazás csomagneve; null = mindig kérdezzen. */
    val emailPackage: String? = null,
    /** A kijelző legmagasabb frissítési gyakoriságának kérése (pl. 120 Hz). */
    val highRefreshRate: Boolean = true,
    val keypadTone: KeypadTone = KeypadTone.SYSTEM,
    val keypadHaptic: Boolean = true,
    /** Hívás végén az app a háttérbe kerül (nem zárul be). */
    val hideAfterCall: Boolean = false,
    /** Üveg (Liquid Glass) gombok a tárcsázón. */
    val glassButtons: Boolean = false,
    /** Üveg (Liquid Glass) hívásképernyő. */
    val inCallGlass: Boolean = false,
    /** Üveg-elmosás erőssége 0–100. */
    val glassBlur: Int = 60,
    /** Térhatású (3D) megjelenés: lebegő mezők, domború ikonok. */
    val depth: Boolean = true,
    /** A kedvencek ikonjainak formája. */
    val iconShape: hu.flowcontacts.ui.IconShape = hu.flowcontacts.ui.IconShape.CIRCLE,
    val answerStyle: AnswerStyle = AnswerStyle.SWIPE,
    val addButton: AddButtonStyle = AddButtonStyle.DEFAULT,
    val contactsStart: ContactsStart = ContactsStart.CONTACTS,
)

/** Egyszerű, SharedPreferences-alapú beállítástároló, StateFlow-val a felület felé. */
object SettingsStore {
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(AppSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs = p
        _state.value = AppSettings(
            themeMode = p.enum("theme", ThemeMode.SYSTEM),
            navStyle = p.enum("nav", NavStyle.TEXT),
            tabAnimation = p.enum("anim", TabAnimation.SLIDE),
            showFavorites = p.getBoolean("fav_show", true),
            favoritesView = p.enum("fav_view", FavoritesView.GRID),
            favoriteTap = p.enum("fav_tap2", FavoriteTap.EXPAND),
            favoritesOrder = p.getString("fav_order", "").orEmpty()
                .split(',').mapNotNull { it.toLongOrNull() },
            swipeActions = p.getBoolean("swipe", true),
            flowTheme = p.getString("flow_theme", "CUSTOM") ?: "CUSTOM",
            startScreen = p.enum("start", StartScreen.KEYPAD),
            lastTab = p.getInt("last_tab", 0),
            inCallPhoto = p.enum("incall_photo", InCallPhoto.SMALL),
            accent = p.enum("accent", AccentColor.BLUE),
            avatarStyle = p.enum("avatar_style", AvatarStyle.INITIAL),
            customAvatarPath = p.getString("avatar_path", null),
            emailPackage = p.getString("email_pkg", null),
            highRefreshRate = p.getBoolean("high_refresh", true),
            keypadTone = p.enum("keypad_tone", KeypadTone.SYSTEM),
            keypadHaptic = p.getBoolean("keypad_haptic", true),
            hideAfterCall = p.getBoolean("hide_after_call", false),
            glassButtons = p.getBoolean("glass_buttons", false),
            inCallGlass = p.getBoolean("incall_glass", false),
            glassBlur = p.getInt("glass_blur", 60),
            depth = p.getBoolean("depth", true),
            iconShape = p.enum("icon_shape", hu.flowcontacts.ui.IconShape.CIRCLE),
            answerStyle = p.enum("answer_style", AnswerStyle.SWIPE),
            addButton = p.enum("add_btn", AddButtonStyle.DEFAULT),
            contactsStart = p.enum("contacts_start", ContactsStart.CONTACTS),
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_state.value)
        if (s == _state.value) return
        _state.value = s
        prefs?.edit()
            ?.putString("theme", s.themeMode.name)
            ?.putString("nav", s.navStyle.name)
            ?.putString("anim", s.tabAnimation.name)
            ?.putBoolean("fav_show", s.showFavorites)
            ?.putString("fav_view", s.favoritesView.name)
            ?.putString("fav_tap2", s.favoriteTap.name)
            ?.putString("fav_order", s.favoritesOrder.joinToString(","))
            ?.putBoolean("swipe", s.swipeActions)
            ?.putString("flow_theme", s.flowTheme)
            ?.putString("start", s.startScreen.name)
            ?.putInt("last_tab", s.lastTab)
            ?.putString("incall_photo", s.inCallPhoto.name)
            ?.putString("accent", s.accent.name)
            ?.putString("avatar_style", s.avatarStyle.name)
            ?.putString("avatar_path", s.customAvatarPath)
            ?.putString("email_pkg", s.emailPackage)
            ?.putBoolean("high_refresh", s.highRefreshRate)
            ?.putString("keypad_tone", s.keypadTone.name)
            ?.putBoolean("keypad_haptic", s.keypadHaptic)
            ?.putBoolean("hide_after_call", s.hideAfterCall)
            ?.putBoolean("glass_buttons", s.glassButtons)
            ?.putBoolean("incall_glass", s.inCallGlass)
            ?.putInt("glass_blur", s.glassBlur)
            ?.putBoolean("depth", s.depth)
            ?.putString("icon_shape", s.iconShape.name)
            ?.putString("answer_style", s.answerStyle.name)
            ?.putString("add_btn", s.addButton.name)
            ?.putString("contacts_start", s.contactsStart.name)
            ?.apply()
    }

    private inline fun <reified E : Enum<E>> SharedPreferences.enum(key: String, def: E): E =
        getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def
}

/** Kedvencek sorba rendezése a mentett sorrend szerint; az újak a végére kerülnek. */
fun List<Contact>.orderedFavorites(order: List<Long>): List<Contact> {
    val fav = filter { it.starred }
    val idx = order.withIndex().associate { it.value to it.index }
    return fav.sortedWith(compareBy<Contact> { idx[it.id] ?: Int.MAX_VALUE }.thenBy { it.name })
}
