package hu.zsphone.dialer.telecom

import android.content.Context
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import hu.zsphone.dialer.data.CallerInfo
import hu.zsphone.dialer.data.ContactsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A felületnek szóló, egyszerűsített hívásállapot. */
data class CallUi(
    val state: Int,
    val number: String,
    val name: String?,
    val connectTimeMillis: Long,
    val canHold: Boolean,
    val callCount: Int,
    val photoUri: String? = null,
)

/**
 * Központi hívásnyilvántartás. A [CallService] (InCallService) tölti fel,
 * a felület a [primary] és [audio] StateFlow-kat figyeli.
 */
object CallManager {
    @Volatile var service: CallService? = null

    private val calls = mutableListOf<Call>()
    private val info = mutableMapOf<Call, CallerInfo>()

    private val _primary = MutableStateFlow<CallUi?>(null)
    val primary: StateFlow<CallUi?> = _primary.asStateFlow()

    private val _audio = MutableStateFlow<CallAudioState?>(null)
    val audio: StateFlow<CallAudioState?> = _audio.asStateFlow()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) = publish()
        override fun onDetailsChanged(call: Call, details: Call.Details) = publish()
    }

    fun stateOf(call: Call): Int =
        if (Build.VERSION.SDK_INT >= 31) call.details.state else @Suppress("DEPRECATION") call.state

    private fun numberOf(call: Call): String = call.details.handle?.schemeSpecificPart.orEmpty()

    val primaryCall: Call?
        get() = calls.firstOrNull { stateOf(it) == Call.STATE_RINGING }
            ?: calls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
            ?: calls.firstOrNull { stateOf(it) == Call.STATE_DIALING || stateOf(it) == Call.STATE_CONNECTING }
            ?: calls.lastOrNull()

    fun onCallAdded(context: Context, call: Call) {
        calls += call
        info[call] = ContactsRepository.lookup(context, numberOf(call))
        call.registerCallback(callback)
        publish()
    }

    fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        calls -= call
        info -= call
        publish()
    }

    fun onAudioStateChanged(state: CallAudioState?) {
        _audio.value = state
    }

    private fun publish() {
        val c = primaryCall
        _primary.value = c?.let {
            val d = it.details
            val contactName = if (Build.VERSION.SDK_INT >= 30) d.contactDisplayName else null
            CallUi(
                state = stateOf(it),
                number = numberOf(it),
                name = contactName?.takeIf { n -> n.isNotBlank() }
                    ?: info[it]?.name
                    ?: d.callerDisplayName?.takeIf { n -> n.isNotBlank() },
                connectTimeMillis = d.connectTimeMillis,
                canHold = d.can(Call.Details.CAPABILITY_HOLD),
                callCount = calls.size,
                photoUri = info[it]?.photoUri,
            )
        }
        service?.let { CallNotifications.update(it, _primary.value) }
    }

    // ---- műveletek ----
    fun answer() = primaryCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    fun reject() = primaryCall?.reject(false, null)
    fun hangup() = primaryCall?.disconnect()

    fun toggleHold() {
        val c = primaryCall ?: return
        if (stateOf(c) == Call.STATE_HOLDING) c.unhold() else c.hold()
    }

    fun setMuted(muted: Boolean) = service?.setMuted(muted)

    @Suppress("DEPRECATION")
    fun setSpeaker(on: Boolean) = service?.setAudioRoute(
        if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
    )

    @Suppress("DEPRECATION")
    fun setBluetooth() = service?.setAudioRoute(CallAudioState.ROUTE_BLUETOOTH)

    fun dtmf(ch: Char) {
        primaryCall?.let {
            it.playDtmfTone(ch)
            it.stopDtmfTone()
        }
    }
}
