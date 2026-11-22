package hu.zsphone.dialer.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import hu.zsphone.dialer.MainActivity
import hu.zsphone.dialer.R
import hu.zsphone.dialer.data.CallLogRepository
import hu.zsphone.dialer.data.ContactsRepository

/**
 * Nem fogadott hívás értesítés – alapértelmezett tárcsázóként a rendszer (Telecom) ezt ránk bízza.
 * A „Visszahívás” gomb broadcastként fut, így zárolt képernyőn is azonnal hívást indít.
 */
object MissedCalls {
    private const val CHANNEL = "missed_calls"
    const val NOTIF_ID = 2001
    const val ACTION_CALL_BACK = "hu.zsphone.dialer.MISSED_CALL_BACK"
    const val ACTION_MESSAGE = "hu.zsphone.dialer.MISSED_MESSAGE"
    const val ACTION_DISMISS = "hu.zsphone.dialer.MISSED_DISMISS"
    const val EXTRA_NUMBER = "number"
    const val EXTRA_OPEN_RECENTS = "open_recents"

    private fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(ctx: Context) {
        ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Nem fogadott hívások", NotificationManager.IMPORTANCE_HIGH).apply {
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )
    }

    private fun broadcast(ctx: Context, action: String, number: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, code,
            Intent(ctx, MissedCallReceiver::class.java).setAction(action).putExtra(EXTRA_NUMBER, number),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, count: Int, number: String?) {
        if (count <= 0) { cancel(ctx); return }
        ensureChannel(ctx)
        if (!canPost(ctx)) return
        val num = number.orEmpty()
        val name = if (num.isNotBlank()) ContactsRepository.lookup(ctx, num).name else null
        val who = name ?: num.ifBlank { "Ismeretlen szám" }

        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).putExtra(EXTRA_OPEN_RECENTS, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(if (count == 1) "Nem fogadott hívás" else "$count nem fogadott hívás")
            .setContentText(if (count == 1) who else "Utolsó: $who")
            .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setDeleteIntent(broadcast(ctx, ACTION_DISMISS, num, 3))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setNumber(count)
        if (num.isNotBlank()) {
            // Broadcast-művelet: zárolt képernyőn is lefut, feloldás nélkül
            b.addAction(0, "Visszahívás", broadcast(ctx, ACTION_CALL_BACK, num, 1))
            b.addAction(0, "Üzenet", broadcast(ctx, ACTION_MESSAGE, num, 2))
        }
        NotificationManagerCompat.from(ctx).notify(NOTIF_ID, b.build())
    }

    /** Csörgésképernyő „Emlékeztető” gombja: visszahívási emlékeztető értesítés. */
    fun reminder(ctx: Context, number: String, name: String?) {
        ensureChannel(ctx)
        if (!canPost(ctx) || number.isBlank()) return
        val who = name ?: number
        val b = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle("Visszahívás: $who")
            .setContentText("Emlékeztető a csörgésképernyőről")
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .addAction(0, "Visszahívás", broadcast(ctx, ACTION_CALL_BACK, number, 11 + (number.hashCode() and 0xFFFF)))
            .addAction(0, "Üzenet", broadcast(ctx, ACTION_MESSAGE, number, 12 + (number.hashCode() and 0xFFFF)))
        NotificationManagerCompat.from(ctx).notify(5000 + (number.hashCode() and 0xFFF), b.build())
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("missed", Context.MODE_PRIVATE)

    /** Saját számláló a meg nem nézett nem fogadott hívásokhoz (nem kell a hívásnaplóra várni). */
    fun increment(ctx: Context): Int {
        val p = prefs(ctx)
        val n = p.getInt("count", 0) + 1
        p.edit().putInt("count", n).apply()
        return n
    }

    fun cancel(ctx: Context) {
        prefs(ctx).edit().putInt("count", 0).apply()
        NotificationManagerCompat.from(ctx).cancel(NOTIF_ID)
    }
}

class MissedCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val number = intent.getStringExtra(MissedCalls.EXTRA_NUMBER).orEmpty()
        when (intent.action) {
            TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION -> {
                val count = intent.getIntExtra(TelecomManager.EXTRA_NOTIFICATION_COUNT, 0)
                val num = intent.getStringExtra(TelecomManager.EXTRA_NOTIFICATION_PHONE_NUMBER)
                MissedCalls.show(context, count, num)
            }
            MissedCalls.ACTION_CALL_BACK -> {
                MissedCalls.cancel(context)
                CallLogRepository.markMissedRead(context)
                if (number.isNotBlank()) CallActions.placeCall(context, number)
            }
            MissedCalls.ACTION_MESSAGE -> {
                MissedCalls.cancel(context)
                CallLogRepository.markMissedRead(context)
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            MissedCalls.ACTION_DISMISS -> CallLogRepository.markMissedRead(context)
        }
    }
}
