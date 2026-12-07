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

    val appTitle = "RGSI Class Routine"
    val instituteName = if (bn) DefaultScheduleData.INSTITUTE_NAME_BN else DefaultScheduleData.INSTITUTE_NAME_EN
    val semesterLabel = if (bn) DefaultScheduleData.SEMESTER_BN else DefaultScheduleData.SEMESTER_EN
    val classStartInfo = if (bn) "ক্লাস শুরু: ১১ অক্টোবর ২০২৬" else "Classes start: 11 Oct 2026"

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

    // Status chips
    val statusLive = if (bn) "চলছে" else "Live now"
    val statusUpcoming = if (bn) "আসন্ন" else "Upcoming"
    val statusFinished = if (bn) "শেষ" else "Finished"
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
    val performanceLabel = if (bn) "পারফরম্যান্স মোড" else "Performance Mode"
    val perfAuto = if (bn) "অটো" else "Auto"
    val perfLite = if (bn) "লাইট" else "Lite"
    val perfFull = if (bn) "ফুল" else "Full"
    val perfHint = if (bn) "লাইট মোডে অ্যানিমেশন ও গ্লাস ইফেক্ট বন্ধ থাকে।" else "Lite mode disables animations and translucent gradient layers."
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

    // Admin
    val adminTitle = if (bn) "অ্যাডমিন প্যানেল" else "Admin Panel"
    val adminSubtitle = if (bn) "রুটিন, পরীক্ষা ও নোটিশ পরিচালনা করুন" else "Manage routine, exams, and notices"
    val seedDefaults = if (bn) "ডিফল্ট ২০২৬ ডাটা সিঙ্ক" else "Seed 2026 Defaults"
    val add = if (bn) "যোগ করুন" else "Add"
    val edit = if (bn) "সম্পাদনা" else "Edit"
    val delete = if (bn) "মুছুন" else "Delete"
    val save = if (bn) "সংরক্ষণ" else "Save"
    val cancel = if (bn) "বাতিল" else "Cancel"
}
