package hu.zsphone.dialer.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Névjegyenkénti egyedi hívás- és csörgésképernyő.
 * Kulcs a névjegy azonosítója; ahol nincs beállítva, a közös (Beállítások szerinti) stílus érvényes.
 * A névjegy számait is eltároljuk, hogy a hívó akkor is felismerhető legyen, ha a névjegy-keresés nem ad találatot.
 */
object ContactCallStyles {
    private const val PREFS = "contact_call_styles"
    private const val NUMBERS = "contact_call_numbers"

    private val _state = MutableStateFlow<Map<Long, CallStyle>>(emptyMap())
    val state: StateFlow<Map<Long, CallStyle>> = _state
    private var numbers: Map<String, Long> = emptyMap()

    /** Az utolsó 9 számjegy, így a +36… és a 06… alak ugyanaz. */
    fun key(number: String): String = number.filter { it.isDigit() }.takeLast(9)

    fun init(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        _state.value = p.all.mapNotNull { (k, v) ->
            val id = k.toLongOrNull() ?: return@mapNotNull null
            CallStyle.fromJson(v as? String)?.let { id to it }
        }.toMap()
        numbers = context.getSharedPreferences(NUMBERS, Context.MODE_PRIVATE).all
            .mapNotNull { (k, v) -> (v as? Long)?.let { k to it } }.toMap()
    }

    fun get(contactId: Long?): CallStyle? = contactId?.let { _state.value[it] }

    /** Hívásnál: a névjegy azonosítója (ha ismert), különben a tárolt számok alapján. */
    fun forCall(contactId: Long?, number: String): CallStyle? {
        get(contactId)?.let { return it }
        val k = key(number)
        if (k.length < 6) return null
        return get(numbers[k])
    }

    fun set(context: Context, contactId: Long, phones: List<String>, style: CallStyle?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (style == null) remove(contactId.toString()) else putString(contactId.toString(), style.toJson())
        }.apply()
        val np = context.getSharedPreferences(NUMBERS, Context.MODE_PRIVATE)
        val ed = np.edit()
        // a névjegy régi számait töröljük, majd (ha van egyedi stílus) az aktuálisakat felvesszük
        numbers.filterValues { it == contactId }.keys.forEach { ed.remove(it) }
        val next = numbers.filterValues { it != contactId }.toMutableMap()
        if (style != null) phones.map(::key).filter { it.length >= 6 }.forEach { ed.putLong(it, contactId); next[it] = contactId }
        ed.apply()
        numbers = next
        _state.value = if (style == null) _state.value - contactId else _state.value + (contactId to style)
    }
}
