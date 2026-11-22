package hu.zsphone.dialer

import hu.zsphone.dialer.ui.depthShadow
import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zsphone.dialer.data.CallLogEntry
import hu.zsphone.dialer.data.CallLogRepository
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.ContactsRepository
import hu.zsphone.dialer.data.AvatarStyle
import hu.zsphone.dialer.data.NavStyle
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.data.StartScreen
import hu.zsphone.dialer.data.TabAnimation
import hu.zsphone.dialer.data.ThemeMode
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.util.applyRefreshRate
import hu.zsphone.dialer.telecom.CallNotifications
import hu.zsphone.dialer.telecom.MissedCalls
import hu.zsphone.dialer.ui.AvatarDefault
import hu.zsphone.dialer.ui.LocalAvatarDefault
import hu.zsphone.dialer.ui.LocalNavOverlay
import hu.zsphone.dialer.ui.LocalHazeState
import hu.zsphone.dialer.ui.glass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import hu.zsphone.dialer.data.ContactEditor
import hu.zsphone.dialer.ui.screens.ContactDetailRoute
import hu.zsphone.dialer.ui.screens.ContactEditRoute
import hu.zsphone.dialer.ui.screens.ContactNav
import hu.zsphone.dialer.ui.screens.ContactRoute
import hu.zsphone.dialer.ui.screens.LocalContactNav
import hu.zsphone.dialer.ui.screens.ContactsScreen
import hu.zsphone.dialer.ui.screens.KeypadScreen
import hu.zsphone.dialer.ui.screens.RecentsScreen
import hu.zsphone.dialer.ui.screens.SettingsScreen
import hu.zsphone.dialer.ui.theme.OneUi
import hu.zsphone.dialer.ui.theme.ZsPhoneTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import hu.zsphone.dialer.telecom.CallManager
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var dialNumber by mutableStateOf("")
    private var refreshTick by mutableIntStateOf(0)
    private var openRecentsTick by mutableIntStateOf(0)
    private var openContactRequest by mutableStateOf(0L to 0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SettingsStore.init(this)
        hu.zsphone.dialer.data.QuickShortcuts.init(this, MainActivity::class.java)
        handleIntent(intent)
        // Hívás vége → ha be van kapcsolva, az app a háttérbe kerül (nem zárul be)
        lifecycleScope.launch {
            var hadCall = CallManager.primary.value != null
            CallManager.primary.collect { call ->
                if (call != null) hadCall = true
                else if (hadCall) {
                    hadCall = false
                    if (SettingsStore.state.value.hideAfterCall) moveTaskToBack(true)
                }
            }
        }
        setContent {
            val settings by SettingsStore.state.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            LaunchedEffect(settings.highRefreshRate) { applyRefreshRate(settings.highRefreshRate) }
            // Állapotsor-ikonok színe a kényszerített témához igazodjon
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            ZsPhoneTheme(dark = dark, accent = settings.accent) {
                CompositionLocalProvider(
                    LocalAvatarDefault provides AvatarDefault(settings.avatarStyle, settings.customAvatarPath),
                    hu.zsphone.dialer.ui.LocalDepth provides settings.depth,
                    hu.zsphone.dialer.ui.LocalIconShape provides settings.iconShape,
                    hu.zsphone.dialer.ui.LocalGlassBlur provides settings.glassBlur / 100f,
                ) {
                    PhoneApp(dialNumber, refreshTick, openRecentsTick, openContactRequest)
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

    private fun handleIntent(i: Intent?) {
        val data = i?.data
        if (data?.scheme == "tel") dialNumber = data.schemeSpecificPart.orEmpty()
        if (i?.getBooleanExtra(MissedCalls.EXTRA_OPEN_RECENTS, false) == true) openRecentsTick++
        // Ikon hosszú nyomására megjelenő névjegy-gyorsfunkció
        if (i?.action == hu.zsphone.dialer.data.QuickShortcuts.ACTION) {
            val qs = hu.zsphone.dialer.data.QuickShortcuts
            val number = i.getStringExtra(qs.EXTRA_NUMBER).orEmpty()
            when (i.getStringExtra(qs.EXTRA_ACTION)) {
                "CALL" -> CallActions.placeCall(this, number)
                "MESSAGE" -> CallActions.sendSms(this, number)
                "CONTACT" -> {
                    val id = i.getLongExtra(qs.EXTRA_CONTACT_ID, 0L)
                    if (id > 0) openContactRequest = id to (openContactRequest.second + 1)
                }
            }
            i.setAction(null) // újralétrehozáskor ne fusson le még egyszer
        }
    }
}

private val TABS = listOf(R.string.tab_keypad, R.string.tab_recents, R.string.tab_contacts)
private val TAB_ICONS = listOf(
    Icons.Outlined.Dialpad to Icons.Filled.Dialpad,
    Icons.Outlined.History to Icons.Filled.History,
    Icons.Outlined.Person to Icons.Filled.Person,
)

@Composable
private fun PhoneApp(dialNumber: String, refreshTick: Int, openRecentsTick: Int = 0, openContactRequest: Pair<Long, Int> = 0L to 0) {
    val context = LocalContext.current
    val settings by SettingsStore.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable {
        mutableIntStateOf(
            when (settings.startScreen) {
                StartScreen.KEYPAD -> 0
                StartScreen.RECENTS -> 1
                StartScreen.CONTACTS -> 2
                StartScreen.LAST -> settings.lastTab.coerceIn(0, 2)
            }
        )
    }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var isDefault by remember { mutableStateOf(CallActions.isDefaultDialer(context)) }
    var permTick by remember { mutableIntStateOf(0) }
    var calls by remember { mutableStateOf(emptyList<CallLogEntry>()) }
    var contacts by remember { mutableStateOf(emptyList<Contact>()) }

    val permissions = remember {
        buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.WRITE_CONTACTS)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }.toTypedArray()
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permTick++
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = CallActions.isDefaultDialer(context)
        permLauncher.launch(permissions)
    }
    val requestRole = {
        val rm = context.getSystemService(RoleManager::class.java)
        roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
    }

    LaunchedEffect(Unit) {
        if (!isDefault) requestRole() else permLauncher.launch(permissions)
    }
    LaunchedEffect(dialNumber) { if (dialNumber.isNotEmpty()) { tab = 0; showSettings = false } }
    LaunchedEffect(openRecentsTick) { if (openRecentsTick > 0) { tab = 1; showSettings = false } }
    var fsiOk by remember { mutableStateOf(true) }
    var notifOk by remember { mutableStateOf(true) }
    LaunchedEffect(refreshTick, permTick) {
        isDefault = CallActions.isDefaultDialer(context)
        fsiOk = CallNotifications.canFullScreen(context)
        notifOk = CallNotifications.notificationsEnabled(context)
        calls = withContext(Dispatchers.IO) { CallLogRepository.load(context) }
        contacts = withContext(Dispatchers.IO) { ContactsRepository.load(context) }
    }

    LaunchedEffect(tab) { SettingsStore.update { it.copy(lastTab = tab) } }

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
    LaunchedEffect(openContactRequest) {
        if (openContactRequest.first > 0) {
            showSettings = false
            tab = 2
            routes.clear()
            routes += ContactRoute.Detail(openContactRequest.first)
        }
    }

    val emailApps = remember { hu.zsphone.dialer.data.EmailApps.list(context) }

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

    val lastDialed = calls.firstOrNull { it.type == CallLog.Calls.OUTGOING_TYPE }?.number

    CompositionLocalProvider(LocalContactNav provides contactNav) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    // ---- Fő felület (mindig komponálva marad, így a görgetési helyzet megmarad) ----
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Felső sáv: ⋮ menü (Samsung-szerűen jobb felső sarokban)
        Box(Modifier.fillMaxWidth().height(48.dp)) {
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, "Továbbiak", tint = MaterialTheme.colorScheme.onBackground)
                }
                hu.zsphone.dialer.ui.FlowMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    glass = settings.navStyle == NavStyle.GLASS || settings.glassButtons,
                ) {
                    hu.zsphone.dialer.ui.FlowMenuItem("Beállítások") {
                        menuOpen = false
                        showSettings = true
                    }
                }
            }
        }

        if (!isDefault) DefaultDialerBanner(onClick = requestRole)
        else if (!notifOk) InfoBanner(
            "Az értesítések ki vannak kapcsolva",
            "Bejövő hívásnál ezek nélkül nem jelenik meg a hívásképernyő.",
            "Bekapcsolás",
        ) { CallNotifications.openNotificationSettings(context) }
        else if (!fsiOk) InfoBanner(
            "Bejövő hívás zárolt képernyőn",
            "Engedélyezd a teljes képernyős értesítéseket, hogy zárolt képernyőn is megjelenjen a hívás.",
            "Engedélyezés",
        ) { CallNotifications.openFullScreenSettings(context) }

        val floating = settings.navStyle == NavStyle.FLOATING || settings.navStyle == NavStyle.GLASS
        val hazeState = remember { HazeState() }
        Box(Modifier.weight(1f)) {
        CompositionLocalProvider(
            LocalNavOverlay provides if (floating) (if (settings.navStyle == NavStyle.GLASS) 88.dp else 76.dp) else 0.dp,
            LocalHazeState provides hazeState,
        ) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { tabTransition(settings.tabAnimation, initialState, targetState) },
            label = "tabs",
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
        ) { t ->
            when (t) {
                0 -> KeypadScreen(contacts, dialNumber, lastDialed, settings.keypadTone, settings.keypadHaptic, settings.glassButtons)
                1 -> RecentsScreen(calls, onChanged = { permTick++ }, swipeEnabled = settings.swipeActions, contacts = contacts)
                else -> ContactsScreen(
                    contacts,
                    showFavorites = settings.showFavorites,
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
        }
            // Lebegő sáv: a tartalom fölött, áttetsző háttérrel
            if (floating) {
                Box(Modifier.align(Alignment.BottomCenter)) {
                    // a sáv is megkapja a HazeState-et → a mögötte lévő tartalom valóban elmosódik
                    CompositionLocalProvider(LocalHazeState provides hazeState) {
                        BottomTabs(tab, settings.navStyle, onSelect = { tab = it })
                    }
                }
            }
        }
        if (!floating) BottomTabs(tab, settings.navStyle, onSelect = { tab = it })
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
                isDefaultDialer = isDefault,
                versionName = BuildConfig.VERSION_NAME,
                onChange = { SettingsStore.update(it) },
                onRequestDefault = requestRole,
                onBack = { showSettings = false },
                fullScreenAllowed = fsiOk,
                onOpenFullScreen = { CallNotifications.openFullScreenSettings(context) },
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
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) { content() }
}

private fun tabTransition(anim: TabAnimation, from: Int, to: Int): ContentTransform = when (anim) {
    TabAnimation.NONE -> EnterTransition.None togetherWith ExitTransition.None
    TabAnimation.FADE -> fadeIn(tween(220)) togetherWith fadeOut(tween(150))
    TabAnimation.SLIDE -> {
        val dir = if (to > from) 1 else -1
        (slideInHorizontally(tween(280)) { w -> dir * w / 3 } + fadeIn(tween(280))) togetherWith
            (slideOutHorizontally(tween(280)) { w -> -dir * w / 3 } + fadeOut(tween(180)))
    }
}

@Composable
private fun InfoBanner(title: String, body: String, button: String, onClick: () -> Unit) {
    Column(
        Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .clip(OneUi.CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp)
    ) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Normal, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(body, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick, modifier = Modifier.align(Alignment.End)) { Text(button) }
    }
}

@Composable
private fun DefaultDialerBanner(onClick: () -> Unit) {
    Column(
        Modifier
            .padding(12.dp)
            .fillMaxWidth()
            .clip(OneUi.CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp)
    ) {
        Text(stringResource(R.string.set_default_title), fontSize = 16.sp, fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.set_default_body), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.set_default_button))
        }
    }
}

/** One UI-stílusú alsó fülsáv: szöveg, ikon vagy ikon + szöveg. */
@Composable
internal fun BottomTabs(selected: Int, style: NavStyle = NavStyle.TEXT, onSelect: (Int) -> Unit) {
    if (style == NavStyle.GLASS) {
        GlassTabs(selected, onSelect); return
    }
    if (style == NavStyle.FLOATING) {
        FloatingTabs(selected, onSelect); return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(if (style == NavStyle.ICONS_AND_TEXT) 68.dp else 60.dp)
            .background(MaterialTheme.colorScheme.background),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TABS.forEachIndexed { i, res ->
            val active = i == selected
            val color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
            val label = stringResource(res)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(i) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (style != NavStyle.TEXT) {
                    val icon: ImageVector = if (active) TAB_ICONS[i].second else TAB_ICONS[i].first
                    Icon(icon, label, tint = color, modifier = Modifier.size(if (style == NavStyle.ICONS) 28.dp else 24.dp))
                }
                if (style != NavStyle.ICONS) {
                    Text(
                        label,
                        fontSize = if (style == NavStyle.TEXT) 15.sp else 12.sp,
                        fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
                        color = color,
                    )
                }
                if (style == NavStyle.TEXT) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(if (active) 28.dp else 0.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.onBackground)
                    )
                }
            }
        }
    }
}

/** One UI 8.5-szerű keskeny, lebegő „pirula” navigáció csak ikonokkal. */
@Composable
private fun FloatingTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .then(if (hu.zsphone.dialer.ui.LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                .border(0.7.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f), CircleShape)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { i, res ->
                val active = i == selected
                Box(
                    Modifier
                        .size(width = 58.dp, height = 50.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (active) TAB_ICONS[i].second else TAB_ICONS[i].first,
                        stringResource(res),
                        tint = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/** Üveg (Liquid Glass) lebegő navigáció: elmosott háttér, ikon + felirat, kiválasztott elem üvegbuborékban. */
@Composable
private fun GlassTabs(selected: Int, onSelect: (Int) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .then(if (hu.zsphone.dialer.ui.LocalDepth.current) Modifier.depthShadow(30.dp, blur = 18.dp, offsetY = 8.dp, inset = 8.dp) else Modifier)
                .glass(CircleShape)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEachIndexed { i, res ->
                val active = i == selected
                val label = stringResource(res)
                Column(
                    Modifier
                        .weight(1f)
                        .height(58.dp)
                        .then(if (active) Modifier.glass(CircleShape, blur = false, strength = 1.4f) else Modifier.clip(CircleShape))
                        .clickable { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    Icon(if (active) TAB_ICONS[i].second else TAB_ICONS[i].first, label, tint = color, modifier = Modifier.size(24.dp))
                    Text(label, fontSize = 11.sp, color = color, maxLines = 1)
                }
            }
        }
    }
}
