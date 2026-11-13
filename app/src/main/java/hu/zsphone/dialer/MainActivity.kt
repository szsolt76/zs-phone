package hu.zsphone.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.CallLogEntry
import hu.zsphone.dialer.data.CallLogRepository
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.ContactsRepository
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.ui.screens.ContactsScreen
import hu.zsphone.dialer.ui.screens.KeypadScreen
import hu.zsphone.dialer.ui.screens.RecentsScreen
import hu.zsphone.dialer.ui.theme.OneUi
import hu.zsphone.dialer.ui.theme.ZsPhoneTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var dialNumber by mutableStateOf("")
    private var refreshTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            ZsPhoneTheme {
                PhoneApp(dialNumber, refreshTick)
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
    }
}

private val TABS = listOf(R.string.tab_keypad, R.string.tab_recents, R.string.tab_contacts)

@Composable
private fun PhoneApp(dialNumber: String, refreshTick: Int) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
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
    LaunchedEffect(dialNumber) { if (dialNumber.isNotEmpty()) tab = 0 }
    LaunchedEffect(refreshTick, permTick) {
        isDefault = CallActions.isDefaultDialer(context)
        calls = withContext(Dispatchers.IO) { CallLogRepository.load(context) }
        contacts = withContext(Dispatchers.IO) { ContactsRepository.load(context) }
    }

    val lastDialed = calls.firstOrNull { it.type == CallLog.Calls.OUTGOING_TYPE }?.number

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (!isDefault) DefaultDialerBanner(onClick = requestRole)

        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> KeypadScreen(contacts, dialNumber, lastDialed)
                1 -> RecentsScreen(calls, onChanged = { permTick++ })
                else -> ContactsScreen(contacts)
            }
        }
        BottomTabs(tab, onSelect = { tab = it })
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
        Text(stringResource(R.string.set_default_title), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.set_default_body), fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Button(onClick = onClick, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.set_default_button))
        }
    }
}

/** One UI-stílusú alsó szöveges fülsáv. */
@Composable
internal fun BottomTabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(MaterialTheme.colorScheme.background),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TABS.forEachIndexed { i, res ->
            val active = i == selected
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    stringResource(res),
                    fontSize = 15.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
