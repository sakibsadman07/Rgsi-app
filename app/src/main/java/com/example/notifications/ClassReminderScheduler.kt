package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AppLanguage
import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.data.mergeLpgRoutineEntries
import com.example.util.LocaleUtils
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

interface ReminderPersistence {
    suspend fun isNotificationsEnabled(): Boolean
    suspend fun getNotifiedClassKeys(): Set<String>
    suspend fun hasNotified(key: String): Boolean
    suspend fun markNotified(key: String, activeDateIso: String? = null)
    suspend fun getScheduledAlarmSpecs(): Set<String>
    suspend fun saveScheduledAlarmSpecs(specs: Set<String>)
}

enum class ReminderStatus {
    DISABLED,
    PERMISSION_DENIED,
    SYSTEM_BLOCKED,
    ALARM_UNSUPPORTED,
    SCHEDULE_FAILED,
    WEEKEND_OR_NO_CLASSES,
    NO_REMAINING_TODAY,
    ACTIVE
}

data class ReminderScheduleResult(
    val status: ReminderStatus,
    val scheduledCount: Int = 0,
    val totalRemainingToday: Int = 0,
    val alreadySentTodayCount: Int = 0,
    val isWeekend: Boolean = false,
    val exactBackgroundAlarmAvailable: Boolean = false,
    val nextTriggerTimeLabel: String? = null,
    val nextSubject: String? = null,
    val errorDetail: String? = null
)

data class ScheduledClassCandidate(
    val uniqueClassId: String,
    val notificationId: Int,
    val dateIso: String,
    val triggerEndMillis: Long,
    val subject: String,
    val room: String,
    val startTime: String,
    val endTime: String,
    val departmentKey: String,
    val departmentLabel: String
)

object ClassReminderScheduler {

    /**
     * Maximum grace window after a class's scheduled end time during which a wake-up
     * is still considered on-time. Older/stale timers or delayed OS alarms past this window
     * are discarded instead of firing late.
     */
    const val MAX_DELIVERY_LATE_MS = 90_000L
    const val EARLY_FIRE_GUARD_MS = 1_000L

    private val scheduleMutex = Mutex()
    private val deliveryMutex = Mutex()
    private val sessionSentIds = LinkedHashSet<String>()

    private var schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var foregroundTimerJob: Job? = null

    @Volatile
    internal var nowProvider: () -> Long = { System.currentTimeMillis() }

    @Volatile
    internal var timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }

    @Volatile
    internal var notificationPosterOverride: ((Int, String, String, String, String, Boolean) -> Boolean)? = null

    internal fun resetForTesting(
        dispatcher: CoroutineDispatcher = Dispatchers.Default,
        nowFn: () -> Long = { System.currentTimeMillis() },
        timeZoneFn: () -> TimeZone = { TimeZone.getDefault() },
        posterOverride: ((Int, String, String, String, String, Boolean) -> Boolean)? = null
    ) {
        foregroundTimerJob?.cancel()
        foregroundTimerJob = null
        synchronized(sessionSentIds) { sessionSentIds.clear() }
        schedulerScope = CoroutineScope(SupervisorJob() + dispatcher)
        nowProvider = nowFn
        timeZoneProvider = timeZoneFn
        notificationPosterOverride = posterOverride
    }

    /**
     * Builds a deterministic, normalized unique ID per class occurrence:
     * date (local yyyy-MM-dd) + departmentKey + startTime-endTime + normalized subject.
     * Kept identical across bundled and Firestore IDs and across foreground & AlarmManager paths.
     */
    fun buildUniqueClassId(
        dateIso: String,
        departmentKey: String,
        startTime: String,
        endTime: String,
        subject: String
    ): String {
        val normDate = dateIso.trim()
        val normDept = departmentKey.trim().lowercase(Locale.ROOT)
        val normStart = startTime.trim().lowercase(Locale.ROOT)
        val normEnd = endTime.trim().lowercase(Locale.ROOT)
        val normSubject = subject.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
        return "$normDate|$normDept|$normStart|$normEnd|$normSubject"
    }

    fun stableNotificationId(uniqueClassId: String): Int =
        uniqueClassId.hashCode() and 0x7FFFFFFF

    fun currentLocalDateIso(
        nowMillis: Long = nowProvider(),
        timeZone: TimeZone = timeZoneProvider()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        return LocaleUtils.toIsoDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Computes today's upcoming class-end reminder candidates strictly using the device's
     * local timezone (no UTC date/time offset). Any class whose end time <= nowMillis is skipped.
     */
    fun computeTodayCandidates(
        routine: List<RoutineEntry>,
        nowMillis: Long = nowProvider(),
        timeZone: TimeZone = timeZoneProvider(),
        isTeacherMode: Boolean = false,
        departmentNameById: Map<String, String> = emptyMap()
    ): Pair<Boolean, List<ScheduledClassCandidate>> {
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val today = ClassDay.fromCalendarDay(nowCal.get(Calendar.DAY_OF_WEEK))
        if (today.isWeekend) {
            return true to emptyList()
        }

        val dateIso = LocaleUtils.toIsoDate(
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH),
            nowCal.get(Calendar.DAY_OF_MONTH)
        )

        val todayNonFree = routine.filter {
            !it.freePeriod && it.dayOfWeek.equals(today.key, ignoreCase = true)
        }
        if (todayNonFree.isEmpty()) {
            return false to emptyList()
        }

        val deduplicatedSlots = if (isTeacherMode) {
            mergeLpgRoutineEntries(todayNonFree).map { merged ->
                val deptKey = if (merged.isLpgCombined) {
                    "lpg"
                } else {
                    merged.departmentIds.sorted().joinToString("+")
                }
                val deptLabel = if (merged.isLpgCombined) {
                    DefaultScheduleData.LPG_LABEL
                } else {
                    merged.departmentIds
                        .mapNotNull { id -> departmentNameById[id]?.takeIf(String::isNotBlank) }
                        .joinToString(" · ")
                }
                Triple(merged.representative, deptKey, deptLabel)
            }
        } else {
            todayNonFree.map { entry ->
                Triple(entry, entry.departmentId, "")
            }
        }

        val seenIds = LinkedHashSet<String>()
        val candidates = ArrayList<ScheduledClassCandidate>(deduplicatedSlots.size)

        for ((entry, deptKey, deptLabel) in deduplicatedSlots) {
            val endMin = LocaleUtils.parseTimeMinutes(entry.endTime) ?: continue
            val startMin = LocaleUtils.parseTimeMinutes(entry.startTime)
            if (startMin != null && endMin <= startMin) continue

            val triggerCal = (nowCal.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, endMin / 60)
                set(Calendar.MINUTE, endMin % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val triggerEndMillis = triggerCal.timeInMillis
            // Never schedule or fire classes whose end time has already passed
            if (triggerEndMillis <= nowMillis) continue

            val uniqueClassId = buildUniqueClassId(
                dateIso = dateIso,
                departmentKey = deptKey,
                startTime = entry.startTime,
                endTime = entry.endTime,
                subject = entry.subject
            )
            if (!seenIds.add(uniqueClassId)) continue

            candidates.add(
                ScheduledClassCandidate(
                    uniqueClassId = uniqueClassId,
                    notificationId = stableNotificationId(uniqueClassId),
                    dateIso = dateIso,
                    triggerEndMillis = triggerEndMillis,
                    subject = entry.subject,
                    room = entry.room,
                    startTime = entry.startTime,
                    endTime = entry.endTime,
                    departmentKey = deptKey,
                    departmentLabel = deptLabel
                )
            )
        }

        candidates.sortBy { it.triggerEndMillis }
        return false to candidates
    }

    /**
     * Checks local calendar day, date match, and tight timing window so stale/expired
     * timers or delayed broadcasts never fire after a class's end window has passed.
     */
    fun isEligibleForDelivery(
        expectedDateIso: String,
        triggerEndMillis: Long,
        nowMillis: Long = nowProvider(),
        timeZone: TimeZone = timeZoneProvider()
    ): Boolean {
        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val today = ClassDay.fromCalendarDay(nowCal.get(Calendar.DAY_OF_WEEK))
        if (today.isWeekend) return false

        val currentDateIso = LocaleUtils.toIsoDate(
            nowCal.get(Calendar.YEAR),
            nowCal.get(Calendar.MONTH),
            nowCal.get(Calendar.DAY_OF_MONTH)
        )
        if (currentDateIso != expectedDateIso) return false

        if (nowMillis < triggerEndMillis - EARLY_FIRE_GUARD_MS) return false
        if (nowMillis - triggerEndMillis > MAX_DELIVERY_LATE_MS) return false
        return true
    }

    fun canScheduleExactAlarms(alarmManager: AlarmManager?): Boolean {
        if (alarmManager == null) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun pauseForegroundTimer() {
        foregroundTimerJob?.cancel()
        foregroundTimerJob = null
    }

    suspend fun cancelAll(
        context: Context,
        prefsRepo: ReminderPersistence
    ) {
        scheduleMutex.withLock {
            pauseForegroundTimer()
            cancelPersistedAlarms(context.applicationContext, prefsRepo)
        }
    }

    /**
     * Cancels stale foreground timers and tracked alarms, then recalculates from current
     * local device time and schedules at most one active alert per remaining class today.
     */
    suspend fun syncSchedule(
        context: Context,
        routine: List<RoutineEntry>,
        language: AppLanguage,
        prefsRepo: ReminderPersistence,
        enabled: Boolean,
        isForeground: Boolean = true,
        isTeacherMode: Boolean = false,
        departmentNameById: Map<String, String> = emptyMap()
    ): ReminderScheduleResult {
        val appContext = context.applicationContext
        return scheduleMutex.withLock {
            pauseForegroundTimer()
            cancelPersistedAlarms(appContext, prefsRepo)

            if (!enabled) {
                return@withLock ReminderScheduleResult(status = ReminderStatus.DISABLED)
            }

            if (!ClassReminderReceiver.hasNotificationPermission(appContext)) {
                return@withLock ReminderScheduleResult(status = ReminderStatus.PERMISSION_DENIED)
            }

            if (!ClassReminderReceiver.areSystemNotificationsEnabled(appContext)) {
                return@withLock ReminderScheduleResult(status = ReminderStatus.SYSTEM_BLOCKED)
            }

            ClassReminderReceiver.ensureChannel(appContext)

            val nowMillis = nowProvider()
            val timeZone = timeZoneProvider()
            val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            val today = ClassDay.fromCalendarDay(nowCal.get(Calendar.DAY_OF_WEEK))
            val dateIso = LocaleUtils.toIsoDate(
                nowCal.get(Calendar.YEAR),
                nowCal.get(Calendar.MONTH),
                nowCal.get(Calendar.DAY_OF_MONTH)
            )
            val todayRawNonFree = routine.filter {
                !it.freePeriod && it.dayOfWeek.equals(today.key, ignoreCase = true)
            }
            if (today.isWeekend || todayRawNonFree.isEmpty()) {
                return@withLock ReminderScheduleResult(
                    status = ReminderStatus.WEEKEND_OR_NO_CLASSES,
                    isWeekend = today.isWeekend
                )
            }

            val (_, candidates) = computeTodayCandidates(
                routine = routine,
                nowMillis = nowMillis,
                timeZone = timeZone,
                isTeacherMode = isTeacherMode,
                departmentNameById = departmentNameById
            )

            val sentKeys = prefsRepo.getNotifiedClassKeys().toMutableSet().apply {
                synchronized(sessionSentIds) { addAll(sessionSentIds) }
            }
            val alreadySentTodayCount = sentKeys.count { it.startsWith("$dateIso|") }
            val pendingCandidates = candidates.filter { it.uniqueClassId !in sentKeys }

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val exactBgAvailable = canScheduleExactAlarms(alarmManager)

            if (pendingCandidates.isEmpty()) {
                return@withLock ReminderScheduleResult(
                    status = ReminderStatus.NO_REMAINING_TODAY,
                    scheduledCount = 0,
                    totalRemainingToday = 0,
                    alreadySentTodayCount = alreadySentTodayCount,
                    isWeekend = false,
                    exactBackgroundAlarmAvailable = exactBgAvailable
                )
            }

            if (alarmManager == null && !isForeground) {
                return@withLock ReminderScheduleResult(
                    status = ReminderStatus.ALARM_UNSUPPORTED,
                    totalRemainingToday = pendingCandidates.size,
                    alreadySentTodayCount = alreadySentTodayCount,
                    exactBackgroundAlarmAvailable = false
                )
            }

            var alarmScheduledCount = 0
            var scheduleError: String? = null
            val newAlarmSpecs = LinkedHashSet<String>()

            if (alarmManager != null) {
                for (candidate in pendingCandidates) {
                    val intent = buildReceiverIntent(appContext, candidate, language)
                    val pending = PendingIntent.getBroadcast(
                        appContext,
                        candidate.notificationId,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    try {
                        if (exactBgAvailable) {
                            alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                candidate.triggerEndMillis,
                                pending
                            )
                        } else {
                            alarmManager.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                candidate.triggerEndMillis,
                                pending
                            )
                        }
                        newAlarmSpecs.add("${candidate.notificationId}|${candidate.uniqueClassId}")
                        alarmScheduledCount++
                    } catch (se: SecurityException) {
                        scheduleError = se.localizedMessage ?: "Exact alarm permission restricted."
                    } catch (t: Throwable) {
                        scheduleError = t.localizedMessage ?: "Failed to schedule system alarm."
                    }
                }
                if (newAlarmSpecs.isNotEmpty()) {
                    prefsRepo.saveScheduledAlarmSpecs(newAlarmSpecs)
                }
            }

            if (isForeground) {
                foregroundTimerJob = schedulerScope.launch {
                    for (candidate in pendingCandidates) {
                        val waitMs = candidate.triggerEndMillis - nowProvider()
                        if (waitMs > 0L) {
                            delay(waitMs)
                        }
                        if (!isActive) break
                        deliverCandidateIfEligible(
                            context = appContext,
                            candidate = candidate,
                            language = language,
                            prefsRepo = prefsRepo
                        )
                    }
                }
            }

            val effectiveCount = if (isForeground) pendingCandidates.size else alarmScheduledCount
            val nextCandidate = pendingCandidates.first()
            val status = when {
                !isForeground && alarmManager == null -> ReminderStatus.ALARM_UNSUPPORTED
                !isForeground && alarmScheduledCount == 0 && scheduleError != null -> ReminderStatus.SCHEDULE_FAILED
                else -> ReminderStatus.ACTIVE
            }

            ReminderScheduleResult(
                status = status,
                scheduledCount = effectiveCount,
                totalRemainingToday = pendingCandidates.size,
                alreadySentTodayCount = alreadySentTodayCount,
                isWeekend = false,
                exactBackgroundAlarmAvailable = exactBgAvailable,
                nextTriggerTimeLabel = LocaleUtils.formatTime12h(nextCandidate.endTime, language),
                nextSubject = nextCandidate.subject,
                errorDetail = scheduleError
            )
        }
    }

    internal suspend fun deliverCandidateIfEligible(
        context: Context?,
        candidate: ScheduledClassCandidate,
        language: AppLanguage,
        prefsRepo: ReminderPersistence
    ): Boolean {
        return deliverInternal(
            context = context?.applicationContext,
            uniqueClassId = candidate.uniqueClassId,
            dateIso = candidate.dateIso,
            triggerEndMillis = candidate.triggerEndMillis,
            notificationId = candidate.notificationId,
            subject = candidate.subject,
            room = candidate.room,
            endTimeLabel = LocaleUtils.formatTime12h(candidate.endTime, language),
            departmentLabel = candidate.departmentLabel,
            isBangla = language == AppLanguage.BN,
            prefsRepo = prefsRepo
        )
    }

    suspend fun deliverBroadcastIfEligible(
        context: Context?,
        uniqueClassId: String,
        dateIso: String,
        triggerEndMillis: Long,
        notificationId: Int,
        subject: String,
        room: String,
        endTimeLabel: String,
        departmentLabel: String,
        isBangla: Boolean,
        prefsRepo: ReminderPersistence
    ): Boolean {
        return deliverInternal(
            context = context?.applicationContext,
            uniqueClassId = uniqueClassId,
            dateIso = dateIso,
            triggerEndMillis = triggerEndMillis,
            notificationId = notificationId,
            subject = subject,
            room = room,
            endTimeLabel = endTimeLabel,
            departmentLabel = departmentLabel,
            isBangla = isBangla,
            prefsRepo = prefsRepo
        )
    }

    private suspend fun deliverInternal(
        context: Context?,
        uniqueClassId: String,
        dateIso: String,
        triggerEndMillis: Long,
        notificationId: Int,
        subject: String,
        room: String,
        endTimeLabel: String,
        departmentLabel: String,
        isBangla: Boolean,
        prefsRepo: ReminderPersistence
    ): Boolean {
        return deliveryMutex.withLock {
            if (!prefsRepo.isNotificationsEnabled()) return@withLock false

            val alreadyInMemory = synchronized(sessionSentIds) { uniqueClassId in sessionSentIds }
            if (alreadyInMemory || prefsRepo.hasNotified(uniqueClassId)) {
                return@withLock false
            }

            if (!isEligibleForDelivery(dateIso, triggerEndMillis, nowProvider(), timeZoneProvider())) {
                return@withLock false
            }

            val overridePoster = notificationPosterOverride
            val posted = if (overridePoster != null) {
                overridePoster(notificationId, subject, room, endTimeLabel, departmentLabel, isBangla)
            } else {
                val ctx = context ?: return@withLock false
                ClassReminderReceiver.postNotification(
                    context = ctx,
                    notificationId = notificationId,
                    subject = subject,
                    room = room,
                    endTimeLabel = endTimeLabel,
                    departmentLabel = departmentLabel,
                    isBangla = isBangla
                )
            }
            if (posted) {
                synchronized(sessionSentIds) { sessionSentIds.add(uniqueClassId) }
                prefsRepo.markNotified(uniqueClassId, activeDateIso = dateIso)
            }
            posted
        }
    }

    private suspend fun cancelPersistedAlarms(
        context: Context,
        prefsRepo: ReminderPersistence
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val specs = prefsRepo.getScheduledAlarmSpecs()
        if (specs.isEmpty()) return

        for (spec in specs) {
            val requestCode = spec.substringBefore('|').toIntOrNull() ?: continue
            val intent = Intent(context, ClassReminderReceiver::class.java).apply {
                action = ClassReminderReceiver.ACTION_CLASS_END_REMINDER
            }
            val existing = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                try {
                    alarmManager?.cancel(existing)
                } catch (_: Throwable) {
                }
                existing.cancel()
            }
        }
        prefsRepo.saveScheduledAlarmSpecs(emptySet())
    }

    private fun buildReceiverIntent(
        context: Context,
        candidate: ScheduledClassCandidate,
        language: AppLanguage
    ): Intent {
        return Intent(context, ClassReminderReceiver::class.java).apply {
            action = ClassReminderReceiver.ACTION_CLASS_END_REMINDER
            putExtra(ClassReminderReceiver.EXTRA_UNIQUE_CLASS_ID, candidate.uniqueClassId)
            putExtra(ClassReminderReceiver.EXTRA_DATE_ISO, candidate.dateIso)
            putExtra(ClassReminderReceiver.EXTRA_TRIGGER_END_MILLIS, candidate.triggerEndMillis)
            putExtra(ClassReminderReceiver.EXTRA_SUBJECT, candidate.subject)
            putExtra(ClassReminderReceiver.EXTRA_ROOM, candidate.room)
            putExtra(ClassReminderReceiver.EXTRA_END_TIME, LocaleUtils.formatTime12h(candidate.endTime, language))
            putExtra(ClassReminderReceiver.EXTRA_DEPARTMENT_LABEL, candidate.departmentLabel)
            putExtra(ClassReminderReceiver.EXTRA_NOTIFICATION_ID, candidate.notificationId)
            putExtra(ClassReminderReceiver.EXTRA_IS_BANGLA, language == AppLanguage.BN)
        }
    }
}
