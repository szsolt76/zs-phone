package hu.zsphone.dialer.data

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
/** Mi történjen a spamnek ítélt bejövő hívással. */
enum class SpamAction(val label: String) {
    SILENCE("Némítás – csendben csörög, felveheted"),
    BLOCK("Szűrés – nem csörög, a naplóba kerül"),
    REJECT("Elutasítás – a hívó foglalt jelzést kap"),
}

enum class AnswerStyle(val label: String) {
    SWIPE("Elhúzás bármerre (Samsung-stílus)"),
    TAP("Koppintás a gombra"),
    FLICK_UP("Pöccintés felfelé (Huawei-stílus)"),
    DRAG_TO_TARGET("Kör ráhúzása a gombra (Asus-stílus)"),
}

enum class InCallPhoto { ICON, SMALL, LARGE, FULLSCREEN, HALF }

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
    /** Vétlen érintés elleni védelem: zsebben / fülnél le van tiltva az érintés a hívásképernyőn. */
    val touchGuard: Boolean = true,
    /** Az érintésvédő réteg sötétítése 0–100 % (0 = teljesen átlátszó). */
    val touchGuardDim: Int = 0,
    /** Üveg (Liquid Glass) gombok a tárcsázón. */
    val glassButtons: Boolean = false,
    /** Üveg (Liquid Glass) hívásképernyő. */
    val inCallGlass: Boolean = false,
    /** Üveg-elmosás erőssége 0–100. */
    val glassBlur: Int = 60,
    /** Térhatású (3D) megjelenés: lebegő mezők, domború ikonok. */
    val depth: Boolean = true,
    /** A kedvencek ikonjainak formája. */
    val iconShape: hu.zsphone.dialer.ui.IconShape = hu.zsphone.dialer.ui.IconShape.CIRCLE,
    /** A hívás- és a csörgésképernyő testreszabott stílusa (témák, háttér, gombok, profilkép). */
    val callStyle: CallStyle = CallStyle(),
    val answerStyle: AnswerStyle = AnswerStyle.SWIPE,
    /** Spamszűrés főkapcsoló. */
    val spamFilter: Boolean = true,
    val spamAction: SpamAction = SpamAction.BLOCK,
    /** Rejtett (szám nélküli) hívások szűrése. */
    val spamHidden: Boolean = true,
    /** Csak a névjegyekben szereplők hívhatnak. */
    val spamContactsOnly: Boolean = false,
    /** Külföldi (nem +36) számok szűrése. */
    val spamForeign: Boolean = false,
    /** Tiltott előtagok (pl. „06 90”, „+44 70”). */
    val spamPrefixes: List<String> = emptyList(),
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
            touchGuard = p.getBoolean("touch_guard", true),
            touchGuardDim = p.getInt("touch_guard_dim", 0),
            glassButtons = p.getBoolean("glass_buttons", false),
            inCallGlass = p.getBoolean("incall_glass", false),
            glassBlur = p.getInt("glass_blur", 60),
            depth = p.getBoolean("depth", true),
            iconShape = p.enum("icon_shape", hu.zsphone.dialer.ui.IconShape.CIRCLE),
            answerStyle = p.enum("answer_style", AnswerStyle.SWIPE),
            spamFilter = p.getBoolean("spam_filter", true),
            spamAction = p.enum("spam_action", SpamAction.BLOCK),
            spamHidden = p.getBoolean("spam_hidden", true),
            spamContactsOnly = p.getBoolean("spam_contacts_only", false),
            spamForeign = p.getBoolean("spam_foreign", false),
            spamPrefixes = p.getString("spam_prefixes", "").orEmpty().split('\n').filter { it.isNotBlank() },
        ).let { st ->
            st.copy(callStyle = CallStyle.fromJson(p.getString("call_style", null)) ?: CallStyle.fromLegacy(st.inCallPhoto, st.inCallGlass))
        }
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
            ?.putBoolean("touch_guard", s.touchGuard)
            ?.putInt("touch_guard_dim", s.touchGuardDim)
            ?.putBoolean("glass_buttons", s.glassButtons)
            ?.putBoolean("incall_glass", s.inCallGlass)
            ?.putInt("glass_blur", s.glassBlur)
            ?.putBoolean("depth", s.depth)
            ?.putString("icon_shape", s.iconShape.name)
            ?.putString("answer_style", s.answerStyle.name)
            ?.putString("call_style", s.callStyle.toJson())
            ?.putBoolean("spam_filter", s.spamFilter)
            ?.putString("spam_action", s.spamAction.name)
            ?.putBoolean("spam_hidden", s.spamHidden)
            ?.putBoolean("spam_contacts_only", s.spamContactsOnly)
            ?.putBoolean("spam_foreign", s.spamForeign)
            ?.putString("spam_prefixes", s.spamPrefixes.joinToString("\n"))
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
