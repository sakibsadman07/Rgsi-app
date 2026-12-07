package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R

class ClassReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val subject = intent.getStringExtra(EXTRA_SUBJECT) ?: return
        val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
        val endTimeLabel = intent.getStringExtra(EXTRA_END_TIME).orEmpty()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, subject.hashCode())
        val isBangla = intent.getBooleanExtra(EXTRA_IS_BANGLA, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val title = if (isBangla) "ক্লাস শেষ: $subject" else "Class ended: $subject"
        val text = if (isBangla) {
            buildString {
                append("সমাপ্তির সময়: $endTimeLabel")
                if (room.isNotBlank() && room != "—") append(" • রুম $room")
            }
        } else {
            buildString {
                append("Ended at $endTimeLabel")
                if (room.isNotBlank() && room != "—") append(" • Room $room")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Ignored when permission is revoked between scheduling and delivery.
        }
    }

    companion object {
        const val CHANNEL_ID = "rgsi_class_end_reminders"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_ROOM = "extra_room"
        const val EXTRA_END_TIME = "extra_end_time"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_IS_BANGLA = "extra_is_bangla"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Class End Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "One-time alerts when scheduled RGSI classes finish."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
