package hu.zsphone.dialer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zsphone.dialer.data.ContactCallStyles
import hu.zsphone.dialer.data.ContactDetails
import hu.zsphone.dialer.data.ContactEditor
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.data.ThemeMode
import hu.zsphone.dialer.ui.AvatarDefault
import hu.zsphone.dialer.ui.LocalAvatarDefault
import hu.zsphone.dialer.ui.screens.ContactCallStyleDialog
import hu.zsphone.dialer.ui.theme.ZsPhoneTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Egy névjegy egyedi csörgés- és hívásképernyőjének szerkesztője, külön képernyőként.
 * A FlowContacts innen nyitja meg (ACTION_EDIT_CALL_LOOK + EXTRA_CONTACT_ID).
 */
class ContactCallStyleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SettingsStore.init(this)
        ContactCallStyles.init(this)
        val contactId = intent.getLongExtra(EXTRA_CONTACT_ID, -1L)
        if (contactId <= 0L) { finish(); return }

        setContent {
            val settings by SettingsStore.state.collectAsStateWithLifecycle()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val details by produceState<ContactDetails?>(null, contactId) {
                value = withContext(Dispatchers.IO) { runCatching { ContactEditor.load(this@ContactCallStyleActivity, contactId) }.getOrNull() }
                if (value == null) finish()
            }
            ZsPhoneTheme(dark = dark, accent = settings.accent) {
                CompositionLocalProvider(
                    LocalAvatarDefault provides AvatarDefault(settings.avatarStyle, settings.customAvatarPath),
                    hu.zsphone.dialer.ui.LocalDepth provides settings.depth,
                    hu.zsphone.dialer.ui.LocalIconShape provides settings.iconShape,
                    hu.zsphone.dialer.ui.LocalGlassBlur provides settings.glassBlur / 100f,
                ) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                    details?.let { d ->
                        ContactCallStyleDialog(
                            contactId = contactId,
                            name = d.title,
                            phones = d.phones.map { it.value },
                            photoUri = d.photoUri,
                            onClose = { finish() },
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_EDIT_CALL_LOOK = "hu.zsphone.dialer.action.EDIT_CALL_LOOK"
        const val EXTRA_CONTACT_ID = "contact_id"
    }
}
