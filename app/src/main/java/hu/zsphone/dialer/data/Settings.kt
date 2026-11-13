package hu.zsphone.dialer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class NavStyle { TEXT, ICONS, ICONS_AND_TEXT }
enum class TabAnimation { NONE, SLIDE, FADE }
enum class FavoritesView { LIST, GRID }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val navStyle: NavStyle = NavStyle.TEXT,
    val tabAnimation: TabAnimation = TabAnimation.SLIDE,
    val showFavorites: Boolean = true,
    val favoritesView: FavoritesView = FavoritesView.GRID,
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
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_state.value)
        _state.value = s
        prefs?.edit()
            ?.putString("theme", s.themeMode.name)
            ?.putString("nav", s.navStyle.name)
            ?.putString("anim", s.tabAnimation.name)
            ?.putBoolean("fav_show", s.showFavorites)
            ?.putString("fav_view", s.favoritesView.name)
            ?.apply()
    }

    private inline fun <reified E : Enum<E>> SharedPreferences.enum(key: String, def: E): E =
        getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def
}
