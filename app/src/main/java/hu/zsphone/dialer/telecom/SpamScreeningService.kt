package hu.zsphone.dialer.telecom

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import hu.zsphone.dialer.data.AppSettings
import hu.zsphone.dialer.data.SettingsStore
import hu.zsphone.dialer.data.SpamAction
import hu.zsphone.dialer.data.SpamCore
import hu.zsphone.dialer.data.SpamLog

/**
 * Bejövő hívások szűrése a beállított szabályok szerint (a rendszer tiltólistáján lévő
 * számokat a Telecom már előtte elutasítja). Az alapértelmezett tárcsázó szolgáltatásaként fut.
 */
class SpamScreeningService : CallScreeningService() {

    override fun onScreenCall(details: Call.Details) {
        val incoming = details.callDirection == Call.Details.DIRECTION_INCOMING
        if (!incoming) { respondToCall(details, CallResponse.Builder().build()); return }
        // a névjegy-keresés ne a fő szálon fusson
        Thread {
            val response = runCatching { decide(details) }.getOrNull() ?: CallResponse.Builder().build()
            runCatching { respondToCall(details, response) }
        }.start()
    }

    private fun decide(details: Call.Details): CallResponse {
        SettingsStore.init(this)
        SpamCore.init(this)
        val st = SettingsStore.state.value
        val b = CallResponse.Builder()
        if (!st.spamFilter) return b.build()
        val number = details.handle?.schemeSpecificPart.orEmpty()
        val hidden = number.isBlank() || details.handlePresentation != TelecomManager.PRESENTATION_ALLOWED
        val reason = reason(st, number, hidden) ?: return b.build()
        SpamLog.add(this, number, System.currentTimeMillis(), reason)
        when (st.spamAction) {
            SpamAction.SILENCE -> b.setSilenceCall(true)
            SpamAction.BLOCK -> b.setDisallowCall(true).setRejectCall(false).setSkipCallLog(false).setSkipNotification(true)
            SpamAction.REJECT -> b.setDisallowCall(true).setRejectCall(true).setSkipCallLog(false).setSkipNotification(true)
        }
        return b.build()
    }

    private fun reason(st: AppSettings, number: String, hidden: Boolean): String? {
        if (hidden) return if (st.spamHidden) "Rejtett szám" else null
        if (SpamCore.inContacts(this, number)) return null
        if (SpamCore.isMarked(number)) return "Spamnek jelölve"
        SpamCore.matchPrefix(number, st.spamPrefixes)?.let { return "Tiltott előtag" }
        if (st.spamForeign && SpamCore.isForeign(number)) return "Külföldi szám"
        if (st.spamContactsOnly) return "Ismeretlen szám"
        return null
    }
}
