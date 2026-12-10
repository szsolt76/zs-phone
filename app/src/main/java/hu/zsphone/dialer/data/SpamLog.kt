package hu.zsphone.dialer.data

import android.content.Context
import android.provider.CallLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A hívásszűrő által spamnek ítélt hívások naplója (szám-kulcs, időpont, ok),
 * hogy az Előzményekben jelölni lehessen őket. Csak a legutóbbi 300 bejegyzést tartja meg.
 */
object SpamLog {
    data class Entry(val key: String, val time: Long, val reason: String)

    private const val PREFS = "spam_log"
    private val _state = MutableStateFlow<List<Entry>>(emptyList())
    val state: StateFlow<List<Entry>> = _state
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        _state.value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("log", "").orEmpty()
            .split('\n').mapNotNull { line ->
                val p = line.split('|')
                if (p.size < 3) null else p[1].toLongOrNull()?.let { Entry(p[0], it, p[2]) }
            }
    }

    @Synchronized
    fun add(context: Context, number: String, time: Long, reason: String) {
        init(context)
        val next = (listOf(Entry(SpamCore.key(number), time, reason)) + _state.value).take(300)
        _state.value = next
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("log", next.joinToString("\n") { "${it.key}|${it.time}|${it.reason.replace('|', ' ')}" })
            .apply()
    }

    /** A hívásnapló-bejegyzés spam volt-e; ha igen, az ok (szűrt/elutasított hívásnál általános felirat). */
    fun reasonFor(entries: List<Entry>, number: String, type: Int, date: Long): String? {
        val k = SpamCore.key(number)
        entries.firstOrNull { it.key == k && kotlin.math.abs(it.time - date) < 120_000 }?.let { return it.reason }
        return if (type == CallLog.Calls.BLOCKED_TYPE) "Tiltott szám" else null
    }
}
