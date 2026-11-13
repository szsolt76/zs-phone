package hu.zsphone.dialer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.AppSettings
import hu.zsphone.dialer.data.FavoriteTap
import hu.zsphone.dialer.data.FavoritesView
import hu.zsphone.dialer.data.InCallPhoto
import hu.zsphone.dialer.data.StartScreen
import hu.zsphone.dialer.data.NavStyle
import hu.zsphone.dialer.data.TabAnimation
import hu.zsphone.dialer.data.ThemeMode
import hu.zsphone.dialer.ui.LargeTitle
import hu.zsphone.dialer.ui.LocalNavOverlay
import hu.zsphone.dialer.ui.RowDivider
import hu.zsphone.dialer.ui.SectionLabel
import hu.zsphone.dialer.ui.groupedCard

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
) {
    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp + LocalNavOverlay.current),
    ) {
        item {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Vissza", tint = MaterialTheme.colorScheme.onBackground)
            }
        }
        item { LargeTitle("Beállítások") }

        item { SectionLabel("Megjelenés") }
        item {
            Card {
                ChoiceRow("Téma", listOf("Rendszer", "Világos", "Sötét"), settings.themeMode.ordinal) { i ->
                    onChange { it.copy(themeMode = ThemeMode.entries[i]) }
                }
                RowDivider()
                ChoiceRow("Alsó navigáció", listOf("Szöveg", "Ikonok", "Ikon+szöveg", "Lebegő"), settings.navStyle.ordinal) { i ->
                    onChange { it.copy(navStyle = NavStyle.entries[i]) }
                }
                RowDivider()
                ChoiceRow("Lapváltási animáció", listOf("Nincs", "Csúsztatás", "Áttűnés"), settings.tabAnimation.ordinal) { i ->
                    onChange { it.copy(tabAnimation = TabAnimation.entries[i]) }
                }
                RowDivider()
                ChoiceRow(
                    "Indításkor megnyíló lap",
                    listOf("Billentyűzet", "Előzmények", "Névjegyek", "Utolsó"),
                    settings.startScreen.ordinal,
                ) { i -> onChange { it.copy(startScreen = StartScreen.entries[i]) } }
            }
        }

        item { SectionLabel("Névjegyek és előzmények") }
        item {
            Card {
                SwitchRow(
                    "Elhúzás híváshoz és üzenethez",
                    "Jobbra húzva hív, balra húzva üzenetet ír",
                    settings.swipeActions,
                ) { v -> onChange { it.copy(swipeActions = v) } }
                RowDivider()
                SwitchRow("Kedvencek megjelenítése", "A Névjegyek lap tetején", settings.showFavorites) { v ->
                    onChange { it.copy(showFavorites = v) }
                }
                RowDivider()
                ChoiceRow(
                    "Kedvencek nézete", listOf("Lista", "Ikonok"),
                    settings.favoritesView.ordinal, enabled = settings.showFavorites,
                ) { i -> onChange { it.copy(favoritesView = FavoritesView.entries[i]) } }
                RowDivider()
                ChoiceRow(
                    "Kedvenc érintésekor", listOf("Kibontás", "Hívás", "Üzenet", "Adatok"),
                    settings.favoriteTap.ordinal, enabled = settings.showFavorites,
                ) { i -> onChange { it.copy(favoriteTap = FavoriteTap.entries[i]) } }
            }
        }

        item { SectionLabel("Hívások") }
        item {
            Card {
                ChoiceRow(
                    "Névjegykép a hívásképernyőn",
                    listOf("Ikon", "Kis kép", "Nagy kép", "Teljes"),
                    settings.inCallPhoto.ordinal,
                ) { i -> onChange { it.copy(inCallPhoto = InCallPhoto.entries[i]) } }
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            Card {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenFullScreen)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text("Hívás zárolt képernyőn", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (fullScreenAllowed) "Teljes képernyős értesítés engedélyezve"
                        else "Nincs engedélyezve – koppints ide a beállításhoz",
                        fontSize = 13.sp,
                        color = if (fullScreenAllowed) MaterialTheme.colorScheme.primary else Color(0xFFE53935),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        item {
            Column(Modifier.groupedCard(0, 2)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isDefaultDialer, onClick = onRequestDefault)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text("Alapértelmezett telefonalkalmazás", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (isDefaultDialer) "Beállítva" else "Nincs beállítva – koppints ide",
                        fontSize = 13.sp,
                        color = if (isDefaultDialer) MaterialTheme.colorScheme.primary else Color(0xFFE53935),
                    )
                }
                RowDivider()
            }
        }
        item {
            Column(Modifier.groupedCard(1, 2)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Text("Névjegy", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                    Text("Zs Phone $versionName", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.groupedCard(0, 1)) { content() }
}

/** Cím + One UI-szerű „pirula” választógombok. */
@Composable
private fun ChoiceRow(
    title: String,
    options: List<String>,
    selected: Int,
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    val alpha = if (enabled) 1f else 0.4f
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(title, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha))
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            options.forEachIndexed { i, label ->
                val active = i == selected
                Text(
                    label,
                    fontSize = if (options.size > 3) 12.sp else 14.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = (if (active) Color.White else MaterialTheme.colorScheme.onSurface).copy(alpha = alpha),
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .padding(3.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = alpha) else Color.Transparent)
                        .clickable(enabled = enabled) { onSelect(i) }
                        .padding(vertical = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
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
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
        )
    }
}
