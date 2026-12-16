package com.pebblify.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * The last crash, in the shade, with a Copy button.
 *
 * A file has to be found before it can be sent, and a phone with no file manager that reaches
 * Downloads leaves nothing to send at all. The notification carries the trace itself and a
 * Copy action, so one tap puts it on the clipboard and it can be pasted straight back.
 *
 * The action is a broadcast rather than an activity: a receiver can write the clipboard from
 * the background, and it must not open anything over whatever the listener was doing.
 */
object CrashNotification {

    private const val CHANNEL = "crash_reports"
    private const val NOTIFICATION_ID = 0x0C4A5
    const val ACTION_COPY = "com.pebblify.CRASH_COPY"
    const val EXTRA_REPORT = "report"

    /** Posts the report. Silent on failure: a crash handler must not throw a second time. */
    fun show(context: Context, report: String) {
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL,
                        "Crash reports",
                        // High, because this is the one notification worth interrupting for:
                        // it only appears when the app has just died.
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply { description = "Shown when the app closes unexpectedly" },
                )
            }
            val copy = PendingIntent.getBroadcast(
                context,
                1,
                Intent(context, CrashCopyReceiver::class.java)
                    .setAction(ACTION_COPY)
                    .putExtra(EXTRA_REPORT, report),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle("Pebblify closed unexpectedly")
                .setContentText("Tap Copy, then paste it here.")
                .setStyle(NotificationCompat.BigTextStyle().bigText(report.takeLast(3000)))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(false)
                .setOngoing(false)
                .addAction(0, "Copy", copy)
                .build()
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    fun dismiss(context: Context) {
        runCatching { NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID) }
    }
}

/** Puts the report on the clipboard and says so. */
class CrashCopyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val report = intent.getStringExtra(CrashNotification.EXTRA_REPORT) ?: return
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Pebblify crash", report))
            Toast.makeText(context, "Crash report copied", Toast.LENGTH_SHORT).show()
            CrashNotification.dismiss(context)
        }
    }
}
