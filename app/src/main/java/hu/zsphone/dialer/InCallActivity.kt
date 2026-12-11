package hu.zsphone.dialer

import hu.zsphone.dialer.data.callStyle
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.util.applyRefreshRate
import hu.zsphone.dialer.telecom.CallManager
import hu.zsphone.dialer.telecom.CallUi
import hu.zsphone.dialer.ui.screens.InCallScreen
import hu.zsphone.dialer.ui.theme.ZsPhoneTheme
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {

    private var proximity: PowerManager.WakeLock? = null

    // Vétlen érintés elleni védelem: a közelségérzékelő „közel” jelzésénél (zseb, fül) és utána
    // még egy rövid ideig minden érintést elnyelünk – így zsebben nem fogad/bont véletlenül.
    private var guarding by mutableStateOf(false)
    private var releaseJob: Job? = null
    private var sensorManager: SensorManager? = null
    private val proximityListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val near = e.values[0] < minOf(5f, e.sensor.maximumRange)
            releaseJob?.cancel()
            if (near) guarding = true
            else releaseJob = lifecycleScope.launch { delay(GUARD_RELEASE_MS); guarding = false }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val pm = getSystemService(PowerManager::class.java)
        if (pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximity = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "zsphone:proximity")
        }

        sensorManager = getSystemService(SensorManager::class.java)

        SettingsStore.init(this)
        hu.zsphone.dialer.data.ContactCallStyles.init(this)
        applyRefreshRate(SettingsStore.state.value.highRefreshRate)
        setContent {
            InCallTheme {
                val settings by SettingsStore.state.collectAsStateWithLifecycle()
                val current by CallManager.primary.collectAsStateWithLifecycle()
                val audio by CallManager.audio.collectAsStateWithLifecycle()
                var last by remember { mutableStateOf<CallUi?>(null) }
                if (current != null) last = current

                val ended = current == null || current?.state == Call.STATE_DISCONNECTED
                LaunchedEffect(ended) {
                    if (ended) {
                        delay(1200)
                        finishAndRemoveTask()
                    }
                }

                // Közelségérzékelő: fülhöz tartva kikapcsol a kijelző (nem hangszórós hívásnál, tárcsázás közben is)
                val st = current?.state
                val shouldDim = (st == Call.STATE_ACTIVE || st == Call.STATE_DIALING || st == Call.STATE_CONNECTING) &&
                    audio?.route == CallAudioState.ROUTE_EARPIECE
                LaunchedEffect(shouldDim) { setProximity(shouldDim) }

                val ui = current ?: last
                // névjegyenkénti egyedi csörgés-/hívásképernyő (ha van), különben a közös stílus
                val callerNumber = ui?.number.orEmpty()
                val callerId by androidx.compose.runtime.produceState<Long?>(null, callerNumber) {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        hu.zsphone.dialer.data.ContactEditor.findContactId(this@InCallActivity, callerNumber)
                    }
                }
                val ownStyles by hu.zsphone.dialer.data.ContactCallStyles.state.collectAsStateWithLifecycle()
                val callStyle = remember(ownStyles, callerId, callerNumber, settings.callStyle, settings.flowTheme) {
                    // sorrend: névjegy saját stílusa → közös téma → saját (Beállítások) stílus
                    hu.zsphone.dialer.data.ContactCallStyles.forCall(callerId, callerNumber)
                        ?: hu.zsphone.dialer.ui.FlowTheme.of(settings.flowTheme).spec?.callStyle(settings.callStyle)
                        ?: settings.callStyle
                }
                val blocked = settings.touchGuard && guarding && !ended
                // védelem alatt a rendszersávok rejtve: az értesítősáv véletlen lehúzása sem nyitja meg
                LaunchedEffect(blocked) { lockSystemBars(blocked) }
                Box(Modifier.fillMaxSize()) {
                if (ui != null) androidx.compose.runtime.CompositionLocalProvider(
                    hu.zsphone.dialer.ui.screens.LocalCallStyle provides callStyle,
                ) {
                    InCallScreen(
                        ui = ui,
                        ended = ended,
                        audio = audio,
                        onAnswer = { CallManager.answer() },
                        onReject = { CallManager.reject() },
                        onHangup = { CallManager.hangup() },
                        onMute = { CallManager.setMuted(it) },
                        onSpeaker = { CallManager.setSpeaker(it) },
                        onBluetooth = { CallManager.setBluetooth() },
                        onHold = { CallManager.toggleHold() },
                        onDtmf = { CallManager.dtmf(it) },
                        onAddCall = {
                            startActivity(Intent(this@InCallActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                        photoStyle = settings.inCallPhoto,
                        glass = settings.inCallGlass,
                        answerStyle = settings.answerStyle,
                        onQuickMessage = {
                            val n = ui.number
                            CallManager.reject()
                            if (n.isNotBlank()) hu.zsphone.dialer.telecom.CallActions.sendSms(this@InCallActivity, n)
                        },
                        onQuickReminder = {
                            val n = ui.number
                            val who = ui.name
                            CallManager.reject()
                            hu.zsphone.dialer.telecom.MissedCalls.reminder(this@InCallActivity, n, who)
                        },
                    )
                }
                if (blocked) TouchGuardOverlay(settings.touchGuardDim / 100f)
                }
            }
        }
    }

    /**
     * Érintésvédelem alatt az állapot- és navigációs sáv elrejtése (immerzív mód): így egy véletlen
     * lehúzás legfeljebb egy pillanatra mutatja a sávot, az értesítési panel nem nyílik le.
     */
    private fun lockSystemBars(lock: Boolean) {
        val c = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        if (lock) {
            c.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        } else {
            c.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun setProximity(on: Boolean) {
        val wl = proximity ?: return
        if (on && !wl.isHeld) wl.acquire(4 * 60 * 60 * 1000L)
        if (!on && wl.isHeld) wl.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
    }

    override fun onResume() {
        super.onResume()
        sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let {
            sensorManager?.registerListener(proximityListener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        sensorManager?.unregisterListener(proximityListener)
        guarding = false
        super.onPause()
    }

    override fun onDestroy() {
        setProximity(false)
        super.onDestroy()
    }

    companion object {
        private const val GUARD_RELEASE_MS = 700L

        fun intent(ctx: Context): Intent =
            Intent(ctx, InCallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

/** Érintészár-réteg: minden érintést elnyel, amíg a telefon zsebben vagy fülnél van. */
@androidx.compose.runtime.Composable
private fun TouchGuardOverlay(dim: Float) {
    // a beállított sötétítés (0 = teljesen átlátszó … 1 = teljesen fekete); minden érintést elnyel
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = dim.coerceIn(0f, 1f)))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
    )
}

/** Sötét hívásképernyő-téma a kiválasztott színsémával és alapértelmezett névjegyképpel. */
@androidx.compose.runtime.Composable
private fun InCallTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    val settings by SettingsStore.state.collectAsStateWithLifecycle()
    // a hívásképernyő mindig sötét: csak a sötét közös témák színsémáját veszi át
    val flow = hu.zsphone.dialer.ui.FlowTheme.of(settings.flowTheme).takeIf { it.spec?.dark == true } ?: hu.zsphone.dialer.ui.FlowTheme.CUSTOM
    ZsPhoneTheme(dark = true, accent = settings.accent, flow = flow) {
        androidx.compose.runtime.CompositionLocalProvider(
            hu.zsphone.dialer.ui.LocalAvatarDefault provides
                hu.zsphone.dialer.ui.AvatarDefault(settings.avatarStyle, settings.customAvatarPath),
            hu.zsphone.dialer.ui.LocalGlassBlur provides settings.glassBlur / 100f,
            hu.zsphone.dialer.ui.LocalDepth provides settings.depth,
            hu.zsphone.dialer.ui.screens.LocalCallStyle provides settings.callStyle,
            content = content,
        )
    }
}
