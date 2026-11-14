package hu.zsphone.dialer.telecom

import android.app.KeyguardManager
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.DisconnectCause
import hu.zsphone.dialer.data.CallLogRepository
import android.telecom.CallAudioState
import android.telecom.InCallService
import hu.zsphone.dialer.InCallActivity

/**
 * Ezen keresztül adja át a rendszer (Telecom) a hívásokat,
 * ha az alkalmazás az alapértelmezett tárcsázó.
 */
class CallService : InCallService() {

    override fun onCreate() {
        super.onCreate()
        CallManager.service = this
        CallNotifications.ensureChannels(this)
    }

    override fun onDestroy() {
        if (CallManager.service === this) CallManager.service = null
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.onCallAdded(this, call)
        val ringing = CallManager.stateOf(call) == Call.STATE_RINGING
        val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
        // Használat közben bejövő hívásnál felugró értesítés jelenik meg (Fogadás / Elutasítás).
        // Zárolt képernyőn, vagy ha a teljes képernyős értesítés nem engedélyezett,
        // közvetlenül is megnyitjuk a hívásképernyőt (a showWhenLocked + turnScreenOn felébreszti).
        val notifCanShow = CallNotifications.canPost(this) && CallNotifications.notificationsEnabled(this)
        if (!ringing || locked || !notifCanShow || !CallNotifications.canFullScreen(this)) {
            runCatching { startActivity(InCallActivity.intent(this)) }
        }
    }

    override fun onCallRemoved(call: Call) {
        // Nem fogadott hívás: saját értesítés (nem várunk a rendszer üzenetére, ami nem minden telefonon jön meg)
        if (call.details.disconnectCause?.code == DisconnectCause.MISSED) {
            val number = call.details.handle?.schemeSpecificPart.orEmpty()
            val app = applicationContext
            // a hívásnapló bejegyzést a rendszer kicsit később írja meg → rövid várakozás a számláló előtt
            Handler(Looper.getMainLooper()).postDelayed({
                val count = runCatching { CallLogRepository.newMissedCount(app) }.getOrDefault(0).coerceAtLeast(1)
                MissedCalls.show(app, count, number)
            }, 1500)
        }
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
    }

    @Deprecated("Deprecated in API 34")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }
}
