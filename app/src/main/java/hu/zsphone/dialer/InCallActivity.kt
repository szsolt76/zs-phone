package hu.zsphone.dialer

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

        SettingsStore.init(this)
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

                // Közelségérzékelő: fülhöz tartva kikapcsol a kijelző (nem hangszórós hívásnál)
                val shouldDim = current?.state == Call.STATE_ACTIVE && audio?.route == CallAudioState.ROUTE_EARPIECE
                LaunchedEffect(shouldDim) { setProximity(shouldDim) }

                val ui = current ?: last
                if (ui != null) {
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
                            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        },
                        photoStyle = settings.inCallPhoto,
                        glass = settings.inCallGlass,
                        answerStyle = settings.answerStyle,
                        onQuickMessage = {
                            val n = ui.number
                            CallManager.reject()
                            if (n.isNotBlank()) hu.zsphone.dialer.telecom.CallActions.sendSms(this, n)
                        },
                        onQuickReminder = {
                            val n = ui.number
                            val who = ui.name
                            CallManager.reject()
                            hu.zsphone.dialer.telecom.MissedCalls.reminder(this, n, who)
                        },
                    )
                }
            }
        }
    }

    private fun setProximity(on: Boolean) {
        val wl = proximity ?: return
        if (on && !wl.isHeld) wl.acquire(4 * 60 * 60 * 1000L)
        if (!on && wl.isHeld) wl.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
    }

    override fun onDestroy() {
        setProximity(false)
        super.onDestroy()
    }

    companion object {
        fun intent(ctx: Context): Intent =
            Intent(ctx, InCallActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

/** Sötét hívásképernyő-téma a kiválasztott színsémával és alapértelmezett névjegyképpel. */
@androidx.compose.runtime.Composable
private fun InCallTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    val settings by SettingsStore.state.collectAsStateWithLifecycle()
    ZsPhoneTheme(dark = true, accent = settings.accent) {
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
