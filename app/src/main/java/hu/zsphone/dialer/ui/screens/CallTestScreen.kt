package hu.zsphone.dialer.ui.screens

import android.telecom.Call
import android.telecom.CallAudioState
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import hu.zsphone.dialer.data.AnswerStyle
import hu.zsphone.dialer.data.CallStyle
import hu.zsphone.dialer.telecom.CallUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Teszt-képernyő: a valódi hívás-/csörgésképernyő teljes méretben, szimulált hívással.
 * Fogadás, némítás, hangszóró, tartás, billentyűzet, bontás mind kipróbálható – valódi hívás nélkül.
 */
@Composable
fun CallTestScreen(style: CallStyle, answerStyle: AnswerStyle, startRinging: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val photo by produceState<String?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(
                    android.provider.ContactsContract.Contacts.CONTENT_URI,
                    arrayOf(android.provider.ContactsContract.Contacts.PHOTO_URI),
                    "${android.provider.ContactsContract.Contacts.PHOTO_URI} IS NOT NULL", null, null,
                )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull()
        }
    }
    var state by remember { mutableIntStateOf(if (startRinging) Call.STATE_RINGING else Call.STATE_ACTIVE) }
    var connectedAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var ended by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var route by remember { mutableIntStateOf(CallAudioState.ROUTE_EARPIECE) }

    fun toast(t: String) = Toast.makeText(context, t, Toast.LENGTH_SHORT).show()
    fun answer() { state = Call.STATE_ACTIVE; connectedAt = System.currentTimeMillis() }
    fun end() { ended = true; state = Call.STATE_DISCONNECTED }

    // bontás után rövid „Hívás vége”, majd újraindul a teszt (a bezárás az X-szel)
    LaunchedEffect(ended) {
        if (ended) {
            delay(1500)
            ended = false
            state = if (startRinging) Call.STATE_RINGING else Call.STATE_ACTIVE
            connectedAt = System.currentTimeMillis()
            muted = false; route = CallAudioState.ROUTE_EARPIECE
        }
    }

    val ui = CallUi(
        state = state,
        number = "+36 30 123 4567",
        name = "Minta Péter",
        connectTimeMillis = connectedAt,
        canHold = true,
        callCount = 1,
        photoUri = photo,
    )
    val audio = CallAudioState(
        muted, route,
        CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER or CallAudioState.ROUTE_BLUETOOTH,
    )

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        BackHandler(onBack = onClose)
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            CompositionLocalProvider(LocalCallStyle provides style) {
                InCallScreen(
                    ui = ui,
                    ended = ended,
                    audio = audio,
                    onAnswer = { answer() },
                    onReject = { end() },
                    onHangup = { end() },
                    onMute = { muted = it },
                    onSpeaker = { route = if (it) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE },
                    onBluetooth = {
                        route = if (route == CallAudioState.ROUTE_BLUETOOTH) CallAudioState.ROUTE_EARPIECE else CallAudioState.ROUTE_BLUETOOTH
                    },
                    onHold = { state = if (state == Call.STATE_HOLDING) Call.STATE_ACTIVE else Call.STATE_HOLDING },
                    onDtmf = {},
                    onAddCall = { toast("Teszt mód: itt nyílna a tárcsázó") },
                    answerStyle = answerStyle,
                    onQuickMessage = { toast("Teszt mód: itt nyílna az üzenetírás"); end() },
                    onQuickReminder = { toast("Teszt mód: itt jönne a visszahívási emlékeztető"); end() },
                )
            }
            // teszt-jelzés és bezárás
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 4.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClick = onClose)
                    .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("TESZT", color = Color(0xFFFFC107), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text("Bezárás", color = Color.White, fontSize = 13.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
