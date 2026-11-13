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
import android.os.Build
import android.telecom.Call
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import hu.zsphone.dialer.InCallActivity
import hu.zsphone.dialer.R

object CallNotifications {
    private const val CH_INCOMING = "incoming_calls"
    private const val CH_ONGOING = "ongoing_calls"
    private const val ID = 1001

    const val ACTION_ANSWER = "hu.zsphone.dialer.ANSWER"
    const val ACTION_DECLINE = "hu.zsphone.dialer.DECLINE"
    const val ACTION_HANGUP = "hu.zsphone.dialer.HANGUP"

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_INCOMING, ctx.getString(R.string.channel_incoming), NotificationManager.IMPORTANCE_HIGH).apply {
                // A csengőhangot a rendszer (Telecom) játssza le, itt ne szóljon külön hang.
                setSound(null, null)
                enableVibration(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ONGOING, ctx.getString(R.string.channel_calls), NotificationManager.IMPORTANCE_LOW)
        )
    }

    fun canPost(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun action(ctx: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, code,
            Intent(ctx, CallActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    @SuppressLint("MissingPermission")
    fun update(ctx: Context, ui: CallUi?) {
        val nm = NotificationManagerCompat.from(ctx)
        if (ui == null || ui.state == Call.STATE_DISCONNECTED) {
            nm.cancel(ID); return
        }
        if (!canPost(ctx)) return

        val content = PendingIntent.getActivity(
            ctx, 0, InCallActivity.intent(ctx),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val ringing = ui.state == Call.STATE_RINGING
        val b = NotificationCompat.Builder(ctx, if (ringing) CH_INCOMING else CH_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(ui.name ?: ui.number)
            .setContentText(ctx.getString(if (ringing) R.string.incoming_call else R.string.ongoing_call))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setOnlyAlertOnce(!ringing)
            .setContentIntent(content)

        if (ringing) {
            b.setPriority(NotificationCompat.PRIORITY_MAX)
                .setFullScreenIntent(content, true)
                .addAction(0, ctx.getString(R.string.decline), action(ctx, ACTION_DECLINE, 1))
                .addAction(0, ctx.getString(R.string.answer), action(ctx, ACTION_ANSWER, 2))
        } else {
            if (ui.connectTimeMillis > 0) b.setUsesChronometer(true).setWhen(ui.connectTimeMillis)
            b.addAction(0, ctx.getString(R.string.hang_up), action(ctx, ACTION_HANGUP, 3))
        }
        nm.notify(ID, b.build())
    }
}

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CallNotifications.ACTION_ANSWER -> {
                CallManager.answer()
                runCatching { context.startActivity(InCallActivity.intent(context)) }
            }
            CallNotifications.ACTION_DECLINE -> CallManager.reject()
            CallNotifications.ACTION_HANGUP -> CallManager.hangup()
        }
    }
}
