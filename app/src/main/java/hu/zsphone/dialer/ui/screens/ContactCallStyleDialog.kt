package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.themedBackground
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zsphone.dialer.data.ContactCallStyles
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.ui.SettingsSection
import hu.zsphone.dialer.ui.SettingsSwitchRow

/**
 * Egy névjegy saját csörgés- és hívásképernyője: témák, csörgésképernyő, hívásképernyő.
 * Ha nincs bekapcsolva, a közös megjelenés (Beállítások) érvényes.
 */
@Composable
fun ContactCallStyleDialog(
    contactId: Long,
    name: String,
    phones: List<String>,
    photoUri: String?,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val settings by SettingsStore.state.collectAsStateWithLifecycle()
    val all by ContactCallStyles.state.collectAsStateWithLifecycle()
    val own = all[contactId]
    var page by remember { mutableIntStateOf(0) }
    fun save(st: hu.zsphone.dialer.data.CallStyle?) = ContactCallStyles.set(context, contactId, phones, st)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true)) {
        BackHandler(onBack = onClose)
        Column(Modifier.fillMaxSize().themedBackground()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Vissza", tint = MaterialTheme.colorScheme.onBackground)
                }
                Column(Modifier.weight(1f)) {
                    Text("Hívás megjelenése", fontSize = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                    Text(name, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            CompositionLocalProvider(LocalPreviewCaller provides PreviewCaller(name, phones.firstOrNull() ?: "", photoUri)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    SettingsSection("Egyedi megjelenés") {
                        SettingsSwitchRow(
                            "Egyedi csörgés- és hívásképernyő",
                            if (own == null) "Most a közös megjelenést használja (Beállítások → Hívások)"
                            else "Csak akkor érvényes, ha $name hív, vagy őt hívod",
                            own != null,
                        ) { on -> save(if (on) settings.callStyle else null) }
                    }
                    if (own != null) {
                        PageTabs(listOf("Témák", "Csörgés", "Hívás"), page) { page = it }
                        Spacer(Modifier.height(8.dp))
                        when (page) {
                            0 -> CallThemesContent(own, settings.answerStyle) { save(it) }
                            1 -> CallScreenEditor(own, ring = true, answerStyle = settings.answerStyle, imageTag = "k$contactId") { save(it) }
                            else -> CallScreenEditor(own, ring = false, answerStyle = settings.answerStyle, imageTag = "k$contactId") { save(it) }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

/** One UI-szerű szegmentált fülválasztó. */
@Composable
private fun PageTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { i, l ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (sel) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    l, fontSize = 14.sp,
                    fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
                    color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
