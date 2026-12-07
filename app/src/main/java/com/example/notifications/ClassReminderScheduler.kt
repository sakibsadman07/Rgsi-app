package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.AppLanguage
import com.example.data.ClassDay
import com.example.data.PreferencesRepository
import com.example.data.RoutineEntry
import com.example.util.LocaleUtils
import java.util.Calendar

object ClassReminderScheduler {

    /**
     * Schedules a single deduplicated inexact alarm for each remaining class today.
     * Uses AlarmManager.set() (no SCHEDULE_EXACT_ALARM restricted permission needed).
     */
    suspend fun scheduleTodayReminders(
        context: Context,
        routine: List<RoutineEntry>,
        language: AppLanguage,
        prefsRepo: PreferencesRepository
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        ClassReminderReceiver.ensureChannel(context)

        val now = Calendar.getInstance()
        val today = ClassDay.fromCalendarDay(now.get(Calendar.DAY_OF_WEEK))
        if (today.isWeekend) return

        val dateIso = LocaleUtils.toIsoDate(
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH),
            now.get(Calendar.DAY_OF_MONTH)
        )

        val todayClasses = routine.filter {
            !it.freePeriod && it.dayOfWeek.equals(today.key, ignoreCase = true)
        }

        for (entry in todayClasses) {
            val endMin = LocaleUtils.parseTimeMinutes(entry.endTime) ?: continue
            val triggerCal = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, endMin / 60)
                set(Calendar.MINUTE, endMin % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (triggerCal.timeInMillis <= now.timeInMillis) continue

            val dedupeKey = "${dateIso}_${entry.id}_${entry.endTime}"
            if (prefsRepo.hasNotified(dedupeKey)) continue

            val requestCode = dedupeKey.hashCode()
            val intent = Intent(context, ClassReminderReceiver::class.java).apply {
                putExtra(ClassReminderReceiver.EXTRA_SUBJECT, entry.subject)
                putExtra(ClassReminderReceiver.EXTRA_ROOM, entry.room)
                putExtra(
                    ClassReminderReceiver.EXTRA_END_TIME,
                    LocaleUtils.formatTime12h(entry.endTime, language)
                )
                putExtra(ClassReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
                putExtra(ClassReminderReceiver.EXTRA_IS_BANGLA, language == AppLanguage.BN)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerCal.timeInMillis, pending)
            prefsRepo.markNotified(dedupeKey)
        }
    }
}
