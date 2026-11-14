package hu.zsphone.dialer.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone as P
import androidx.core.content.ContextCompat

data class CallLogEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: Int,
    val date: Long,
    val duration: Long,
    val photoUri: String? = null,
    /** Még meg nem nézett hívás (nem fogadott hívás számlálóhoz). */
    val isNew: Boolean = false,
)

data class Contact(
    val id: Long,
    val name: String,
    val numbers: List<String>,
    val starred: Boolean = false,
    val photoThumbUri: String? = null,
    val photoUri: String? = null,
    /** Kereséshez: e-mail, cég, beosztás, cím, megjegyzés, becenév – ékezet nélkül, kisbetűvel. */
    val searchText: String = "",
)

data class CallerInfo(val name: String?, val photoUri: String?)

fun normalizeNumber(n: String): String = n.filter { it.isDigit() || it == '+' }

/** Ékezetek nélküli, kisbetűs alak a kereséshez („Kovács” → „kovacs”). */
fun foldText(s: String): String =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()

/** Telefonszám-kulcs párosításhoz: az utolsó 9 számjegy (előtagtól függetlenül egyezik). */
fun numberKey(n: String): String = n.filter { it.isDigit() }.takeLast(9)

/** Kereséshez: +36… és 06… ugyanannak számítson (magyar belföldi előtag). */
fun matchKey(n: String): String {
    val d = normalizeNumber(n).removePrefix("+")
    return if (d.startsWith("06")) "36" + d.drop(2) else d
}

private fun Context.has(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

object CallLogRepository {
    fun load(context: Context, limit: Int = 500): List<CallLogEntry> {
        if (!context.has(Manifest.permission.READ_CALL_LOG)) return emptyList()
        val out = ArrayList<CallLogEntry>()
        context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(
                CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME,
                CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION,
                CallLog.Calls.CACHED_PHOTO_URI, CallLog.Calls.NEW,
            ),
            null, null, "${CallLog.Calls.DATE} DESC",
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(CallLog.Calls._ID)
            val iNum = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val iName = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val iType = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val iDate = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val iDur = c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            val iPhoto = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_PHOTO_URI)
            val iNew = c.getColumnIndexOrThrow(CallLog.Calls.NEW)
            while (c.moveToNext() && out.size < limit) {
                out += CallLogEntry(
                    id = c.getLong(iId),
                    number = c.getString(iNum).orEmpty(),
                    name = c.getString(iName)?.takeIf { it.isNotBlank() },
                    type = c.getInt(iType),
                    date = c.getLong(iDate),
                    duration = c.getLong(iDur),
                    photoUri = c.getString(iPhoto)?.takeIf { it.isNotBlank() },
                    isNew = c.getInt(iNew) == 1,
                )
            }
        }
        return out
    }

    /** Új (meg nem nézett) nem fogadott hívások száma. */
    fun newMissedCount(context: Context): Int {
        if (!context.has(Manifest.permission.READ_CALL_LOG)) return 0
        return context.contentResolver.query(
            CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls._ID),
            "${CallLog.Calls.TYPE}=? AND ${CallLog.Calls.NEW}=1",
            arrayOf(CallLog.Calls.MISSED_TYPE.toString()), null,
        )?.use { it.count } ?: 0
    }

    /** Nem fogadott hívások olvasottnak jelölése + a rendszer értesítésének törlése. */
    fun markMissedRead(context: Context) {
        if (context.has(Manifest.permission.WRITE_CALL_LOG)) {
            runCatching {
                val values = android.content.ContentValues().apply {
                    put(CallLog.Calls.NEW, 0)
                    put(CallLog.Calls.IS_READ, 1)
                }
                context.contentResolver.update(
                    CallLog.Calls.CONTENT_URI, values,
                    "${CallLog.Calls.TYPE}=? AND ${CallLog.Calls.NEW}=1",
                    arrayOf(CallLog.Calls.MISSED_TYPE.toString()),
                )
            }
        }
        hu.zsphone.dialer.telecom.MissedCalls.cancel(context)
        // Alapértelmezett tárcsázóként törölhetjük a nem fogadott hívás értesítést
        runCatching {
            context.getSystemService(android.telecom.TelecomManager::class.java).cancelMissedCallsNotification()
        }
    }

    fun delete(context: Context, id: Long) {
        if (!context.has(Manifest.permission.WRITE_CALL_LOG)) return
        context.contentResolver.delete(CallLog.Calls.CONTENT_URI, "${CallLog.Calls._ID}=?", arrayOf(id.toString()))
    }
}

object ContactsRepository {
    private class Acc(val name: String, val thumb: String?, val photo: String?) {
        val numbers = LinkedHashSet<String>()
        var starred = false
    }

    fun load(context: Context): List<Contact> {
        if (!context.has(Manifest.permission.READ_CONTACTS)) return emptyList()
        val byId = LinkedHashMap<Long, Acc>()
        context.contentResolver.query(
            P.CONTENT_URI,
            arrayOf(P.CONTACT_ID, P.DISPLAY_NAME_PRIMARY, P.NUMBER, P.STARRED, P.PHOTO_THUMBNAIL_URI, P.PHOTO_URI),
            null, null, "${P.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC",
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(P.CONTACT_ID)
            val iName = c.getColumnIndexOrThrow(P.DISPLAY_NAME_PRIMARY)
            val iNum = c.getColumnIndexOrThrow(P.NUMBER)
            val iStar = c.getColumnIndexOrThrow(P.STARRED)
            val iThumb = c.getColumnIndexOrThrow(P.PHOTO_THUMBNAIL_URI)
            val iPhoto = c.getColumnIndexOrThrow(P.PHOTO_URI)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val name = c.getString(iName) ?: continue
                val num = c.getString(iNum) ?: continue
                val acc = byId.getOrPut(id) { Acc(name, c.getString(iThumb), c.getString(iPhoto)) }
                if (c.getInt(iStar) == 1) acc.starred = true
                // azonos szám különböző formázással csak egyszer jelenjen meg
                if (acc.numbers.none { normalizeNumber(it) == normalizeNumber(num) }) acc.numbers += num
            }
        }
        // További mezők a kereséshez
        val extra = HashMap<Long, StringBuilder>()
        val mimes = arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
            ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.CONTACT_ID, ContactsContract.Data.DATA1, ContactsContract.Data.DATA4, ContactsContract.Data.MIMETYPE),
                "${ContactsContract.Data.MIMETYPE} IN (${mimes.joinToString(",") { "?" }})", mimes, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    if (id !in byId) continue
                    val sb = extra.getOrPut(id) { StringBuilder() }
                    c.getString(1)?.let { sb.append(it).append(' ') }
                    if (c.getString(3) == ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE) {
                        c.getString(2)?.let { sb.append(it).append(' ') } // beosztás (TITLE = DATA4)
                    }
                }
            }
        }
        return byId.map { (id, a) ->
            Contact(id, a.name, a.numbers.toList(), a.starred, a.thumb, a.photo,
                searchText = foldText(extra[id]?.toString().orEmpty()))
        }
    }

    /** Kedvenc (csillagozott) állapot – a Samsung Névjegyekkel közös. */
    fun setStarred(context: Context, contactId: Long, starred: Boolean) {
        if (!context.has(Manifest.permission.WRITE_CONTACTS)) return
        val values = android.content.ContentValues().apply {
            put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0)
        }
        runCatching {
            context.contentResolver.update(
                Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString()),
                values, null, null,
            )
        }
    }

    /** Hívó neve és (nagy felbontású) képe telefonszám alapján. */
    fun lookup(context: Context, number: String): CallerInfo {
        if (number.isBlank() || !context.has(Manifest.permission.READ_CONTACTS)) return CallerInfo(null, null)
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI),
                null, null, null,
            )?.use { c -> if (c.moveToFirst()) CallerInfo(c.getString(0), c.getString(1)) else null }
        }.getOrNull() ?: CallerInfo(null, null)
    }
}
