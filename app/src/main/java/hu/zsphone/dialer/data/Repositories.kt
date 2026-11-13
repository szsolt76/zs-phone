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
)

data class Contact(
    val id: Long,
    val name: String,
    val numbers: List<String>,
    val starred: Boolean = false,
    val photoThumbUri: String? = null,
    val photoUri: String? = null,
)

data class CallerInfo(val name: String?, val photoUri: String?)

fun normalizeNumber(n: String): String = n.filter { it.isDigit() || it == '+' }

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
                CallLog.Calls.CACHED_PHOTO_URI,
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
            while (c.moveToNext() && out.size < limit) {
                out += CallLogEntry(
                    id = c.getLong(iId),
                    number = c.getString(iNum).orEmpty(),
                    name = c.getString(iName)?.takeIf { it.isNotBlank() },
                    type = c.getInt(iType),
                    date = c.getLong(iDate),
                    duration = c.getLong(iDur),
                    photoUri = c.getString(iPhoto)?.takeIf { it.isNotBlank() },
                )
            }
        }
        return out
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
        return byId.map { (id, a) -> Contact(id, a.name, a.numbers.toList(), a.starred, a.thumb, a.photo) }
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
