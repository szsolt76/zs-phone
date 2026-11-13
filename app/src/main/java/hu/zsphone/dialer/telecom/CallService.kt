package hu.zsphone.dialer.telecom

import android.telecom.Call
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
        // Bejövő hívásnál a teljes képernyős értesítés nyitja a hívásképernyőt
        // (zárolt képernyőn teljes képernyő, használat közben felugró értesítés).
        if (!ringing || !CallNotifications.canPost(this)) {
            runCatching { startActivity(InCallActivity.intent(this)) }
        }
    }

    override fun onCallRemoved(call: Call) {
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
