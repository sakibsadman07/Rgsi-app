package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ClassReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val uniqueClassId = intent.getStringExtra(EXTRA_UNIQUE_CLASS_ID)?.takeIf { it.isNotBlank() } ?: return
        val dateIso = intent.getStringExtra(EXTRA_DATE_ISO)?.takeIf { it.isNotBlank() } ?: return
        val triggerEndMillis = intent.getLongExtra(EXTRA_TRIGGER_END_MILLIS, -1L)
        if (triggerEndMillis <= 0L) return

        val subject = intent.getStringExtra(EXTRA_SUBJECT)?.takeIf { it.isNotBlank() } ?: return
        val room = intent.getStringExtra(EXTRA_ROOM).orEmpty()
        val endTimeLabel = intent.getStringExtra(EXTRA_END_TIME).orEmpty()
        val departmentLabel = intent.getStringExtra(EXTRA_DEPARTMENT_LABEL).orEmpty()
        val notificationId = intent.getIntExtra(
            EXTRA_NOTIFICATION_ID,
            ClassReminderScheduler.stableNotificationId(uniqueClassId)
        )
        val isBangla = intent.getBooleanExtra(EXTRA_IS_BANGLA, false)

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ClassReminderScheduler.deliverBroadcastIfEligible(
                    context = appContext,
                    uniqueClassId = uniqueClassId,
                    dateIso = dateIso,
                    triggerEndMillis = triggerEndMillis,
                    notificationId = notificationId,
                    subject = subject,
                    room = room,
                    endTimeLabel = endTimeLabel,
                    departmentLabel = departmentLabel,
                    isBangla = isBangla,
                    prefsRepo = PreferencesRepository(appContext)
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CLASS_END_REMINDER = "com.example.notifications.ACTION_CLASS_END_REMINDER"
        const val CHANNEL_ID = "rgsi_class_end_reminders"

        const val EXTRA_UNIQUE_CLASS_ID = "extra_unique_class_id"
        const val EXTRA_DATE_ISO = "extra_date_iso"
        const val EXTRA_TRIGGER_END_MILLIS = "extra_trigger_end_millis"
        const val EXTRA_SUBJECT = "extra_subject"
        const val EXTRA_ROOM = "extra_room"
        const val EXTRA_END_TIME = "extra_end_time"
        const val EXTRA_DEPARTMENT_LABEL = "extra_department_label"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_IS_BANGLA = "extra_is_bangla"

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun areSystemNotificationsEnabled(context: Context): Boolean {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        fun postNotification(
            context: Context,
            notificationId: Int,
            subject: String,
            room: String,
            endTimeLabel: String,
            departmentLabel: String,
            isBangla: Boolean
        ): Boolean {
            if (!hasNotificationPermission(context) || !areSystemNotificationsEnabled(context)) {
                return false
            }

            ensureChannel(context)

            val title = if (isBangla) "ক্লাস শেষ: $subject" else "Class ended: $subject"
            val text = if (isBangla) {
                buildString {
                    append("সমাপ্তির সময়: $endTimeLabel")
                    if (departmentLabel.isNotBlank()) append(" • $departmentLabel")
                    if (room.isNotBlank() && room != "—") append(" • রুম $room")
                }
            } else {
                buildString {
                    append("Ended at $endTimeLabel")
                    if (departmentLabel.isNotBlank()) append(" • $departmentLabel")
                    if (room.isNotBlank() && room != "—") append(" • Room $room")
                }
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentPendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()

            return try {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
                true
            } catch (_: SecurityException) {
                false
            }
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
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
