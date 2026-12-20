package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.AppLanguage
import java.util.Calendar
import java.util.TimeZone

/**
 * Traditional 6-season calendar for Rajshahi, Bangladesh, plus a neutral [NONE] fallback
 * when the device date cannot be reliably determined or seasonal styling is disabled.
 */
enum class AppSeason(val key: String) {
    NONE("none"),
    WINTER("winter"),
    SPRING("spring"),
    SUMMER("summer"),
    MONSOON("monsoon"),
    AUTUMN("autumn"),
    LATE_AUTUMN("late_autumn"),
    RAMADAN("ramadan")
}

/**
 * Admin-configurable mode controlling how Ramadan dates are determined.
 * Default [AUTO] uses the Islamic (Hijri) calendar adjusted by [RamadanConfig.bangladeshDayOffset].
 */
enum class RamadanOverrideMode(val key: String) {
    AUTO("auto"),
    CUSTOM_RANGE("custom_range"),
    OFF("off");

    companion object {
        fun fromKey(raw: String?): RamadanOverrideMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

@Immutable
data class RamadanConfig(
    val mode: RamadanOverrideMode = RamadanOverrideMode.AUTO,
    val startDateIso: String = "",
    val endDateIso: String = "",
    val bangladeshDayOffset: Int = 1
)

@Immutable
data class RamadanResolution(
    val isActive: Boolean,
    val source: String,
    val hijriYear: Int? = null,
    val hijriDay: Int? = null
)

/**
 * Pure, dependency-free Ramadan date resolver supporting:
 * 1. Explicit admin date-range override (Bangladesh local inclusive YYYY-MM-DD..YYYY-MM-DD).
 * 2. Admin force-off switch.
 * 3. Automatic Islamic (Hijri) civil calendar conversion with configurable Bangladesh moon-sighting offset.
 *
 * Never assumes fixed Gregorian dates; automatically stops outside the resolved range.
 */
object RamadanCalendar {

    private const val MAX_CUSTOM_RANGE_DAYS = 35L
    const val MIN_DAY_OFFSET = -2
    const val MAX_DAY_OFFSET = 2

    fun isValidIsoDate(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.length != 10 || clean[4] != '-' || clean[7] != '-') return false
        val y = clean.substring(0, 4).toIntOrNull() ?: return false
        val m = clean.substring(5, 7).toIntOrNull() ?: return false
        val d = clean.substring(8, 10).toIntOrNull() ?: return false
        if (y !in 1970..2100 || m !in 1..12) return false
        val maxDay = when (m) {
            2 -> if ((y % 4 == 0 && y % 100 != 0) || (y % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return d in 1..maxDay
    }

    fun isValidCustomRange(startIso: String, endIso: String): Boolean {
        if (!isValidIsoDate(startIso) || !isValidIsoDate(endIso)) return false
        val startJd = isoToJulianDay(startIso.trim()) ?: return false
        val endJd = isoToJulianDay(endIso.trim()) ?: return false
        return endJd >= startJd && (endJd - startJd) <= MAX_CUSTOM_RANGE_DAYS
    }

    fun gregorianToJulianDay(year: Int, month1Based: Int, dayOfMonth: Int): Long {
        val a = (14 - month1Based) / 12
        val y = year + 4800 - a
        val m = month1Based + 12 * a - 3
        return dayOfMonth.toLong() +
            ((153L * m + 2L) / 5L) +
            365L * y +
            y / 4L -
            y / 100L +
            y / 400L -
            32045L
    }

    fun julianDayToHijri(jd: Long): Triple<Int, Int, Int> {
        val l0 = jd - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val month = ((24L * l2) / 709L).toInt()
        val day = (l2 - (709L * month) / 24L).toInt()
        val year = (30L * n + j - 30L).toInt()
        return Triple(year, month, day)
    }

    fun isoToJulianDay(raw: String): Long? {
        if (!isValidIsoDate(raw)) return null
        val clean = raw.trim()
        val y = clean.substring(0, 4).toInt()
        val m = clean.substring(5, 7).toInt()
        val d = clean.substring(8, 10).toInt()
        return gregorianToJulianDay(y, m, d)
    }

    fun resolveForDate(
        year: Int,
        month1Based: Int,
        dayOfMonth: Int,
        config: RamadanConfig = RamadanConfig()
    ): RamadanResolution {
        if (year !in 1970..2100 || month1Based !in 1..12) {
            return RamadanResolution(isActive = false, source = "invalid")
        }
        val maxDay = when (month1Based) {
            2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        if (dayOfMonth !in 1..maxDay) {
            return RamadanResolution(isActive = false, source = "invalid")
        }

        if (config.mode == RamadanOverrideMode.OFF) {
            return RamadanResolution(isActive = false, source = "admin_off")
        }

        val todayJd = gregorianToJulianDay(year, month1Based, dayOfMonth)
        if (config.mode == RamadanOverrideMode.CUSTOM_RANGE) {
            if (isValidCustomRange(config.startDateIso, config.endDateIso)) {
                val startJd = isoToJulianDay(config.startDateIso)!!
                val endJd = isoToJulianDay(config.endDateIso)!!
                val inside = todayJd in startJd..endJd
                return RamadanResolution(
                    isActive = inside,
                    source = "admin_override",
                    hijriDay = if (inside) (todayJd - startJd + 1L).toInt() else null
                )
            }
            // Fall through safely to automatic Islamic calendar if saved override is invalid
        }

        val safeOffset = config.bangladeshDayOffset.coerceIn(MIN_DAY_OFFSET, MAX_DAY_OFFSET)
        val (hYear, hMonth, hDay) = julianDayToHijri(todayJd - safeOffset)
        return RamadanResolution(
            isActive = hMonth == 9,
            source = "islamic_calendar",
            hijriYear = hYear,
            hijriDay = if (hMonth == 9) hDay else null
        )
    }

    fun resolveFromMillis(
        timeMillis: Long?,
        config: RamadanConfig = RamadanConfig(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): RamadanResolution {
        if (timeMillis == null || timeMillis == Long.MIN_VALUE || timeMillis == Long.MAX_VALUE) {
            return RamadanResolution(isActive = false, source = "invalid")
        }
        return try {
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = timeMillis
            }
            resolveForDate(
                year = cal.get(Calendar.YEAR),
                month1Based = cal.get(Calendar.MONTH) + 1,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                config = config
            )
        } catch (_: Throwable) {
            RamadanResolution(isActive = false, source = "invalid")
        }
    }
}

/**
 * Single source of truth for the active visual theme.
 * Guarantees at most one active theme at a time (never stacks Ramadan with another season):
 * - Off in Lite mode or when seasonal theming is disabled.
 * - Ramadan takes precedence during its resolved Bangladesh date range.
 * - Falls back immediately to the Rajshahi 6-season calendar once Ramadan ends.
 */
fun resolveEffectiveSeason(
    timeMillis: Long?,
    seasonalEnabled: Boolean,
    isLiteMode: Boolean,
    ramadanConfig: RamadanConfig = RamadanConfig(),
    timeZone: TimeZone = TimeZone.getDefault()
): AppSeason {
    if (!seasonalEnabled || isLiteMode) return AppSeason.NONE
    val ramadan = RamadanCalendar.resolveFromMillis(timeMillis, ramadanConfig, timeZone)
    if (ramadan.isActive) return AppSeason.RAMADAN
    return RajshahiSeasonCalendar.detectSeasonFromMillis(timeMillis, timeZone)
}

/**
 * Pure, dependency-free season detector using the device's local calendar date.
 * Covers all 365/366 days cleanly with zero gaps, zero overlaps, and safe invalid-date fallback.
 *
 * Approximate Gregorian mapping for Rajshahi, Bangladesh (Bangla 6-season cycle):
 * - Winter (শীত / Sheet):          Dec 15 – Feb 12
 * - Spring (বসন্ত / Basanta):       Feb 13 – Apr 13
 * - Summer (গ্রীষ্ম / Grishma):      Apr 14 – Jun 14
 * - Monsoon (বর্ষা / Barsha):       Jun 15 – Aug 15
 * - Autumn (শরৎ / Sharat):         Aug 16 – Oct 15
 * - Late Autumn (হেমন্ত / Hemanta): Oct 16 – Dec 14
 */
object RajshahiSeasonCalendar {

    fun detectSeason(month1Based: Int, dayOfMonth: Int): AppSeason {
        if (month1Based !in 1..12) return AppSeason.NONE
        val maxDay = when (month1Based) {
            2 -> 29
            4, 6, 9, 11 -> 30
            else -> 31
        }
        if (dayOfMonth !in 1..maxDay) return AppSeason.NONE

        val mmdd = month1Based * 100 + dayOfMonth
        return when {
            mmdd >= 1215 || mmdd <= 212 -> AppSeason.WINTER
            mmdd in 213..413 -> AppSeason.SPRING
            mmdd in 414..614 -> AppSeason.SUMMER
            mmdd in 615..815 -> AppSeason.MONSOON
            mmdd in 816..1015 -> AppSeason.AUTUMN
            mmdd in 1016..1214 -> AppSeason.LATE_AUTUMN
            else -> AppSeason.NONE
        }
    }

    fun detectSeasonFromMillis(
        timeMillis: Long?,
        timeZone: TimeZone = TimeZone.getDefault()
    ): AppSeason {
        if (timeMillis == null || timeMillis == Long.MIN_VALUE || timeMillis == Long.MAX_VALUE) {
            return AppSeason.NONE
        }
        return try {
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = timeMillis
            }
            val year = cal.get(Calendar.YEAR)
            if (year < 1970 || year > 2100) return AppSeason.NONE
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            detectSeason(month, day)
        } catch (_: Throwable) {
            AppSeason.NONE
        }
    }

    fun currentLocalSeason(): AppSeason {
        return try {
            detectSeasonFromMillis(System.currentTimeMillis(), TimeZone.getDefault())
        } catch (_: Throwable) {
            AppSeason.NONE
        }
    }

    fun localDateKey(
        timeMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        return try {
            val cal = Calendar.getInstance(timeZone).apply {
                timeInMillis = timeMillis
            }
            cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        } catch (_: Throwable) {
            0
        }
    }
}

@Immutable
data class SeasonalVisualPalette(
    val season: AppSeason,
    val primary: Color,
    val secondary: Color,
    val warmHighlight: Color,
    val mutedAccent: Color,
    val heroStart: Color,
    val heroMid: Color,
    val heroEnd: Color,
    val lightLensBg: Color,
    val lightChipBg: Color
) {
    fun greeting(lang: AppLanguage): String = when (season) {
        AppSeason.WINTER -> if (lang == AppLanguage.BN) {
            "শীতের শুভেচ্ছা • শান্ত ও মনোযোগী পড়াশোনা হোক"
        } else {
            "Warm winter wishes • Focused study days"
        }
        AppSeason.SPRING -> if (lang == AppLanguage.BN) {
            "বসন্তের শুভেচ্ছা • নতুন উদ্যমে ক্লাস ও পড়াশোনা"
        } else {
            "Fresh spring days • Bright study energy"
        }
        AppSeason.SUMMER -> if (lang == AppLanguage.BN) {
            "গ্রীষ্মের শুভেচ্ছা • সুস্থ থাকুন ও হাইড্রেটেড থাকুন"
        } else {
            "Sunny Rajshahi summer • Stay cool & hydrated"
        }
        AppSeason.MONSOON -> if (lang == AppLanguage.BN) {
            "বর্ষার শুভেচ্ছা • শান্ত বৃষ্টির দিনে মনোযোগী সময়"
        } else {
            "Calm monsoon days • Steady focus ahead"
        }
        AppSeason.AUTUMN -> if (lang == AppLanguage.BN) {
            "শরতের শুভেচ্ছা • নীল আকাশে উজ্জ্বল দিন"
        } else {
            "Clear autumn skies • Wishing you a great day"
        }
        AppSeason.LATE_AUTUMN -> if (lang == AppLanguage.BN) {
            "হেমন্তের শুভেচ্ছা • স্নিগ্ধ ও সুন্দর দিন কাটুক"
        } else {
            "Golden late autumn • Peaceful study mornings"
        }
        AppSeason.RAMADAN -> if (lang == AppLanguage.BN) {
            "রমজান মোবারক • শান্ত পড়াশোনা ও বরকতময় সময়"
        } else {
            "Ramadan Mubarak • Calm study & blessed evenings"
        }
        AppSeason.NONE -> ""
    }

    fun badgeLabel(lang: AppLanguage): String = when (season) {
        AppSeason.WINTER -> if (lang == AppLanguage.BN) "শীতকাল" else "Winter"
        AppSeason.SPRING -> if (lang == AppLanguage.BN) "বসন্তকাল" else "Spring"
        AppSeason.SUMMER -> if (lang == AppLanguage.BN) "গ্রীষ্মকাল" else "Summer"
        AppSeason.MONSOON -> if (lang == AppLanguage.BN) "বর্ষাকাল" else "Monsoon"
        AppSeason.AUTUMN -> if (lang == AppLanguage.BN) "শরৎকাল" else "Autumn"
        AppSeason.LATE_AUTUMN -> if (lang == AppLanguage.BN) "হেমন্তকাল" else "Late Autumn"
        AppSeason.RAMADAN -> if (lang == AppLanguage.BN) "রমজান" else "Ramadan"
        AppSeason.NONE -> ""
    }
}

/**
 * Returns subtle, theme-aware seasonal accent colors for [season], or `null` for [AppSeason.NONE].
 * Designed strictly for restrained background gradients and small accents — never alters routine subject colors.
 */
fun seasonalPaletteFor(season: AppSeason, isDark: Boolean): SeasonalVisualPalette? {
    return when (season) {
        AppSeason.NONE -> null

        AppSeason.WINTER -> SeasonalVisualPalette(
            season = AppSeason.WINTER,
            primary = if (isDark) WinterIcyBlueSoft else WinterIcyBlue,
            secondary = if (isDark) WinterSoftTealSoft else WinterSoftTeal,
            warmHighlight = WinterWarmCream,
            mutedAccent = if (isDark) WinterMutedLavenderSoft else WinterMutedLavender,
            heroStart = if (isDark) Color(0xE20C2238) else Color(0xDC0E5E75),
            heroMid = if (isDark) Color(0xB80F3E4E) else Color(0xBA0F766E),
            heroEnd = if (isDark) Color(0xA63C3166) else Color(0xA652498C),
            lightLensBg = Color(0xFFE0F2FE).copy(alpha = 0.90f),
            lightChipBg = WinterWarmCream
        )

        AppSeason.SPRING -> SeasonalVisualPalette(
            season = AppSeason.SPRING,
            primary = if (isDark) Color(0xFFF9A8D4) else Color(0xFFBE3E6A),
            secondary = if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E),
            warmHighlight = Color(0xFFFEF9EC),
            mutedAccent = if (isDark) Color(0xFFC4B5FD) else Color(0xFF7C5CA6),
            heroStart = if (isDark) Color(0xE02A1527) else Color(0xDC9E345A),
            heroMid = if (isDark) Color(0xB8183B33) else Color(0xBA147566),
            heroEnd = if (isDark) Color(0xA6392D5A) else Color(0xA66E5194),
            lightLensBg = Color(0xFFFCE7F3).copy(alpha = 0.90f),
            lightChipBg = Color(0xFFFFF7ED)
        )

        AppSeason.SUMMER -> SeasonalVisualPalette(
            season = AppSeason.SUMMER,
            primary = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309),
            secondary = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
            warmHighlight = Color(0xFFFFFBEB),
            mutedAccent = if (isDark) Color(0xFFFDBA74) else Color(0xFFC2410C),
            heroStart = if (isDark) Color(0xE22B1E0B) else Color(0xDC9A4A0B),
            heroMid = if (isDark) Color(0xB8302418) else Color(0xBAAD6214),
            heroEnd = if (isDark) Color(0xA6132E47) else Color(0xA60E5D84),
            lightLensBg = Color(0xFFFEF3C7).copy(alpha = 0.90f),
            lightChipBg = Color(0xFFFFFBEB)
        )

        AppSeason.MONSOON -> SeasonalVisualPalette(
            season = AppSeason.MONSOON,
            primary = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
            secondary = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857),
            warmHighlight = Color(0xFFF0F9FF),
            mutedAccent = if (isDark) Color(0xFF94A3B8) else Color(0xFF334155),
            heroStart = if (isDark) Color(0xE2091E2D) else Color(0xDC0C4A6E),
            heroMid = if (isDark) Color(0xB80E362E) else Color(0xBA065F46),
            heroEnd = if (isDark) Color(0xA61E293B) else Color(0xA6334155),
            lightLensBg = Color(0xFFE0F2FE).copy(alpha = 0.90f),
            lightChipBg = Color(0xFFECFDF5)
        )

        AppSeason.AUTUMN -> SeasonalVisualPalette(
            season = AppSeason.AUTUMN,
            primary = if (isDark) Color(0xFF93C5FD) else Color(0xFF0284C7),
            secondary = if (isDark) Color(0xFFC7D2FE) else Color(0xFF4F46E5),
            warmHighlight = Color(0xFFF8FAFC),
            mutedAccent = if (isDark) Color(0xFFBAE6FD) else Color(0xFF38BDF8),
            heroStart = if (isDark) Color(0xE20C1F3D) else Color(0xDC0369A1),
            heroMid = if (isDark) Color(0xB8182C52) else Color(0xBA2563EB),
            heroEnd = if (isDark) Color(0xA62D2D5E) else Color(0xA64F46E5),
            lightLensBg = Color(0xFFE0F2FE).copy(alpha = 0.90f),
            lightChipBg = Color(0xFFF1F5F9)
        )

        AppSeason.LATE_AUTUMN -> SeasonalVisualPalette(
            season = AppSeason.LATE_AUTUMN,
            primary = if (isDark) Color(0xFFFDE68A) else Color(0xFFA16207),
            secondary = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
            warmHighlight = WinterWarmCream,
            mutedAccent = if (isDark) Color(0xFFD6C7A9) else Color(0xFF78716C),
            heroStart = if (isDark) Color(0xE2261F10) else Color(0xDC854D0E),
            heroMid = if (isDark) Color(0xB82C261A) else Color(0xBAA16207),
            heroEnd = if (isDark) Color(0xA6242E3F) else Color(0xA6475569),
            lightLensBg = Color(0xFFFEF9C3).copy(alpha = 0.88f),
            lightChipBg = WinterWarmCream
        )

        AppSeason.RAMADAN -> SeasonalVisualPalette(
            season = AppSeason.RAMADAN,
            primary = if (isDark) Color(0xFFE6C67A) else Color(0xFF1E3A5F),
            secondary = if (isDark) Color(0xFF7DA8C4) else Color(0xFF0F766E),
            warmHighlight = Color(0xFFFEF3C7),
            mutedAccent = if (isDark) Color(0xFF818CF8) else Color(0xFFA16207),
            heroStart = if (isDark) Color(0xE80A1426) else Color(0xE0132542),
            heroMid = if (isDark) Color(0xCE12233E) else Color(0xCC1E3A5F),
            heroEnd = if (isDark) Color(0xBC1B2A4A) else Color(0xB80F565E),
            lightLensBg = Color(0xFFFEF3C7).copy(alpha = 0.85f),
            lightChipBg = Color(0xFFFDFBF4)
        )
    }
}
