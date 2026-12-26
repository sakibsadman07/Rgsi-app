package com.example.util

import com.example.data.AppLanguage
import com.example.data.ClassDay
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.RoutineEntry
import java.util.Calendar
import java.util.Locale

object LocaleUtils {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val allowedImageHosts = setOf(
        "raw.githubusercontent.com",
        "firebasestorage.googleapis.com",
        "images.unsplash.com",
        "i.imgur.com"
    )

    fun isSafeNoticeImageUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") || trimmed.length > 500 || trimmed.any { it.isWhitespace() }) {
            return false
        }
        return try {
            val uri = android.net.Uri.parse(trimmed)
            val host = uri.host?.lowercase(Locale.ROOT) ?: return false
            host in allowedImageHosts && !uri.path.isNullOrBlank() && uri.path != "/"
        } catch (_: Exception) {
            false
        }
    }

    fun localizeDigits(input: String, lang: AppLanguage): String {
        if (lang == AppLanguage.EN) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') sb.append(banglaDigits[ch - '0']) else sb.append(ch)
        }
        return sb.toString()
    }

    fun num(value: Int, lang: AppLanguage): String = localizeDigits(value.toString(), lang)

    fun num(value: Long, lang: AppLanguage): String = localizeDigits(value.toString(), lang)

    fun dayName(day: ClassDay, lang: AppLanguage, short: Boolean = false): String = when (lang) {
        AppLanguage.EN -> when (day) {
            ClassDay.SUNDAY -> if (short) "Sun" else "Sunday"
            ClassDay.MONDAY -> if (short) "Mon" else "Monday"
            ClassDay.TUESDAY -> if (short) "Tue" else "Tuesday"
            ClassDay.WEDNESDAY -> if (short) "Wed" else "Wednesday"
            ClassDay.THURSDAY -> if (short) "Thu" else "Thursday"
            ClassDay.FRIDAY -> if (short) "Fri" else "Friday"
            ClassDay.SATURDAY -> if (short) "Sat" else "Saturday"
        }
        AppLanguage.BN -> when (day) {
            ClassDay.SUNDAY -> if (short) "রবি" else "রবিবার"
            ClassDay.MONDAY -> if (short) "সোম" else "সোমবার"
            ClassDay.TUESDAY -> if (short) "মঙ্গল" else "মঙ্গলবার"
            ClassDay.WEDNESDAY -> if (short) "বুধ" else "বুধবার"
            ClassDay.THURSDAY -> if (short) "বৃহঃ" else "বৃহস্পতিবার"
            ClassDay.FRIDAY -> if (short) "শুক্র" else "শুক্রবার"
            ClassDay.SATURDAY -> if (short) "শনি" else "শনিবার"
        }
    }

    fun monthName(monthZeroBased: Int, lang: AppLanguage, short: Boolean = false): String {
        val enFull = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val enShort = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        val bnFull = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val idx = monthZeroBased.coerceIn(0, 11)
        return when (lang) {
            AppLanguage.EN -> if (short) enShort[idx] else enFull[idx]
            AppLanguage.BN -> bnFull[idx]
        }
    }

    fun formatCalendarDate(cal: Calendar, lang: AppLanguage): String {
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val m = monthName(cal.get(Calendar.MONTH), lang)
        val y = cal.get(Calendar.YEAR)
        return localizeDigits("$d $m $y", lang)
    }

    fun formatIsoDate(iso: String, lang: AppLanguage, includeDay: Boolean = false): String {
        val cal = parseIsoDate(iso) ?: return iso
        val base = formatCalendarDate(cal, lang)
        if (!includeDay) return base
        val day = dayName(ClassDay.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK)), lang)
        return "$base ($day)"
    }

    fun parseIsoDate(iso: String): Calendar? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, 0, 0, 0)
        }
    }

    fun toIsoDate(year: Int, monthZeroBased: Int, day: Int): String =
        String.format(Locale.ROOT, "%04d-%02d-%02d", year, monthZeroBased + 1, day)

    fun parseTimeMinutes(hhMm: String): Int? {
        val parts = hhMm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatTime12h(hhMm: String, lang: AppLanguage): String {
        val total = parseTimeMinutes(hhMm) ?: return hhMm
        val hour24 = total / 60
        val minute = total % 60
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val mm = String.format(Locale.ROOT, "%02d", minute)
        return when (lang) {
            AppLanguage.EN -> {
                val suffix = if (hour24 < 12) "AM" else "PM"
                "$hour12:$mm $suffix"
            }
            AppLanguage.BN -> {
                val period = when {
                    hour24 < 5 -> "রাত"
                    hour24 < 12 -> "সকাল"
                    hour24 < 16 -> "দুপুর"
                    hour24 < 19 -> "বিকাল"
                    else -> "রাত"
                }
                "$period ${localizeDigits("$hour12:$mm", AppLanguage.BN)}"
            }
        }
    }

    fun formatTimeShort(hhMm: String, lang: AppLanguage): String {
        val total = parseTimeMinutes(hhMm) ?: return hhMm
        val hour24 = total / 60
        val minute = total % 60
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val mm = String.format(Locale.ROOT, "%02d", minute)
        val raw = "$hour12:$mm"
        return if (lang == AppLanguage.BN) localizeDigits(raw, AppLanguage.BN) else raw
    }

    fun formatTimeRangeShort(startHhMm: String, endHhMm: String, lang: AppLanguage): String {
        return "${formatTimeShort(startHhMm, lang)} – ${formatTimeShort(endHhMm, lang)}"
    }

    fun formatTimeRange(startHhMm: String, endHhMm: String, lang: AppLanguage): String {
        return "${formatTime12h(startHhMm, lang)} – ${formatTime12h(endHhMm, lang)}"
    }

    fun periodLabel(entry: RoutineEntry, lang: AppLanguage): String {
        val range = if (entry.isCombined) "${entry.startPeriod}–${entry.endPeriod}" else "${entry.startPeriod}"
        return when (lang) {
            AppLanguage.EN -> if (entry.isCombined) "Periods $range" else "Period $range"
            AppLanguage.BN -> "পিরিয়ড ${localizeDigits(range, AppLanguage.BN)}"
        }
    }

    fun durationLabel(entry: RoutineEntry, lang: AppLanguage): String {
        val mins = entry.durationMinutes
        val hrs = mins / 60
        val rem = mins % 60
        return when (lang) {
            AppLanguage.EN -> when {
                hrs == 0 -> "$mins min"
                rem == 0 -> "${hrs}h"
                else -> "${hrs}h ${rem}m"
            }
            AppLanguage.BN -> when {
                hrs == 0 -> "${num(mins, lang)} মি."
                rem == 0 -> "${num(hrs, lang)} ঘণ্টা"
                else -> "${num(hrs, lang)} ঘ. ${num(rem, lang)} মি."
            }
        }
    }

    fun subPeriodBreakdown(entry: RoutineEntry): List<Triple<Int, String, String>> {
        if (!entry.isCombined) return emptyList()
        return (entry.startPeriod..entry.endPeriod).mapNotNull { p ->
            val slot = DefaultScheduleData.periodSlotTimes.getOrNull(p - 1) ?: return@mapNotNull null
            Triple(p, slot.first, slot.second)
        }
    }

    fun computeClassStatus(entry: RoutineEntry, nowMillis: Long): ClassStatus {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = parseTimeMinutes(entry.startTime) ?: return ClassStatus.UPCOMING
        val end = parseTimeMinutes(entry.endTime) ?: return ClassStatus.UPCOMING
        return when {
            nowMinutes < start -> ClassStatus.UPCOMING
            nowMinutes in start until end -> ClassStatus.LIVE
            else -> ClassStatus.FINISHED
        }
    }

    data class ClassCountdown(
        val isLive: Boolean,
        val remainingMinutes: Int
    )

    /**
     * Computes non-negative remaining minutes for a class using device local time (works offline).
     * Returns null once the class has finished or if times are invalid.
     */
    fun computeClassCountdown(entry: RoutineEntry, nowMillis: Long): ClassCountdown? {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = parseTimeMinutes(entry.startTime) ?: return null
        val end = parseTimeMinutes(entry.endTime) ?: return null
        return when {
            nowMinutes < start -> ClassCountdown(
                isLive = false,
                remainingMinutes = (start - nowMinutes).coerceAtLeast(1)
            )
            nowMinutes in start until end -> ClassCountdown(
                isLive = true,
                remainingMinutes = (end - nowMinutes).coerceAtLeast(1)
            )
            else -> null
        }
    }

    data class CountdownInfo(
        val isCompleted: Boolean,
        val isLive: Boolean,
        val days: Long = 0,
        val hours: Long = 0,
        val minutes: Long = 0,
        val seconds: Long = 0
    )

    fun computeExamCountdown(exam: ExamEntry, nowMillis: Long): CountdownInfo {
        val startCal = parseIsoDate(exam.dateIso) ?: return CountdownInfo(isCompleted = false, isLive = false)
        val startMin = parseTimeMinutes(exam.startTime) ?: 540
        val endMin = parseTimeMinutes(exam.endTime) ?: 600
        startCal.set(Calendar.HOUR_OF_DAY, startMin / 60)
        startCal.set(Calendar.MINUTE, startMin % 60)
        startCal.set(Calendar.SECOND, 0)

        val endCal = (startCal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, endMin / 60)
            set(Calendar.MINUTE, endMin % 60)
            set(Calendar.SECOND, 0)
        }

        val startMs = startCal.timeInMillis
        val endMs = endCal.timeInMillis
        return when {
            nowMillis >= endMs -> CountdownInfo(isCompleted = true, isLive = false)
            nowMillis >= startMs -> CountdownInfo(isCompleted = false, isLive = true)
            else -> {
                val diffSec = (startMs - nowMillis) / 1000L
                val days = diffSec / 86400L
                val hours = (diffSec % 86400L) / 3600L
                val minutes = (diffSec % 3600L) / 60L
                val seconds = diffSec % 60L
                CountdownInfo(false, false, days, hours, minutes, seconds)
            }
        }
    }

    data class HomeScheduleResolution(
        val todayDay: ClassDay,
        val todayCal: Calendar,
        val todayEntries: List<RoutineEntry>,
        val todayFinished: Boolean,
        val targetDay: ClassDay?,
        val targetCal: Calendar?,
        val targetEntries: List<RoutineEntry>,
        val daysAhead: Int
    ) {
        val isShowingToday: Boolean get() = daysAhead == 0 && targetDay == todayDay
        /** Strictly true ONLY when the next working class day is literally tomorrow (+1 day). */
        val isTomorrow: Boolean get() = daysAhead == 1 && targetDay != null && !targetDay.isWeekend
    }

    /**
     * Resolves which day's routine should be shown on the Home screen:
     * - On Sun–Thu before today's last class ends (default 13:15 / 1:15 PM), shows today.
     * - After today's last class ends (>= 13:15) or on Fri/Sat weekend, advances to the
     *   next Sun–Thu working day that actually has scheduled routine entries.
     * - Never fabricates a wrong day if no routine entries exist at all.
     */
    fun resolveHomeSchedule(
        nowMillis: Long,
        allRoutine: List<RoutineEntry>
    ): HomeScheduleResolution {
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayDay = ClassDay.fromCalendarDay(todayCal.get(Calendar.DAY_OF_WEEK))
        val nowMinutes = todayCal.get(Calendar.HOUR_OF_DAY) * 60 + todayCal.get(Calendar.MINUTE)

        val todayEntries = if (todayDay.isWeekend) {
            emptyList()
        } else {
            allRoutine
                .filter { it.dayOfWeek.equals(todayDay.key, ignoreCase = true) }
                .sortedBy { it.startPeriod }
        }

        val lastEndMinutes = todayEntries
            .filter { !it.freePeriod }
            .mapNotNull { parseTimeMinutes(it.endTime) }
            .maxOrNull() ?: (13 * 60 + 15) // 1:15 PM default

        val todayFinished = !todayDay.isWeekend && todayEntries.isNotEmpty() && nowMinutes >= lastEndMinutes

        if (!todayDay.isWeekend && todayEntries.isNotEmpty() && !todayFinished) {
            return HomeScheduleResolution(
                todayDay = todayDay,
                todayCal = todayCal,
                todayEntries = todayEntries,
                todayFinished = false,
                targetDay = todayDay,
                targetCal = todayCal,
                targetEntries = todayEntries,
                daysAhead = 0
            )
        }

        // Advance up to 7 days to find the next real Sun–Thu working day with classes
        for (offset in 1..7) {
            val candidateCal = (todayCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val candidateDay = ClassDay.fromCalendarDay(candidateCal.get(Calendar.DAY_OF_WEEK))
            if (candidateDay.isWeekend) continue
            val candidateEntries = allRoutine
                .filter { it.dayOfWeek.equals(candidateDay.key, ignoreCase = true) }
                .sortedBy { it.startPeriod }
            if (candidateEntries.isNotEmpty()) {
                return HomeScheduleResolution(
                    todayDay = todayDay,
                    todayCal = todayCal,
                    todayEntries = todayEntries,
                    todayFinished = todayFinished,
                    targetDay = candidateDay,
                    targetCal = candidateCal,
                    targetEntries = candidateEntries,
                    daysAhead = offset
                )
            }
        }

        // No scheduled routine entries found anywhere
        return HomeScheduleResolution(
            todayDay = todayDay,
            todayCal = todayCal,
            todayEntries = todayEntries,
            todayFinished = todayFinished,
            targetDay = null,
            targetCal = null,
            targetEntries = emptyList(),
            daysAhead = 0
        )
    }

    fun isValidHexColor(input: String): Boolean =
        Regex("^#[0-9a-fA-F]{6}$").matches(input.trim())

    fun isValidTime(input: String): Boolean =
        Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$").matches(input.trim())

    fun isValidIsoDate(input: String): Boolean =
        Regex("^20[0-9]{2}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$").matches(input.trim())
}

/**
 * Lightweight bilingual UI copy helper keeping all labels crisp in both English and Bangla.
 */
class AppStrings(val lang: AppLanguage) {
    private val bn = lang == AppLanguage.BN

    val appTitle = "RGSI INSIDER"
    val instituteName = if (bn) DefaultScheduleData.INSTITUTE_NAME_BN else DefaultScheduleData.INSTITUTE_NAME_EN
    val semesterLabel = if (bn) DefaultScheduleData.SEMESTER_BN else DefaultScheduleData.SEMESTER_EN
    val classStartInfo = if (bn) "ক্লাস শুরু: ১১ অক্টোবর ২০২৬" else "Classes start: 11 Oct 2026"

    // Smart next working day labels
    val todayLabel = if (bn) "আজ" else "Today"
    val tomorrowLabel = if (bn) "আগামীকাল" else "Tomorrow"
    val nextClassDayLabel = if (bn) "পরবর্তী কার্যদিবস" else "Next Class Day"
    val showingRoutineFor = if (bn) "প্রদর্শিত রুটিনের তারিখ" else "Showing routine for"
    val afterLastClassNotice = if (bn)
        "আজকের শেষ ক্লাস (দুপুর ১:১৫) শেষ হয়েছে — তাই নিচে পরবর্তী কার্যদিবসের রুটিন দেখানো হচ্ছে।"
    else
        "Today’s last class (1:15 PM) has ended — showing the next class day’s routine."
    val weekendShowingNextNotice = if (bn)
        "আজ সাপ্তাহিক ছুটি (শুক্র–শনি) — তাই নিচে পরবর্তী কার্যদিবসের রুটিন দেখানো হচ্ছে।"
    else
        "Today is a weekend (Fri–Sat) — showing the next class day’s routine."
    val viewTodayFinished = if (bn) "আজকের শেষ ক্লাসগুলো দেখুন" else "View today’s finished classes"
    val viewNextDayRoutine = if (bn) "পরবর্তী কার্যদিবস দেখুন" else "Back to next class day"

    // Home Class-end notifications card
    val notifCardTitle = if (bn) "ক্লাস শেষের নোটিফিকেশন" else "Class-end notifications"
    val notifEnableBtn = if (bn) "চালু করুন" else "Enable"
    val notifDisableBtn = if (bn) "বন্ধ করুন" else "Disable"
    val notifEnabledStatus = if (bn) "চালু আছে" else "Enabled"
    val notifOffDesc = if (bn)
        "প্রতিটি ক্লাসের নির্ধারিত শেষ সময়ে একবার নোটিফিকেশন পেতে চালু করুন।"
    else
        "Tap to receive a single alert when each scheduled class ends."
    val notifDeniedMsg = if (bn)
        "নোটিফিকেশন অনুমতি দেওয়া হয়নি। চালু করতে App Settings → Notifications থেকে অনুমতি দিন।"
    else
        "Notification permission was denied. Enable it in Android App Settings → Notifications."
    val notifSystemBlockedMsg = if (bn)
        "ডিভাইসের App Settings থেকে এই অ্যাপের নোটিফিকেশন বন্ধ করা আছে।"
    else
        "Notifications are blocked in Android App Settings for this app."
    val notifAlarmUnsupportedMsg = if (bn)
        "এই ডিভাইসে background alarm সমর্থিত নয়; অ্যাপ খোলা থাকলে in-app timer কাজ করবে।"
    else
        "Background alarm scheduling is unsupported on this device; alerts work while the app is open."
    val notifScheduleFailedMsg = if (bn)
        "সিস্টেম রিমাইন্ডার সেট করা যায়নি। অ্যাপ খোলা থাকলে timer-এ অ্যালার্ট পাবেন।"
    else
        "Could not schedule system background alarms. In-app alerts will still fire while open."
    val notifOpenSettingsBtn = if (bn) "App Settings খুলুন" else "Open App Settings"
    val notifWeekendNoClassesMsg = if (bn)
        "আজ কোনো নির্ধারিত ক্লাস নেই (সাপ্তাহিক ছুটি বা ক্লাস নেই) — তাই আজ কোনো নোটিফিকেশন সেট করা হয়নি।"
    else
        "No scheduled classes today (weekend or no classes) — no alerts scheduled."
    val notifNoRemainingToday = if (bn)
        "আজ আর কোনো বাকি ক্লাস নেই। পরবর্তী ক্লাসের দিনে রিমাইন্ডার সেট হবে।"
    else
        "No remaining classes left today. Alerts will schedule on the next class day."
    val notifLimitationNote = if (bn)
        "অ্যাপ খোলা থাকলে নির্ধারিত শেষ সময়ে ঠিক একবার অ্যালার্ট যাবে। অ্যাপ সম্পূর্ণ বন্ধ বা force-stop থাকলে নির্দিষ্ট সময়ে নির্ভরযোগ্য নোটিফিকেশন পেতে server push (FCM) ও OS background অনুমতি প্রয়োজন।"
    else
        "Alerts fire once at class end while open. Reliable delivery when the app is completely closed requires server push (FCM) and OS background permission."
    val notifBgInexactHint = if (bn)
        "নোট: এই ডিভাইসে background-এ exact alarm সীমিত; অ্যাপ খোলা থাকলে ঠিক সময়ে, আর বন্ধ থাকলে server push (FCM) ছাড়া সঠিক সময়ে ডেলিভারি নিশ্চিত নয়।"
    else
        "Note: Exact OS background alarms are restricted here; delivery when closed cannot be guaranteed without server push (FCM)."
    fun notifScheduledSummary(count: Int, nextSubject: String? = null, nextTime: String? = null): String = if (bn) {
        val base = "আজকের বাকি ${LocaleUtils.num(count, lang)}টি ক্লাসের শেষের জন্য রিমাইন্ডার সেট হয়েছে (প্রতি ক্লাসে সর্বোচ্চ ১ বার)।"
        if (!nextSubject.isNullOrBlank() && !nextTime.isNullOrBlank()) {
            "$base পরবর্তী: $nextSubject ($nextTime)"
        } else base
    } else {
        val base = "Scheduled once each for $count remaining class(es) today."
        if (!nextSubject.isNullOrBlank() && !nextTime.isNullOrBlank()) {
            "$base Next: $nextSubject at $nextTime"
        } else base
    }

    // Tabs
    val tabHome = if (bn) "হোম" else "Home"
    val tabRoutine = if (bn) "রুটিন" else "Routine"
    val tabCalendar = if (bn) "ক্যালেন্ডার" else "Calendar"
    val tabExams = if (bn) "পরীক্ষা" else "Exams"
    val tabNotices = if (bn) "নোটিশ" else "Notices"
    val tabAdmin = if (bn) "অ্যাডমিন" else "Admin"

    // Auth
    val authSubtitle = if (bn)
        "১ম সেমিস্টার ২০২৬-এর ক্লাস রুটিন, পরীক্ষার সময়সূচি ও নোটিশ দেখতে আপনার Google অ্যাকাউন্ট দিয়ে সাইন ইন করুন।"
    else
        "Sign in with Google to access the 1st Semester 2026 class routine, exam countdowns, and official institute notices."
    val signInWithGoogle = if (bn) "Google দিয়ে সাইন ইন করুন" else "Sign in with Google"
    val readOnlyNote = if (bn)
        "শিক্ষার্থীদের জন্য শুধু দেখার সুবিধা। কেবল অনুমোদিত অ্যাডমিন তথ্য পরিবর্তন করতে পারবেন।"
    else
        "Read-only access for students. Only verified administrators can publish or edit updates."

    // Home
    val todaysClasses = if (bn) "আজকের ক্লাসসমূহ" else "Today’s Classes"
    val nextClass = if (bn) "পরবর্তী ক্লাস" else "Next Class"
    val currentClass = if (bn) "চলমান ক্লাস" else "Happening Now"
    val allFinishedTitle = if (bn) "আজকের সব ক্লাস শেষ" else "All classes finished today"
    val allFinishedDesc = if (bn) "ভালো বিশ্রাম নিন এবং আগামীকালের ক্লাসের জন্য প্রস্তুতি নিন।" else "Great job today. Review your notes for the next class day."
    val weekendTitle = if (bn) "সাপ্তাহিক ছুটি — কোনো ক্লাস নেই" else "Weekend — No Classes"
    val weekendDesc = if (bn) "শুক্রবার ও শনিবার ইনস্টিটিউটের নিয়মিত ক্লাস বন্ধ থাকে।" else "Regular classes run Sunday through Thursday (8:00 AM – 1:15 PM)."
    val upcomingExamSpotlight = if (bn) "আসন্ন পরীক্ষা" else "Next Exam"

    // Status chips & live class countdowns
    val statusLive = if (bn) "চলছে" else "Live now"
    val statusUpcoming = if (bn) "আসন্ন" else "Upcoming"
    val statusFinished = if (bn) "শেষ" else "Finished"

    fun endsInLabel(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(1)
        val hrs = safe / 60
        val rem = safe % 60
        return if (bn) {
            when {
                hrs == 0 -> "শেষ হতে ${LocaleUtils.num(safe, lang)} মি. বাকি"
                rem == 0 -> "শেষ হতে ${LocaleUtils.num(hrs, lang)} ঘণ্টা বাকি"
                else -> "শেষ হতে ${LocaleUtils.num(hrs, lang)} ঘ. ${LocaleUtils.num(rem, lang)} মি. বাকি"
            }
        } else {
            when {
                hrs == 0 -> "Ends in $safe min"
                rem == 0 -> "Ends in ${hrs}h"
                else -> "Ends in ${hrs}h ${rem}m"
            }
        }
    }

    fun startsInLabel(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(1)
        val hrs = safe / 60
        val rem = safe % 60
        return if (bn) {
            when {
                hrs == 0 -> "শুরু হতে ${LocaleUtils.num(safe, lang)} মি. বাকি"
                rem == 0 -> "শুরু হতে ${LocaleUtils.num(hrs, lang)} ঘণ্টা বাকি"
                else -> "শুরু হতে ${LocaleUtils.num(hrs, lang)} ঘ. ${LocaleUtils.num(rem, lang)} মি. বাকি"
            }
        } else {
            when {
                hrs == 0 -> "Starts in $safe min"
                rem == 0 -> "Starts in ${hrs}h"
                else -> "Starts in ${hrs}h ${rem}m"
            }
        }
    }
    val statusCompleted = if (bn) "সম্পন্ন" else "Completed"
    val statusInProgress = if (bn) "পরীক্ষা চলছে" else "In progress"
    val freePeriodLabel = if (bn) "ফ্রি পিরিয়ড" else "Free Period"
    val freePeriodDesc = if (bn) "এই পিরিয়ডে কোনো নির্ধারিত ক্লাস নেই।" else "No scheduled lecture during this slot."
    val noClassesLabel = if (bn) "কোনো ক্লাস নেই" else "No Classes"

    // Card labels
    val room = if (bn) "রুম" else "Room"
    val code = if (bn) "কোড" else "Code"
    val note = if (bn) "নোট" else "Note"
    val combinedBreakdown = if (bn) "৪৫ মি. পিরিয়ড বিভাজন" else "45-min slot breakdown"
    val totalExamsLabel = if (bn) "মোট পরীক্ষা" else "Total Exams"
    val examTimeSummary = if (bn) "সময়: সকাল ৯:০০ – ১০:০০" else "Time: 9:00 AM – 10:00 AM"
    val pinned = if (bn) "পিন করা" else "Pinned"
    val unsafeImageBlocked = if (bn) "নিরাপদ নয় এমন ছবির লিংক ব্লক করা হয়েছে" else "Image blocked: host is not in the safe allowlist"

    // Sync / Offline
    val offlineBanner = if (bn) "অফলাইন/ক্যাশ করা তথ্য দেখানো হচ্ছে" else "Showing cached offline data"
    val bundledBanner = if (bn) "ডিফল্ট ২০২৬ সময়সূচি (ক্লাউড সিঙ্ক প্রস্তুত)" else "Showing bundled 2026 schedule"
    val cloudSynced = if (bn) "ক্লাউড সিঙ্ক সক্রিয়" else "Synced"
    val retry = if (bn) "আবার চেষ্টা করুন" else "Retry"

    // Calendar
    val today = if (bn) "আজ" else "Today"
    val selectedDaySchedule = if (bn) "নির্বাচিত দিনের সময়সূচি" else "Schedule for selected date"
    val examsOnDay = if (bn) "এই দিনের পরীক্ষা" else "Exams on this day"
    val classesOnDay = if (bn) "নিয়মিত ক্লাস" else "Regular classes"

    // Countdown units
    val unitDays = if (bn) "দিন" else "d"
    val unitHours = if (bn) "ঘণ্টা" else "h"
    val unitMins = if (bn) "মিনিট" else "m"
    val unitSecs = if (bn) "সে." else "s"

    // Empty / Error
    val noNoticesTitle = if (bn) "কোনো নোটিশ নেই" else "No notices yet"
    val noNoticesDesc = if (bn) "নতুন নোটিশ প্রকাশিত হলে এখানে দেখা যাবে।" else "Institute announcements will appear here once published."
    val noExamsTitle = if (bn) "কোনো পরীক্ষা নেই" else "No exams scheduled"

    // Settings
    val settingsTitle = if (bn) "সেটিংস ও থিম" else "Settings & Theme"
    val languageLabel = if (bn) "ভাষা (Language)" else "Language"
    val themeLabel = if (bn) "থিম মোড" else "Theme Mode"
    val themeSystem = if (bn) "সিস্টেম" else "System"
    val themeLight = if (bn) "হালকা" else "Light"
    val themeDark = if (bn) "ডার্ক" else "Dark"
    val winterThemeLabel = if (bn) "অটো সিজনাল থিম (রাজশাহী)" else "Auto Seasonal Theme"
    val winterThemeHint = if (bn) "তারিখ অনুযায়ী রাজশাহীর ৬ ঋতু ও রমজানের হালকা অ্যাকসেন্ট (Lite মোডে বন্ধ থাকে)।" else "Subtle Rajshahi seasonal & Ramadan accents based on local date (disabled in Lite mode)."
    val winterGreeting = if (bn) "শীতের শুভেচ্ছা • শান্ত ও মনোযোগী পড়াশোনা হোক" else "Warm winter wishes • Focused study days"
    val winterBadgeLabel = if (bn) "শীতকালীন" else "Winter"
    val adminTabTheme = if (bn) "থিম" else "Theme"
    val ramadanOverrideTitle = if (bn) "রমজান থিম তারিখ সেটিংস" else "Ramadan Theme Dates"
    val ramadanOverrideDesc = if (bn) "বাংলাদেশের স্থানীয় চাঁদ দেখার তারিখ অনুযায়ী রমজান থিম অটোমেটিক চলবে অথবা নির্দিষ্ট তারিখ দিন।" else "Ramadan uses the Islamic calendar with Bangladesh offset, or a custom local date range."
    val ramadanModeAuto = if (bn) "অটো (হিজরি)" else "Auto (Hijri)"
    val ramadanModeCustom = if (bn) "কাস্টম তারিখ" else "Custom Range"
    val ramadanModeOff = if (bn) "বন্ধ" else "Off"
    val ramadanStartDateLabel = if (bn) "শুরুর তারিখ (YYYY-MM-DD)" else "Start date (YYYY-MM-DD)"
    val ramadanEndDateLabel = if (bn) "শেষের তারিখ (YYYY-MM-DD)" else "End date (YYYY-MM-DD)"
    val ramadanOffsetLabel = if (bn) "বাংলাদেশ দিন সমন্বয়" else "Bangladesh day offset"
    val ramadanSaveBtn = if (bn) "সেভ করুন" else "Save Dates"
    val ramadanResetBtn = if (bn) "অটো রিসেট" else "Reset Auto"
    val ramadanInvalidRange = if (bn) "সঠিক YYYY-MM-DD তারিখ দিন (সর্বোচ্চ ৩৫ দিন)।" else "Enter valid YYYY-MM-DD dates (start <= end, max 35 days)."
    val ramadanStatusActive = if (bn) "বর্তমানে সক্রিয়" else "Active today"
    val ramadanStatusInactive = if (bn) "বর্তমানে নিষ্ক্রিয়" else "Not active today"
    val ramadanSourceAuto = if (bn) "উৎস: ইসলামিক ক্যালেন্ডার" else "Source: Islamic calendar"
    val ramadanSourceOverride = if (bn) "উৎস: অ্যাডমিন ওভাররাইড" else "Source: Admin override"
    val ramadanSourceOff = if (bn) "উৎস: অ্যাডমিন দ্বারা বন্ধ" else "Source: Disabled by admin"
    val performanceLabel = if (bn) "পারফরম্যান্স মোড" else "Performance Mode"
    val perfAuto = if (bn) "অটো" else "Auto"
    val perfLite = if (bn) "লাইট" else "Lite"
    val perfFull = if (bn) "ফুল" else "Full"
    val perfHint = if (bn) "লাইট মোডে অ্যানিমেশন ও গ্লাস ইফেক্ট বন্ধ থাকে।" else "Lite mode disables animations and translucent gradient layers."
    val displaySizeLabel = if (bn) "সবকিছুর সাইজ (ছোট / বড়)" else "Display & Text Size"
    val displaySizeHint = if (bn) "অ্যাপের লেখা, কার্ড, বাটন ও আইকন ছোট বা বড় করুন।" else "Resize all text, cards, buttons, and icons across the app."
    val sizeSmall = if (bn) "ছোট" else "Small"
    val sizeNormal = if (bn) "মাঝারি" else "Normal"
    val sizeLarge = if (bn) "বড়" else "Large"
    val sizeXLarge = if (bn) "অনেক বড়" else "XL"
    val sizeReset = if (bn) "রিসেট" else "Reset"
    val accentSwatches = if (bn) "গ্রেডিয়েন্ট থিম রং" else "Gradient Theme Swatches"
    val customColorLabel = if (bn) "কাস্টম হেক্স রং (#RRGGBB)" else "Custom Hex Color (#RRGGBB)"
    val apply = if (bn) "প্রয়োগ" else "Apply"
    val remindersLabel = if (bn) "ক্লাস শেষের নোটিফিকেশন" else "Class-end reminders"
    val remindersDesc = if (bn)
        "প্রতিটি ক্লাস শেষ হওয়ার সময় একবার নোটিফিকেশন পাঠাবে। ডিভাইসের ব্যাটারি সেভার বা অ্যাপ ফোর্স-স্টপ করলে রিমাইন্ডার বিলম্বিত হতে পারে।"
    else
        "Sends one alert when each scheduled class ends. Battery optimization or force-stopping the app may delay alarms."
    val accountLabel = if (bn) "অ্যাকাউন্ট" else "Account"
    val roleAdmin = if (bn) "অনুমোদিত অ্যাডমিন" else "Verified Admin"
    val roleStudent = if (bn) "শিক্ষার্থী (শুধু দেখা যাবে)" else "Student (Read-only)"
    val signOut = if (bn) "সাইন আউট" else "Sign out"
    val openAdminPanel = if (bn) "অ্যাডমিন প্যানেল খুলুন" else "Open Admin Panel"
    val createdBy = "Created by Sakib Sadman"

    // App Updates (GitHub Releases)
    val nextClassBadge = if (bn) "পরের ক্লাস" else "Next class"
    val nextExamBadge = if (bn) "পরবর্তী পরীক্ষা" else "Next exam"
    val updateBannerTitle = if (bn) "নতুন আপডেট এসেছে" else "New update available"
    val updateDownloadBtn = if (bn) "আপডেট ডাউনলোড" else "Download"
    val updateLaterBtn = if (bn) "পরে" else "Later"
    val updateDismissDesc = if (bn) "বন্ধ করুন" else "Dismiss"
    val updateSectionLabel = if (bn) "অ্যাপ ভার্সন ও আপডেট" else "App version & updates"
    val updateCheckBtn = if (bn) "আপডেট চেক করুন" else "Check for updates"
    val updateChecking = if (bn) "চেক করা হচ্ছে..." else "Checking..."
    val updateUpToDate = if (bn) "আপনার অ্যাপটি সর্বশেষ ভার্সনে আছে।" else "You’re on the latest version."
    val updateCheckFailed = if (bn)
        "আপডেট চেক করা যায়নি। ইন্টারনেট সংযোগ বা রিলিজ পেজ যাচাই করুন।"
    else
        "Could not check for updates. Verify your connection or check later."
    val updateOpenPageBtn = if (bn) "রিলিজ পেজ" else "Releases"
    fun updateBannerSubtitle(newVer: String, currentVer: String): String = if (bn) {
        "নতুন ভার্সন v${LocaleUtils.localizeDigits(newVer, lang)} পাওয়া যাচ্ছে (বর্তমান: v${LocaleUtils.localizeDigits(currentVer, lang)})। নতুন APK ডাউনলোড করে ইনস্টল করুন।"
    } else {
        "Version v$newVer is ready (installed: v$currentVer). Download and install the latest APK."
    }
    fun currentVersionText(ver: String): String = if (bn) {
        "বর্তমান ভার্সন: v${LocaleUtils.localizeDigits(ver, lang)}"
    } else {
        "Installed version: v$ver"
    }
    val updateReadyToInstallTitle = if (bn) "ইনস্টল করার জন্য প্রস্তুত" else "Ready to install"
    val updateDownloadingTitle = if (bn) "আপডেট ডাউনলোড হচ্ছে..." else "Downloading update..."
    val updateInstallBtn = if (bn) "ইনস্টল করুন" else "Install"
    val updateCancelBtn = if (bn) "বাতিল" else "Cancel"
    val updateRetryBtn = if (bn) "আবার চেষ্টা করুন" else "Retry"
    val updatePreparingDownload = if (bn) "ডাউনলোড শুরু হচ্ছে..." else "Starting download..."
    val updateNoNotes = if (bn) {
        "বাগ ফিক্স, পারফরম্যান্স উন্নতি ও সর্বশেষ আপডেট।"
    } else {
        "Bug fixes, stability improvements, and latest schedule updates."
    }
    val updateAllowInstallTitle = if (bn) {
        "এই অ্যাপ থেকে ইনস্টলের অনুমতি দিন"
    } else {
        "Allow install from this app"
    }
    val updateAllowInstallDesc = if (bn) {
        "সেটিংস থেকে RGSI INSIDER-এর জন্য \"Install unknown apps\" চালু করে ফিরে আসুন, তারপর ইনস্টল করুন।"
    } else {
        "Turn on \"Install unknown apps\" for RGSI INSIDER, then return here to finish installing."
    }
    val updateOpenSettingsBtn = if (bn) "সেটিংস খুলুন" else "Open settings"
    val updateDownloadFailed = if (bn) {
        "সরাসরি APK ডাউনলোড করা যায়নি। আবার চেষ্টা করুন অথবা রিলিজ পেজ খুলুন।"
    } else {
        "Could not download the APK directly. Try again or open the Releases page."
    }
    val updateInstallFailed = if (bn) {
        "ইনস্টলার চালু করা যায়নি। রিলিজ পেজ থেকে ম্যানুয়ালি ইনস্টল করুন।"
    } else {
        "Could not launch the installer. Open the Releases page to install manually."
    }
    fun updateWhatsNewTitle(ver: String): String = if (bn) {
        "নতুন যা আছে (${LocaleUtils.localizeDigits(ver, lang)})"
    } else {
        "What's new in $ver"
    }

    // Admin
    val adminTitle = if (bn) "অ্যাডমিন প্যানেল" else "Admin Panel"
    val adminSubtitle = if (bn) "Department, Teacher, রুটিন, পরীক্ষা ও নোটিশ পরিচালনা করুন" else "Manage departments, teachers, routine, exams, and notices"
    val seedDefaults = if (bn) "ডিফল্ট ২০২৬ ডাটা সিঙ্ক" else "Seed 2026 Defaults"
    val add = if (bn) "যোগ করুন" else "Add"
    val edit = if (bn) "সম্পাদনা" else "Edit"
    val delete = if (bn) "মুছুন" else "Delete"
    val save = if (bn) "সংরক্ষণ" else "Save"
    val cancel = if (bn) "বাতিল" else "Cancel"

    // Department & First-Time Setup
    val departmentLabel = if (bn) "Department (বিভাগ)" else "Department"
    val setupTitle = if (bn) "আপনার Department নির্বাচন করুন" else "Choose your Department"
    val setupSubtitle = if (bn) "প্রথমবার সেটআপ — পরে যেকোনো সময় Settings থেকে পরিবর্তন করতে পারবেন।" else "First-time setup — you can change this anytime in Settings."
    val setupContinueBtn = if (bn) "শুরু করুন" else "Continue"
    val setupTeacherStepTitle = if (bn) "Teacher View (ঐচ্ছিক)" else "Teacher View (Optional)"
    val setupTeacherStepDesc = if (bn) "নির্বাচন না করলে পুরো department-এর routine দেখাবে। Teacher বেছে নিলে শুধু ঐ teacher-এর ক্লাসগুলো দেখাবে।" else "Leave unselected for the full department routine, or pick a teacher to see only their classes."
    val fullDepartmentRoutine = if (bn) "পুরো Department Routine (শিক্ষার্থী)" else "Full Department Routine"
    val fullRoutineShort = if (bn) "পুরো রুটিন" else "Full Routine"
    val teacherViewLabel = if (bn) "Teacher View" else "Teacher View"
    val teacherViewOff = if (bn) "বন্ধ (সব ক্লাস)" else "Off (All classes)"
    val noTeachersInDept = if (bn) "এই department-এ এখনো কোনো teacher যোগ করা হয়নি।" else "No teachers added for this department yet."
    val deptRoutineEmptyTitle = if (bn) "এই department-এর routine এখনো যোগ করা হয়নি" else "Routine for this department has not been added yet"
    val deptRoutineEmptyDesc = if (bn) "Admin এই department-এর routine যোগ করলে এখানে স্বয়ংক্রিয়ভাবে দেখা যাবে।" else "Once an admin adds this department's routine, it will appear here automatically."
    val deptExamsEmptyTitle = if (bn) "এই department-এর পরীক্ষা এখনো যোগ করা হয়নি" else "No exams added for this department yet"
    val deptNoticesEmptyTitle = if (bn) "এই department-এর কোনো নোটিশ নেই" else "No notices for this department yet"
    val teacherNoClassesTitle = if (bn) "এই teacher-এর কোনো ক্লাস নেই" else "No classes for this teacher"
    val teacherNoClassesDesc = if (bn) "এই দিনে নির্বাচিত teacher-এর কোনো ক্লাস নির্ধারিত নেই।" else "No classes are scheduled for the selected teacher on this day."
    val tabTeachers = if (bn) "Teachers" else "Teachers"
    val tabDepartments = if (bn) "Departments" else "Departments"
    val adminDeptRequired = if (bn) "Department নির্বাচন বাধ্যতামূলক।" else "Department selection is required."
    val adminActiveLabel = if (bn) "সক্রিয় (Active)" else "Active"
    val adminInactiveLabel = if (bn) "নিষ্ক্রিয় (Inactive)" else "Inactive"
    val adminDisplayOrderLabel = if (bn) "Display Order" else "Display Order"
    val adminFilterDeptLabel = if (bn) "Department অনুযায়ী দেখুন:" else "Managing department:"

    // Institute-wide Teacher Setup & Cross-Department Teacher Schedule
    val setupHeroSubtitle = if (bn)
        "প্রথমবার সেটআপ — Teacher হিসেবে অথবা Department বেছে নিয়ে শিক্ষার্থী হিসেবে শুরু করুন।"
    else
        "First-time setup — start as a Teacher or choose your Department as a student."
    val setupTeacherHint = if (bn)
        "Teacher বেছে নিলে সব department-এর রুটিন থেকে আপনার সব ক্লাস দেখাবে। তখন Department নির্বাচন বাধ্যতামূলক নয়।"
    else
        "Pick a teacher to view all their classes across every department. Department selection is optional when a teacher is selected."
    val chooseTeacherBtn = if (bn) "Choose a teacher" else "Choose a teacher"
    val changeTeacherBtn = if (bn) "Change teacher" else "Change teacher"
    val continueWithoutTeacher = if (bn) "Continue without teacher" else "Continue without teacher"
    val continueAsTeacherBtn = "View Teacher Schedule"
    val searchTeacherPlaceholder = if (bn) "শিক্ষকের নাম বা কোড লিখুন (যেমন: ANA)" else "Search teacher name or code (e.g. ANA)"
    val noMatchingTeacher = if (bn) "কোনো teacher পাওয়া যায়নি।" else "No matching teacher found."
    val teacherScheduleTitle = if (bn) "Teacher Schedule" else "Teacher Schedule"
    val teacherNoScheduleFound = if (bn) "এই teacher-এর কোনো class schedule পাওয়া যায়নি" else "No class schedule found for this teacher"
    val teacherNoScheduleDesc = if (bn) "কোনো department-এর রুটিনে এই teacher-এর ক্লাস এখনো যোগ করা হয়নি।" else "No classes are currently assigned to this teacher in any department routine."
    val viewModeToday = if (bn) "Today" else "Today"
    val viewModeFullWeek = if (bn) "Full Week" else "Full Week"
    val filterAllDays = if (bn) "সব দিন" else "All"
    val studentDeptViewBtn = if (bn) "Student / Department view" else "Student / Department view"
    val infoNotAdded = if (bn) "তথ্য যোগ করা হয়নি" else "Not added yet"
    val selectDeptToContinue = if (bn) "Student view-এর জন্য একটি Department নির্বাচন করুন" else "Select a Department for student view"
    val deptOptionalWhenTeacher = if (bn) "ঐচ্ছিক — Teacher নির্বাচিত আছে" else "Optional — Teacher selected"
    val orDividerLabel = if (bn) "অথবা (শিক্ষার্থী হিসেবে)" else "OR (Student View)"
    val clearSelection = if (bn) "বাদ দিন" else "Clear"
    fun teacherStatsSummary(classCount: Int, periodCount: Int, deptCount: Int): String = if (bn) {
        "${LocaleUtils.num(classCount, lang)}টি ক্লাস • ${LocaleUtils.num(periodCount, lang)} পিরিয়ড • ${LocaleUtils.num(deptCount, lang)}টি বিভাগ"
    } else {
        "$classCount classes • $periodCount periods • $deptCount dept(s)"
    }

    // Department Routine Review Status ("Admin review needed")
    val adminReviewNeededBadge = "Admin review needed"
    val routineReviewBannerTitle = if (bn)
        "Admin review needed — যাচাই বাকি"
    else
        "Admin review needed"
    val routineReviewBannerDesc = if (bn)
        "এটি প্রাথমিক কপি হিসেবে দেখানো হচ্ছে; Admin এখনো এই department-এর রুটিন যাচাই বা নিশ্চিত করেননি। এটিকে চূড়ান্ত official routine হিসেবে ধরবেন না।"
    else
        "This is an initial copy pending admin verification. Do not treat it as the confirmed official routine yet."
    val adminReviewBannerDesc = if (bn)
        "এই department-এর রুটিন এখনো যাচাই করা হয়নি। সম্পাদনা শেষে নিশ্চিত করলে শিক্ষার্থীদের স্ক্রিন থেকে “Admin review needed” লেবেল সরে যাবে।"
    else
        "This department's routine is still flagged as an unverified initial copy. Confirm it after reviewing to remove the “Admin review needed” label for students."
    val adminRoutineConfirmedBadge = if (bn) "রুটিন নিশ্চিতকৃত" else "Routine confirmed"
    val adminConfirmRoutineBtn = if (bn) "রুটিন নিশ্চিত করুন" else "Confirm routine"
    val adminMarkNeedsReviewBtn = if (bn) "Review চিহ্ন দিন" else "Mark review needed"
    val adminRoutineReviewedSwitchLabel = if (bn) "রুটিন যাচাই/নিশ্চিতকৃত (Admin confirmed)" else "Routine confirmed (hide review badge)"
    val adminReviewConfirmedToast = if (bn)
        "রুটিন নিশ্চিত করা হয়েছে — “Admin review needed” লেবেল সরানো হয়েছে।"
    else
        "Routine confirmed — “Admin review needed” label removed."
    val adminReviewMarkedToast = if (bn)
        "রুটিনটি “Admin review needed” হিসেবে চিহ্নিত করা হয়েছে।"
    else
        "Routine marked as “Admin review needed”."

    // Teacher selection validation & local storage error messages
    val selectTeacherError = "Select a teacher"
    val selectTeacherErrorDetail = if (bn)
        "Select a teacher — অনুগ্রহ করে একজন teacher নির্বাচন করুন অথবা নিচ থেকে Department বেছে নিন।"
    else
        "Select a teacher to continue, or choose a Department below."
    val selectDepartmentError = if (bn)
        "অনুগ্রহ করে একটি Department নির্বাচন করুন।"
    else
        "Please select a department to continue."
    val confirmSelectionBtn = if (bn) "নির্বাচন নিশ্চিত করুন" else "Select"
    val selectedStateBadge = if (bn) "নির্বাচিত" else "Selected"
    val storageErrorTitle = if (bn)
        "নির্বাচন সেভ বা লোড করতে সমস্যা হয়েছে"
    else
        "Could not save or load selection"

    // Shared LPG (Photogrammetry · Land Resources · Geoinformatics)
    val lpgSharedChipLabel = if (bn) "LPG (যৌথ)" else "LPG (Shared)"
    val lpgSharedBannerTitle = if (bn) "LPG যৌথ রুটিন (৩ বিভাগ)" else "LPG Shared Schedule (3 Depts)"
    val lpgSharedBannerDesc = if (bn)
        "এখানে কোনো ক্লাস যোগ, সম্পাদনা বা মুছলে Photogrammetry, Land Resources ও Geoinformatics—তিন department-এর রুটিনেই একই পরিবর্তন সেভ হবে। শুধু এক department-এর আলাদা ক্লাস সম্পাদনা করতে ওপরে সেই department-এর chip বেছে নিন।"
    else
        "Adding, editing, or deleting a class here updates Photogrammetry, Land Resources, and Geoinformatics together. Select an individual department chip above for a single-department class."
    val lpgEditorNotice = if (bn)
        "যৌথ LPG রুটিন: সংরক্ষণ করলে Photogrammetry, Land Resources ও Geoinformatics—তিন বিভাগেই আপডেট হবে।"
    else
        "Shared LPG schedule: saving updates Photogrammetry, Land Resources, and Geoinformatics together."
    val lpgSharedSavedToast = if (bn)
        "LPG যৌথ রুটিন তিন বিভাগেই সংরক্ষিত হয়েছে।"
    else
        "Shared LPG class saved to all 3 departments."
    val lpgSharedDeletedToast = if (bn)
        "LPG যৌথ ক্লাস তিন বিভাগ থেকেই মুছে ফেলা হয়েছে।"
    else
        "Shared LPG class deleted from all 3 departments."
    val lpgConfirmAllBtn = if (bn) "তিন বিভাগের রুটিন নিশ্চিত করুন" else "Confirm all 3 routines"
    val lpgAllConfirmedBadge = if (bn) "তিন বিভাগের রুটিন নিশ্চিতকৃত" else "All 3 routines confirmed"
    val lpgTapForDetails = if (bn) "বিস্তারিত" else "Details"
    fun lpgPartialBadge(count: Int): String = if (bn) {
        "${LocaleUtils.num(count, lang)}/৩ বিভাগে আছে"
    } else {
        "$count/3 depts"
    }
}


