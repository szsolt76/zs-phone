package hu.zsphone.dialer.ui.screens

import androidx.compose.material.icons.filled.Style
import hu.zsphone.dialer.ui.themedBackground
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.RingVolume
import hu.zsphone.dialer.ui.LocalDepth
import hu.zsphone.dialer.ui.raisedField
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.runtime.collectAsState
import hu.zsphone.dialer.data.QuickShortcuts
import hu.zsphone.dialer.data.ShortcutAction
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Slider
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import dev.chrisbanes.haze.hazeSource
import hu.zsphone.dialer.ui.glass
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.AccentColor
import hu.zsphone.dialer.data.AppSettings
import hu.zsphone.dialer.data.AvatarStyle
import hu.zsphone.dialer.data.EmailApp
import hu.zsphone.dialer.data.FavoriteTap
import hu.zsphone.dialer.data.FavoritesView
import hu.zsphone.dialer.data.InCallPhoto
import hu.zsphone.dialer.data.KeypadTone
import hu.zsphone.dialer.data.AnswerStyle
import hu.zsphone.dialer.data.NavStyle
import hu.zsphone.dialer.data.StartScreen
import hu.zsphone.dialer.data.TabAnimation
import hu.zsphone.dialer.data.ThemeMode
import hu.zsphone.dialer.ui.LocalNavOverlay
import hu.zsphone.dialer.ui.theme.OneUi

private enum class Page(val title: String) {
    MAIN("Beállítások"),
    FLOW_THEMES("Témák"),
    APPEARANCE("Megjelenés"),
    CONTACTS("Névjegyek és kedvencek"),
    CALLS("Hívások"),
    SPAM("Spam és tiltás"),
    CALL_THEMES("Hívás- és csörgésképernyő"),
    CALL_SCREEN("Hívásképernyő"),
    RING_SCREEN("Csörgésképernyő"),
    SHORTCUTS("Gyorsfunkciók az ikonon"),
    ABOUT("Névjegy"),
}

// Kategória-színek (One UI 7/8 beállítások stílusában)
private val Purple = Color(0xFF7C5CFF)
private val Orange = Color(0xFFFF9F1C)
private val Green = Color(0xFF21B45B)
private val Gray = Color(0xFF8E8E93)

private val THEME_LABELS = listOf("Rendszer", "Világos", "Sötét")
private val NAV_LABELS = listOf("Szöveg", "Ikonok", "Ikon és szöveg", "Lebegő sáv", "Üveg sáv")
private val ANIM_LABELS = listOf("Nincs", "Csúsztatás", "Áttűnés")
private val START_LABELS = listOf("Billentyűzet", "Előzmények", "Névjegyek", "Utoljára használt")
private val FAV_VIEW_LABELS = listOf("Lista", "Ikonok", "Keretben (One UI 9)", "Kártya (kitöltött kép)")
private val FAV_TAP_LABELS = listOf("Műveletek lenyitása", "Hívás", "Üzenet", "Névjegy adatai")
private val KEYPAD_TONE_LABELS = listOf("Rendszer szerint", "Bekapcsolva", "Kikapcsolva (néma)")
private val AVATAR_LABELS = listOf("Kezdőbetű", "Általános ikon", "Saját kép")
private val PHOTO_LABELS = listOf("Csak ikon", "Kis kép", "Nagy kép", "Teljes képernyő", "Félképernyős, átmenetes")

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isDefaultDialer: Boolean,
    versionName: String,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onRequestDefault: () -> Unit,
    onBack: () -> Unit,
    fullScreenAllowed: Boolean = true,
    onOpenFullScreen: () -> Unit = {},
    initialPage: String = "MAIN",
    onPickDefaultAvatar: () -> Unit = {},
    emailApps: List<EmailApp> = emptyList(),
) {
    var pageName by rememberSaveable { mutableStateOf(initialPage) }
    val page = Page.valueOf(pageName)
    val shortcuts by QuickShortcuts.state.collectAsState()
    BackHandler(enabled = page != Page.MAIN) { pageName = (if (page == Page.FLOW_THEMES) Page.APPEARANCE else Page.MAIN).name }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != Page.MAIN && !(initialState == Page.FLOW_THEMES && targetState == Page.APPEARANCE)
            val dir = if (forward) 1 else -1
            (slideInHorizontally(tween(260)) { it * dir / 4 } + fadeIn(tween(260))) togetherWith
                (slideOutHorizontally(tween(260)) { -it * dir / 4 } + fadeOut(tween(160)))
        },
        label = "settings",
    ) { p ->
        PageScaffold(
            title = p.title,
            onBack = { if (p == Page.MAIN) onBack() else pageName = (if (p == Page.FLOW_THEMES) Page.APPEARANCE else Page.MAIN).name },
        ) {
            when (p) {
                Page.MAIN -> {
                    item {
                        AppHeader(versionName, isDefaultDialer) { pageName = Page.ABOUT.name }
                    }
                    if (!isDefaultDialer || !fullScreenAllowed) {
                        item {
                            Group {
                                if (!isDefaultDialer) {
                                    NavRow(Icons.Filled.Call, Color(0xFFE53935), "Legyen alapértelmezett telefonalkalmazás",
                                        "A hívások kezeléséhez szükséges", onClick = onRequestDefault)
                                }
                                if (!fullScreenAllowed) {
                                    if (!isDefaultDialer) Divider()
                                    NavRow(Icons.Filled.Info, Color(0xFFE53935), "Hívás zárolt képernyőn",
                                        "Teljes képernyős értesítés engedélyezése", onClick = onOpenFullScreen)
                                }
                            }
                        }
                    }
                    item {
                        Group {
                            NavRow(Icons.Filled.Palette, Purple, "Megjelenés",
                                (hu.zsphone.dialer.ui.FlowTheme.of(settings.flowTheme).let { t -> if (t == hu.zsphone.dialer.ui.FlowTheme.CUSTOM) "" else "${t.label} · " }) + "${THEME_LABELS[settings.themeMode.ordinal]} téma · ${settings.accent.label} · ${NAV_LABELS[settings.navStyle.ordinal]}") {
                                pageName = Page.APPEARANCE.name
                            }
                            Divider()
                            NavRow(Icons.Filled.Star, Orange, "Névjegyek és kedvencek",
                                if (settings.swipeActions) "Elhúzás bekapcsolva · ${FAV_VIEW_LABELS[settings.favoritesView.ordinal]} nézet"
                                else "${FAV_VIEW_LABELS[settings.favoritesView.ordinal]} nézet") {
                                pageName = Page.CONTACTS.name
                            }
                            Divider()
                            NavRow(Icons.Filled.Call, Green, "Hívások",
                                (if (settings.keypadTone == KeypadTone.OFF) "Néma billentyűk · " else "") + "Fogadás, billentyűzet, hívás vége") {
                                pageName = Page.CALLS.name
                            }
                            Divider()
                            NavRow(Icons.Filled.Shield, Color(0xFFE24040), "Spam és tiltás",
                                if (!settings.spamFilter) "Kikapcsolva" else SPAM_ACTION_SHORT[settings.spamAction.ordinal]) {
                                pageName = Page.SPAM.name
                            }
                            Divider()
                            NavRow(Icons.Filled.PhoneInTalk, Color(0xFF00A6B4), "Hívásképernyő", "Háttér, profilkép, gombok") {
                                pageName = Page.CALL_SCREEN.name
                            }
                            Divider()
                            NavRow(Icons.Filled.RingVolume, Color(0xFFEC6EA0), "Csörgésképernyő", "Háttér, profilkép, fogadó gomb, gyors gombok") {
                                pageName = Page.RING_SCREEN.name
                            }
                            Divider()
                            NavRow(Icons.Filled.TouchApp, Color(0xFF3E91FF), "Gyorsfunkciók az ikonon",
                                if (shortcuts.isEmpty()) "Nincs beállítva" else shortcuts.joinToString(", ") { it.name }) {
                                pageName = Page.SHORTCUTS.name
                            }
                        }
                    }
                    item {
                        Group {
                            NavRow(Icons.Filled.Info, Gray, "Névjegy", "FlowPhone $versionName") { pageName = Page.ABOUT.name }
                        }
                    }
                }

                Page.FLOW_THEMES -> {
                    item {
                        Text(
                            "A téma egyszerre változtatja meg a FlowPhone, a FlowContacts és a FlowMessage megjelenését: hátteret, színeket, " +
                                "a tárcsázó és a hívásképernyő gombjait, az alsó sávot és az üzenetbuborékokat. Az „Egyedi” a saját beállításaidat használja.",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                        )
                    }
                    hu.zsphone.dialer.ui.FlowTheme.entries.chunked(2).forEach { row ->
                        item {
                            val ctx = androidx.compose.ui.platform.LocalContext.current
                            hu.zsphone.dialer.ui.ThemeGridRow(row, hu.zsphone.dialer.ui.FlowTheme.of(settings.flowTheme)) { t ->
                                onChange { it.copy(flowTheme = t.name) }
                                hu.zsphone.dialer.ui.ThemeSync.broadcast(ctx, t)
                            }
                        }
                    }
                    item {
                        Group {
                            NavRow(Icons.Filled.Wallpaper, Color(0xFFE86F00), "Hívás- és csörgésképernyő", "Saját hívásképernyő-témák az „Egyedi” módhoz") {
                                pageName = Page.CALL_THEMES.name
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }

                Page.APPEARANCE -> {
                    item {
                        Group {
                            NavRow(Icons.Filled.Wallpaper, Color(0xFFE86F00), "Témák",
                                hu.zsphone.dialer.ui.FlowTheme.of(settings.flowTheme).let { t -> if (t == hu.zsphone.dialer.ui.FlowTheme.CUSTOM) "Egyedi – a saját beállításaid" else "${t.label} · mindhárom appra" }) {
                                pageName = Page.FLOW_THEMES.name
                            }
                        }
                    }
                    section("Világos vagy sötét")
                    item {
                        Group(padding = PaddingValues(14.dp)) {
                            ThemePicker(settings.themeMode) { m -> onChange { it.copy(themeMode = m) } }
                        }
                    }
                    section("Színséma")
                    item {
                        Group(padding = PaddingValues(vertical = 14.dp, horizontal = 8.dp)) {
                            AccentPicker(settings.accent) { a -> onChange { it.copy(accent = a) } }
                        }
                    }
                    radioSection("Kép nélküli névjegyek", AVATAR_LABELS, settings.avatarStyle.ordinal) { i ->
                        val style = AvatarStyle.entries[i]
                        if (style == AvatarStyle.CUSTOM && settings.customAvatarPath == null) onPickDefaultAvatar()
                        else onChange { it.copy(avatarStyle = style) }
                    }
                    item {
                        Group {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onPickDefaultAvatar)
                                    .padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                hu.zsphone.dialer.ui.Avatar("Minta", "minta", 44.dp)
                                Spacer(Modifier.width(16.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Saját kép kiválasztása", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        if (settings.customAvatarPath != null) "Kép beállítva – koppints a cseréhez"
                                        else "Galériából, kép nélküli névjegyekhez",
                                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    section("App ikon")
                    item {
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        Group {
                            hu.zsphone.dialer.ui.AppIconPicker {
                                // az ikoncsere után a gyorsfunkciókat újra közzé kell tenni az új ikonhoz
                                Thread { hu.zsphone.dialer.data.QuickShortcuts.publish(ctx.applicationContext) }.start()
                            }
                        }
                    }
                    section("Térhatás")
                    item {
                        Group {
                            SwitchRow("3D megjelenés", "Lebegő, árnyékolt mezők és domború ikonok",
                                settings.depth) { v -> onChange { it.copy(depth = v) } }
                        }
                    }
                    section("Üveg-hatás (Liquid Glass)")
                    item {
                        Group {
                            BlurSlider(settings.glassBlur) { v -> onChange { it.copy(glassBlur = v) } }
                            Divider()
                            SwitchRow("Üveg gombok", "Kerek, áttetsző tárcsázó billentyűk fényes peremmel",
                                settings.glassButtons) { v -> onChange { it.copy(glassButtons = v) } }
                            Divider()
                            SwitchRow("Üveg hívásképernyő", "Elmosott háttér és üveg vezérlőgombok hívás közben",
                                settings.inCallGlass) { v -> onChange { it.copy(inCallGlass = v) } }
                        }
                    }
                    section("Teljesítmény")
                    item {
                        Group {
                            SwitchRow(
                                "Folyamatos görgetés (120 Hz)",
                                "A kijelző legmagasabb frissítési gyakoriságát használja",
                                settings.highRefreshRate,
                            ) { v -> onChange { it.copy(highRefreshRate = v) } }
                        }
                    }
                    choiceGroup("Navigáció") {
                        choice("Alsó navigáció", NAV_LABELS, settings.navStyle.ordinal) { i ->
                            onChange { it.copy(navStyle = NavStyle.entries[i]) }
                        }
                        choice("Lapváltási animáció", ANIM_LABELS, settings.tabAnimation.ordinal) { i ->
                            onChange { it.copy(tabAnimation = TabAnimation.entries[i]) }
                        }
                        choice("Indításkor megnyíló lap", START_LABELS, settings.startScreen.ordinal) { i ->
                            onChange { it.copy(startScreen = StartScreen.entries[i]) }
                        }
                    }
                }

                Page.CONTACTS -> {
                    section("Gesztusok")
                    item {
                        Group {
                            SwitchRow("Elhúzás híváshoz és üzenethez", "Jobbra húzva hív, balra húzva üzenetet ír",
                                settings.swipeActions) { v -> onChange { it.copy(swipeActions = v) } }
                        }
                    }
                    section("Kedvencek")
                    item {
                        Group {
                            SwitchRow("Kedvencek megjelenítése", "A Névjegyek lap tetején", settings.showFavorites) { v ->
                                onChange { it.copy(showFavorites = v) }
                            }
                        }
                    }
                    if (settings.showFavorites) {
                        choiceGroup() {
                            choice("Nézet", FAV_VIEW_LABELS, settings.favoritesView.ordinal) { i ->
                                onChange { it.copy(favoritesView = FavoritesView.entries[i]) }
                            }
                            choice("Ikon formája", hu.zsphone.dialer.ui.IconShape.entries.map { it.label }, settings.iconShape.ordinal) { i ->
                                onChange { it.copy(iconShape = hu.zsphone.dialer.ui.IconShape.entries[i]) }
                            }
                            choice("Kedvenc érintésekor", FAV_TAP_LABELS, settings.favoriteTap.ordinal) { i ->
                                onChange { it.copy(favoriteTap = FavoriteTap.entries[i]) }
                            }
                        }
                    }
                    val emailLabels = listOf("Mindig kérdezzen") + emailApps.map { it.label }
                    val emailSel = emailApps.indexOfFirst { it.pkg == settings.emailPackage }.let { if (it < 0) 0 else it + 1 }
                    radioSection("E-mail küldése ezzel", emailLabels, emailSel) { i ->
                        onChange { it.copy(emailPackage = if (i == 0) null else emailApps[i - 1].pkg) }
                    }
                }

                Page.CALLS -> {
                    choiceGroup() {
                        choice("Hívás fogadása", AnswerStyle.entries.map { it.label }, settings.answerStyle.ordinal) { i ->
                            onChange { it.copy(answerStyle = AnswerStyle.entries[i]) }
                        }
                        choice("Billentyűhang a tárcsázón", KEYPAD_TONE_LABELS, settings.keypadTone.ordinal) { i ->
                            onChange { it.copy(keypadTone = KeypadTone.entries[i]) }
                        }
                    }
                    item {
                        Group {
                            SwitchRow("Rezgés érintéskor", "Rövid rezgés a billentyűk megnyomásakor",
                                settings.keypadHaptic) { v -> onChange { it.copy(keypadHaptic = v) } }
                        }
                    }
                    section("Védelem")
                    item {
                        Group {
                            SwitchRow("Vétlen érintés elleni védelem",
                                "Zsebben vagy fülnél letiltja az érintést a hívás- és csörgésképernyőn és az értesítősáv lehúzását, így nem fogad, bont vagy nyit meg semmit véletlenül",
                                settings.touchGuard) { v -> onChange { it.copy(touchGuard = v) } }
                            if (settings.touchGuard) {
                                Divider()
                                hu.zsphone.dialer.ui.SettingsSliderRow(
                                    "Védőréteg sötétítése", settings.touchGuardDim, 0, 100,
                                    { if (it == 0) "Átlátszó" else if (it == 100) "Fekete" else "$it%" },
                                    "Átlátszó", "Fekete",
                                ) { v -> onChange { it.copy(touchGuardDim = v) } }
                            }
                        }
                    }
                    section("Hívás vége")
                    item {
                        Group {
                            SwitchRow("Elrejtés hívás után", "A hívás végén az app a háttérbe kerül (nem zárul be)",
                                settings.hideAfterCall) { v -> onChange { it.copy(hideAfterCall = v) } }
                        }
                    }
                    section("Rendszer")
                    item {
                        Group {
                            StatusRow("Alapértelmezett telefonalkalmazás", isDefaultDialer,
                                okText = "Beállítva", badText = "Nincs beállítva – koppints ide",
                                onClick = onRequestDefault)
                            Divider()
                            StatusRow("Hívás zárolt képernyőn", fullScreenAllowed,
                                okText = "Teljes képernyős értesítés engedélyezve",
                                badText = "Nincs engedélyezve – koppints ide",
                                onClick = onOpenFullScreen)
                        }
                    }
                }

                Page.SPAM -> {
                    item {
                        Group {
                            SwitchRow("Spamszűrés", "Gyanús hívások kiszűrése a lenti szabályok szerint",
                                settings.spamFilter) { v -> onChange { it.copy(spamFilter = v) } }
                        }
                    }
                    if (settings.spamFilter) {
                        choiceGroup("Spam hívások") {
                            choice("Mi történjen velük", hu.zsphone.dialer.data.SpamAction.entries.map { it.label }, settings.spamAction.ordinal) { i ->
                                onChange { it.copy(spamAction = hu.zsphone.dialer.data.SpamAction.entries[i]) }
                            }
                        }
                        item {
                            Group {
                                SwitchRow("Rejtett számok", "Szám nélküli hívások szűrése",
                                    settings.spamHidden) { v -> onChange { it.copy(spamHidden = v) } }
                                Divider()
                                SwitchRow("Csak névjegyek hívhatnak", "Minden ismeretlen szám szűrése",
                                    settings.spamContactsOnly) { v -> onChange { it.copy(spamContactsOnly = v) } }
                                Divider()
                                SwitchRow("Külföldi számok", "A +36-tól eltérő előhívójú számok szűrése",
                                    settings.spamForeign) { v -> onChange { it.copy(spamForeign = v) } }
                            }
                        }
                    }
                    section("Tiltások")
                    item { SpamListsGroup(settings, onChange) }
                    item {
                        Text(
                            "A tiltott számokról se hívás, se SMS nem érkezik. A tiltólista közös a FlowMessage-dzsel és a telefon rendszerbeállításaival. " +
                                "A névjegyeidben szereplők hívásait a szabályok sosem szűrik.",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                        )
                    }
                }

                Page.CALL_THEMES -> {
                    item {
                        CallThemesContent(settings.callStyle, settings.answerStyle) { st -> onChange { it.copy(callStyle = st) } }
                    }
                }

                Page.CALL_SCREEN -> {
                    item {
                        CallScreenEditor(settings.callStyle, ring = false, answerStyle = settings.answerStyle) { st ->
                            onChange { it.copy(callStyle = st) }
                        }
                    }
                }

                Page.RING_SCREEN -> {
                    item {
                        CallScreenEditor(settings.callStyle, ring = true, answerStyle = settings.answerStyle) { st ->
                            onChange { it.copy(callStyle = st) }
                        }
                    }
                }

                Page.SHORTCUTS -> {
                    item {
                        QuickShortcutsSettings(listOf(ShortcutAction.CALL, ShortcutAction.MESSAGE, ShortcutAction.CONTACT))
                    }
                }

                Page.ABOUT -> {
                    item { AppHeader(versionName, isDefaultDialer) {} }
                    item {
                        Group {
                            InfoRow("Verzió", versionName)
                            Divider()
                            InfoRow("Forráskód", "github.com/szsolt76/zs-phone")
                            Divider()
                            InfoRow("Stílus", "Samsung One UI ihlette")
                        }
                    }
                }
            }
        }
    }
}

// ---------- építőelemek ----------

@Composable
private fun PageScaffold(title: String, onBack: () -> Unit, content: LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier
            .fillMaxSize()
            .themedBackground(),
        contentPadding = PaddingValues(bottom = 32.dp + LocalNavOverlay.current),
    ) {
        item {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Vissza", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        item {
            Text(
                title,
                fontSize = 32.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Light,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 48.dp, bottom = 24.dp),
            )
        }
        content()
    }
}

private fun LazyListScope.section(title: String) {
    item {
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 28.dp, top = 20.dp, bottom = 8.dp),
        )
    }
}

private class ChoiceSpec(val title: String, val options: List<String>, val selected: Int, val onSelect: (Int) -> Unit)

/** Több tömör választósor egy kártyán (koppintásra felugró lista). */
private class ChoiceGroupScope {
    val rows = mutableListOf<ChoiceSpec>()
    fun choice(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
        rows += ChoiceSpec(title, options, selected, onSelect)
    }
}

private fun LazyListScope.choiceGroup(header: String? = null, build: ChoiceGroupScope.() -> Unit) {
    val rows = ChoiceGroupScope().apply(build).rows
    if (header != null) section(header)
    item {
        Group {
            rows.forEachIndexed { i, c ->
                if (i > 0) Divider()
                hu.zsphone.dialer.ui.SettingsChoiceRow(c.title, c.options, c.selected, c.onSelect)
            }
        }
    }
}

/** Egyetlen tömör választósor saját kártyán. */
private fun LazyListScope.radioSection(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) =
    choiceGroup { choice(title, options, selected, onSelect) }

@Composable
private fun Group(padding: PaddingValues = PaddingValues(0.dp), content: @Composable () -> Unit) {
    val base = Modifier
        .padding(horizontal = 12.dp, vertical = 6.dp)
        .fillMaxWidth()
    Column(
        (if (LocalDepth.current) base.raisedField(OneUi.CardRadius)
        else base.clip(OneUi.CardShape).background(MaterialTheme.colorScheme.surface))
            .padding(padding)
    ) { content() }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(0.7.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun AppHeader(versionName: String, isDefault: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(OneUi.CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(OneUi.CallGreen),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("FlowPhone", fontSize = 20.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface)
            Text("Verzió $versionName", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                if (isDefault) "● Alapértelmezett telefonalkalmazás" else "● Nem alapértelmezett",
                fontSize = 12.sp,
                color = if (isDefault) OneUi.CallGreen else Color(0xFFE53935),
            )
        }
    }
}

private val SPAM_ACTION_SHORT = listOf("Némítás", "Szűrés a naplóba", "Elutasítás")

/** Tiltott számok (rendszer tiltólista) és tiltott előtagok – szerkesztés felugró listában. */
@Composable
private fun SpamListsGroup(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val blocked = remember(refresh) { hu.zsphone.dialer.data.SpamCore.blockedList(context).map { it.number } }
    var open by remember { mutableStateOf<String?>(null) }
    Group {
        NavRow(Icons.Filled.Block, Color(0xFFE24040), "Tiltott számok",
            if (blocked.isEmpty()) "Nincs tiltott szám" else "${blocked.size} szám") { open = "numbers" }
        Divider()
        NavRow(Icons.Filled.Dialpad, Color(0xFFFF7A45), "Tiltott előtagok",
            if (settings.spamPrefixes.isEmpty()) "Nincs megadva" else settings.spamPrefixes.joinToString(", ")) { open = "prefixes" }
    }
    when (open) {
        "numbers" -> hu.zsphone.dialer.ui.EditableListDialog(
            title = "Tiltott számok",
            subtitle = if (hu.zsphone.dialer.data.SpamCore.canBlock(context)) "Ezekről a számokról se hívás, se SMS nem érkezik"
                else "A tiltáshoz a FlowPhone legyen az alapértelmezett telefonalkalmazás",
            items = blocked,
            hint = "Telefonszám",
            numeric = true,
            onAdd = { n -> hu.zsphone.dialer.data.SpamCore.block(context, n); refresh++ },
            onRemove = { n -> hu.zsphone.dialer.data.SpamCore.unblock(context, n); refresh++ },
            onDismiss = { open = null },
        )
        "prefixes" -> hu.zsphone.dialer.ui.EditableListDialog(
            title = "Tiltott előtagok",
            subtitle = "Az így kezdődő számok hívása spamnek számít (pl. 06 90, +44 70)",
            items = settings.spamPrefixes,
            hint = "Előtag",
            numeric = true,
            onAdd = { p -> onChange { st -> if (p in st.spamPrefixes) st else st.copy(spamPrefixes = st.spamPrefixes + p) } },
            onRemove = { p -> onChange { st -> st.copy(spamPrefixes = st.spamPrefixes - p) } },
            onDismiss = { open = null },
        )
    }
}

/** Színes, lekerekített négyzetes ikon + cím + aktuális érték + nyíl. */
@Composable
private fun NavRow(icon: ImageVector, color: Color, title: String, value: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
            if (value != null) {
                Text(value, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label, fontSize = 17.sp, modifier = Modifier.weight(1f),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Light,
        )
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(MaterialTheme.colorScheme.primary)
                    else Modifier.border(2.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), CircleShape)
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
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

@Composable
private fun StatusRow(title: String, ok: Boolean, okText: String, badText: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = !ok, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 15.dp)
    ) {
        Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(if (ok) okText else badText, fontSize = 13.sp,
            color = if (ok) OneUi.CallGreen else Color(0xFFE53935))
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Téma-választó kis telefon-előnézetekkel (Rendszer / Világos / Sötét). */
@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        ThemeMode.entries.forEachIndexed { i, mode ->
            val active = mode == selected
            Column(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelect(mode) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(width = 78.dp, height = 120.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            if (active) 2.5.dp else 1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp),
                        )
                ) {
                    when (mode) {
                        ThemeMode.LIGHT -> MiniPhone(light = true, Modifier.fillMaxSize())
                        ThemeMode.DARK -> MiniPhone(light = false, Modifier.fillMaxSize())
                        ThemeMode.SYSTEM -> Row(Modifier.fillMaxSize()) {
                            MiniPhone(light = true, Modifier.weight(1f).fillMaxSize())
                            MiniPhone(light = false, Modifier.weight(1f).fillMaxSize())
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    THEME_LABELS[i], fontSize = 14.sp,
                    fontWeight = if (active) FontWeight.Normal else FontWeight.Light,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun MiniPhone(light: Boolean, modifier: Modifier) {
    val bg = if (light) Color(0xFFF6F6F6) else Color(0xFF000000)
    val card = if (light) Color.White else Color(0xFF252525)
    val line = if (light) Color(0xFFDADADA) else Color(0xFF3A3A3A)
    Column(modifier.background(bg).padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(line))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(card).padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(3) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(line))
                    Spacer(Modifier.width(3.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(line))
                }
            }
        }
        Box(Modifier.size(12.dp).clip(CircleShape).background(OneUi.CallGreen).align(Alignment.CenterHorizontally))
    }
}

/** Színséma-választó: színes körök, a kiválasztottnál gyűrű és pipa. */
@Composable
private fun AccentPicker(selected: AccentColor, onSelect: (AccentColor) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.red < 0.5f
    val options = AccentColor.entries.filter {
        it != AccentColor.DYNAMIC || android.os.Build.VERSION.SDK_INT >= 31
    }
    Column {
        options.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { a ->
                    val active = a == selected
                    val color = if (a == AccentColor.DYNAMIC) MaterialTheme.colorScheme.primary
                    else Color(if (dark) a.dark else a.light)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(a) }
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
                                .background(
                                    if (a == AccentColor.DYNAMIC)
                                        androidx.compose.ui.graphics.Brush.sweepGradient(
                                            listOf(Color(0xFF0A7CFF), Color(0xFF7C5CFF), Color(0xFFE0457B), Color(0xFFE86F00), Color(0xFF15965A), Color(0xFF0A7CFF))
                                        )
                                    else androidx.compose.ui.graphics.SolidColor(color)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            a.label, fontSize = 12.sp,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A homályosság erőssége csúszkával, élő üveg-előnézettel. */
@Composable
private fun BlurSlider(value: Int, onValue: (Int) -> Unit) {
    var local by remember(value) { mutableStateOf(value.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Homályosság mértéke", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text("${local.toInt()}%", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        // élő előnézet: csíkos „tartalom” fölött egy üveg pirula
        val haze = remember { dev.chrisbanes.haze.HazeState() }
        Box(
            Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.matchParentSize().background(MaterialTheme.colorScheme.surfaceVariant)
                    .hazeSource(haze)
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf("Anya · Hazaérsz vacsorára?", "Bence · Holnap 9-kor!", "Zsuzsa · Hívj vissza légyszi").forEachIndexed { i, t ->
                    Text(t, fontSize = 15.sp, color = listOf(Color(0xFF2C8CF4), Color(0xFFE0457B), Color(0xFF15965A))[i])
                }
            }
            CompositionLocalProvider(
                hu.zsphone.dialer.ui.LocalHazeState provides haze,
                hu.zsphone.dialer.ui.LocalGlassBlur provides local / 100f,
            ) {
                Box(
                    Modifier.size(width = 170.dp, height = 46.dp)
                        .glass(CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("Üveg", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface) }
            }
        }
        Spacer(Modifier.height(6.dp))
        OneUiSlider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onValue(local.toInt()) },
            valueRange = 0f..100f,
        )
        Row(Modifier.fillMaxWidth()) {
            Text("Áttetsző", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Homályos", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One UI-stílusú csúszka: vékony, lekerekített sáv kiemelőszínnel, fehér, enyhén árnyékolt fogantyú. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun OneUiSlider(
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
