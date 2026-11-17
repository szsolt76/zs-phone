package hu.zsphone.dialer

import android.provider.CallLog
import android.telecom.Call
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import hu.zsphone.dialer.data.CallLogEntry
import hu.zsphone.dialer.data.AppSettings
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.FavoritesView
import hu.zsphone.dialer.data.InCallPhoto
import hu.zsphone.dialer.data.NavStyle
import hu.zsphone.dialer.ui.screens.SettingsScreen
import hu.zsphone.dialer.telecom.CallUi
import hu.zsphone.dialer.ui.screens.ContactDetailScreen
import hu.zsphone.dialer.ui.screens.ContactEditScreen
import hu.zsphone.dialer.ui.screens.ContactsScreen
import hu.zsphone.dialer.ui.screens.InCallScreen
import hu.zsphone.dialer.ui.screens.KeypadScreen
import hu.zsphone.dialer.ui.screens.RecentsScreen
import hu.zsphone.dialer.ui.theme.ZsPhoneTheme
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test

/**
 * Képernyőképek mintaadatokkal. Futtatás: ./gradlew recordPaparazziDebug
 * Képek: app/src/test/snapshots/images/
 */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6,
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    private val contacts = listOf(
        Contact(1, "Anya", listOf("+36 30 123 4567"), starred = true),
        Contact(2, "Bence", listOf("+36 20 555 1234"), starred = true),
        Contact(3, "Dr. Kovács Éva", listOf("+36 1 234 5678")),
        Contact(4, "Edit", listOf("+36 70 987 6543"), starred = true),
        Contact(5, "Gábor munka", listOf("+36 30 111 2222")),
        Contact(6, "Kati", listOf("+36 20 333 4444"), starred = true),
        Contact(7, "Kovács Péter", listOf("+36 30 123 9999", "+36 1 456 7890")),
        Contact(8, "Lili", listOf("+36 70 222 3333"), starred = true),
        Contact(9, "Szerviz", listOf("+36 1 800 8000")),
    )

    private val now = System.currentTimeMillis()
    private val h = 3_600_000L
    private val calls = listOf(
        CallLogEntry(1, "+36 30 123 4567", "Anya", CallLog.Calls.INCOMING_TYPE, now - h / 2, 120),
        CallLogEntry(2, "+36 20 555 1234", "Bence", CallLog.Calls.OUTGOING_TYPE, now - 2 * h, 45),
        CallLogEntry(3, "+36 1 999 1111", null, CallLog.Calls.MISSED_TYPE, now - 3 * h, 0),
        CallLogEntry(4, "+36 30 111 2222", "Gábor munka", CallLog.Calls.OUTGOING_TYPE, now - 26 * h, 300),
        CallLogEntry(5, "+36 20 333 4444", "Kati", CallLog.Calls.MISSED_TYPE, now - 27 * h, 0),
        CallLogEntry(6, "+36 70 222 3333", "Lili", CallLog.Calls.INCOMING_TYPE, now - 28 * h, 610),
        CallLogEntry(7, "+36 1 800 8000", "Szerviz", CallLog.Calls.OUTGOING_TYPE, now - 75 * h, 90),
    )

    @Composable
    private fun Frame(
        tab: Int,
        dark: Boolean = false,
        nav: NavStyle = NavStyle.TEXT,
        content: @Composable () -> Unit,
    ) {
        ZsPhoneTheme(dark = dark) {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Box(Modifier.weight(1f)) { content() }
                BottomTabs(tab, nav) {}
            }
        }
    }

    @Test fun keypad_empty() = paparazzi.snapshot {
        Frame(0) { KeypadScreen(contacts, "", null) }
    }

    @Test fun keypad_typing() = paparazzi.snapshot {
        Frame(0) { KeypadScreen(contacts, "0630123", null) }
    }

    @Test fun recents() = paparazzi.snapshot {
        Frame(1) { RecentsScreen(calls, onChanged = {}, initiallyExpanded = 2) }
    }

    @Test fun recents_dark() = paparazzi.snapshot {
        Frame(1, dark = true) { RecentsScreen(calls, onChanged = {}) }
    }

    @Test fun contacts_favorites_grid() = paparazzi.snapshot {
        Frame(2, nav = NavStyle.ICONS_AND_TEXT) { ContactsScreen(contacts, favoritesView = FavoritesView.GRID) }
    }

    @Test fun contacts_favorites_list() = paparazzi.snapshot {
        Frame(2, nav = NavStyle.FLOATING) { ContactsScreen(contacts, favoritesView = FavoritesView.LIST) }
    }

    @Test fun incall_large_photo() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_DIALING, "+36 70 222 3333", "Dr. Kovácsné Szabó Erzsébet", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                photoStyle = InCallPhoto.LARGE,
            )
        }
    }

    @Test fun recents_floating_nav() = paparazzi.snapshot {
        ZsPhoneTheme {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                androidx.compose.runtime.CompositionLocalProvider(hu.zsphone.dialer.ui.LocalNavOverlay provides 76.dp) {
                    RecentsScreen(calls, onChanged = {})
                }
                androidx.compose.foundation.layout.Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter)) {
                    BottomTabs(1, NavStyle.FLOATING) {}
                }
            }
        }
    }

    @Test fun keypad_glass_dark() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true, accent = hu.zsphone.dialer.data.AccentColor.GREEN) {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    KeypadScreen(contacts, "", null, glass = true)
                }
                BottomTabs(0, NavStyle.GLASS) {}
            }
        }
    }

    @Test fun keypad_glass_light() = paparazzi.snapshot {
        ZsPhoneTheme {
            androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    KeypadScreen(contacts, "0630", null, glass = true)
                }
                BottomTabs(0, NavStyle.GLASS) {}
            }
        }
    }

    @Test fun incall_glass() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_ACTIVE, "+36 20 555 1234", "Bence", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                glass = true,
            )
        }
    }

    @Test fun incall_glass_ringing() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true, accent = hu.zsphone.dialer.data.AccentColor.PURPLE) {
            InCallScreen(
                ui = CallUi(Call.STATE_RINGING, "+36 30 123 4567", "Anya", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                glass = true,
            )
        }
    }

    @Test fun answer_tap() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_RINGING, "+36 30 123 4567", "Anya", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                answerStyle = hu.zsphone.dialer.data.AnswerStyle.TAP,
            )
        }
    }

    @Test fun answer_flick_up() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_RINGING, "+36 30 123 4567", "Anya", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                answerStyle = hu.zsphone.dialer.data.AnswerStyle.FLICK_UP,
            )
        }
    }

    @Test fun answer_drag_to_target() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_RINGING, "+36 30 123 4567", "Anya", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                answerStyle = hu.zsphone.dialer.data.AnswerStyle.DRAG_TO_TARGET,
            )
        }
    }

    @Test fun keypad_dark_icons() = paparazzi.snapshot {
        Frame(0, dark = true, nav = NavStyle.FLOATING) { KeypadScreen(contacts, "", null) }
    }

    @Test fun settings() = paparazzi.snapshot {
        ZsPhoneTheme {
            SettingsScreen(AppSettings(), isDefaultDialer = true, versionName = "0.6.0",
                onChange = {}, onRequestDefault = {}, onBack = {})
        }
    }

    @Test fun settings_appearance() = paparazzi.snapshot {
        ZsPhoneTheme {
            SettingsScreen(AppSettings(), isDefaultDialer = true, versionName = "1.3.0",
                onChange = {}, onRequestDefault = {}, onBack = {}, initialPage = "APPEARANCE")
        }
    }

    @Test fun recents_green_icons() = paparazzi.snapshot {
        ZsPhoneTheme(accent = hu.zsphone.dialer.data.AccentColor.GREEN) {
            androidx.compose.runtime.CompositionLocalProvider(
                hu.zsphone.dialer.ui.LocalAvatarDefault provides hu.zsphone.dialer.ui.AvatarDefault(hu.zsphone.dialer.data.AvatarStyle.ICON)
            ) {
                androidx.compose.foundation.layout.Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                        RecentsScreen(calls, onChanged = {}, initiallyExpanded = 2)
                    }
                    BottomTabs(1, NavStyle.ICONS_AND_TEXT) {}
                }
            }
        }
    }

    @Test fun settings_appearance_pink_dark() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true, accent = hu.zsphone.dialer.data.AccentColor.PINK) {
            SettingsScreen(AppSettings(accent = hu.zsphone.dialer.data.AccentColor.PINK), isDefaultDialer = true, versionName = "0.8.0",
                onChange = {}, onRequestDefault = {}, onBack = {}, initialPage = "APPEARANCE")
        }
    }

    @Test fun settings_contacts_dark() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            SettingsScreen(AppSettings(), isDefaultDialer = true, versionName = "0.6.0",
                onChange = {}, onRequestDefault = {}, onBack = {}, initialPage = "CONTACTS")
        }
    }

    @Test fun recents_filter_missed() = paparazzi.snapshot {
        Frame(1) { RecentsScreen(calls, onChanged = {}, initialFilter = hu.zsphone.dialer.ui.screens.CallFilter.MISSED) }
    }

    private val sampleContact = hu.zsphone.dialer.data.ContactDetails(
        contactId = 7, rawContactId = 70,
        familyName = "Kovács", givenName = "Péter", displayName = "Kovács Péter",
        phones = listOf(
            hu.zsphone.dialer.data.Labeled("+36 30 123 9999", android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE),
            hu.zsphone.dialer.data.Labeled("+36 1 456 7890", android.provider.ContactsContract.CommonDataKinds.Phone.TYPE_WORK),
        ),
        emails = listOf(hu.zsphone.dialer.data.Labeled("peter.kovacs@example.com", android.provider.ContactsContract.CommonDataKinds.Email.TYPE_WORK)),
        company = "Példa Kft.", jobTitle = "Projektvezető", address = "Budapest, Fő utca 1.",
        birthday = "1985-04-12", starred = true,
        account = hu.zsphone.dialer.data.ContactAccount("com.google", "pelda@gmail.com"),
    )

    private val fakeRegistryOwner = object : androidx.activity.result.ActivityResultRegistryOwner {
        override val activityResultRegistry = object : androidx.activity.result.ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: androidx.activity.result.contract.ActivityResultContract<I, O>,
                input: I,
                options: androidx.core.app.ActivityOptionsCompat?,
            ) = Unit
        }
    }

    @Test fun contact_detail() = paparazzi.snapshot {
        ZsPhoneTheme {
            ContactDetailScreen(sampleContact, onBack = {}, onEdit = {}, onToggleStar = {}, onDelete = {})
        }
    }

    @Test fun contact_edit() = paparazzi.snapshot {
        ZsPhoneTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.activity.compose.LocalActivityResultRegistryOwner provides fakeRegistryOwner
            ) {
                ContactEditScreen(
                    sampleContact,
                    accounts = emptyList(),
                    onCancel = {},
                    onSave = { _, _, _, _ -> },
                )
            }
        }
    }

    @Test fun contact_new_dark() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.activity.compose.LocalActivityResultRegistryOwner provides fakeRegistryOwner
            ) {
                ContactEditScreen(
                    hu.zsphone.dialer.data.ContactDetails(phones = listOf(hu.zsphone.dialer.data.Labeled("+36 70 555 1212", 2))),
                    accounts = listOf(
                        hu.zsphone.dialer.data.ContactAccount("com.google", "pelda@gmail.com"),
                        hu.zsphone.dialer.data.ContactAccount(null, null),
                    ),
                    onCancel = {},
                    onSave = { _, _, _, _ -> },
                )
            }
        }
    }

    @Test fun settings_dark() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            SettingsScreen(AppSettings(), isDefaultDialer = false, versionName = "0.6.0",
                onChange = {}, onRequestDefault = {}, onBack = {})
        }
    }

    @Test fun incall_ringing() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_RINGING, "+36 30 123 4567", "Anya", 0, true, 1),
                ended = false, audio = null,
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
            )
        }
    }

    @Test fun incall_active() = paparazzi.snapshot {
        ZsPhoneTheme(dark = true) {
            InCallScreen(
                ui = CallUi(Call.STATE_ACTIVE, "+36 20 555 1234", "Bence", 0, true, 1),
                ended = false,
                audio = null, // CallAudioState nem példányosítható a renderelőben
                onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
            )
        }
    }
}
