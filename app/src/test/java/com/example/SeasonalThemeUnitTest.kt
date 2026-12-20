package com.example

import com.example.ui.theme.AppSeason
import com.example.ui.theme.RajshahiSeasonCalendar
import com.example.ui.theme.seasonalPaletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SeasonalThemeUnitTest {

    @Test
    fun rajshahi_season_boundaries_switch_without_gaps_or_overlaps() {
        // Year wrap & Winter
        assertEquals(AppSeason.WINTER, RajshahiSeasonCalendar.detectSeason(12, 15))
        assertEquals(AppSeason.WINTER, RajshahiSeasonCalendar.detectSeason(12, 31))
        assertEquals(AppSeason.WINTER, RajshahiSeasonCalendar.detectSeason(1, 1))
        assertEquals(AppSeason.WINTER, RajshahiSeasonCalendar.detectSeason(2, 12))

        // Winter -> Spring
        assertEquals(AppSeason.SPRING, RajshahiSeasonCalendar.detectSeason(2, 13))
        assertEquals(AppSeason.SPRING, RajshahiSeasonCalendar.detectSeason(2, 29)) // leap day
        assertEquals(AppSeason.SPRING, RajshahiSeasonCalendar.detectSeason(4, 13))

        // Spring -> Summer
        assertEquals(AppSeason.SUMMER, RajshahiSeasonCalendar.detectSeason(4, 14))
        assertEquals(AppSeason.SUMMER, RajshahiSeasonCalendar.detectSeason(6, 14))

        // Summer -> Monsoon
        assertEquals(AppSeason.MONSOON, RajshahiSeasonCalendar.detectSeason(6, 15))
        assertEquals(AppSeason.MONSOON, RajshahiSeasonCalendar.detectSeason(8, 15))

        // Monsoon -> Autumn
        assertEquals(AppSeason.AUTUMN, RajshahiSeasonCalendar.detectSeason(8, 16))
        assertEquals(AppSeason.AUTUMN, RajshahiSeasonCalendar.detectSeason(10, 15))

        // Autumn -> Late Autumn -> Winter
        assertEquals(AppSeason.LATE_AUTUMN, RajshahiSeasonCalendar.detectSeason(10, 16))
        assertEquals(AppSeason.LATE_AUTUMN, RajshahiSeasonCalendar.detectSeason(12, 14))
    }

    @Test
    fun invalid_dates_return_neutral_none_fallback() {
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeason(0, 10))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeason(13, 1))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeason(2, 30))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeason(4, 31))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeason(1, 0))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeasonFromMillis(null))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeasonFromMillis(Long.MIN_VALUE))
        assertEquals(AppSeason.NONE, RajshahiSeasonCalendar.detectSeasonFromMillis(Long.MAX_VALUE))
    }

    @Test
    fun millis_detection_respects_local_timezone_date() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val cal = Calendar.getInstance(dhakaTz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 19, 10, 0, 0)
        }
        assertEquals(AppSeason.WINTER, RajshahiSeasonCalendar.detectSeasonFromMillis(cal.timeInMillis, dhakaTz))

        cal.set(2027, Calendar.FEBRUARY, 13, 0, 5, 0)
        assertEquals(AppSeason.SPRING, RajshahiSeasonCalendar.detectSeasonFromMillis(cal.timeInMillis, dhakaTz))
    }

    @Test
    fun none_season_has_no_visual_palette_and_all_seasons_have_palettes() {
        assertNull(seasonalPaletteFor(AppSeason.NONE, isDark = false))
        assertNull(seasonalPaletteFor(AppSeason.NONE, isDark = true))

        AppSeason.entries.filter { it != AppSeason.NONE }.forEach { season ->
            assertNotNull(seasonalPaletteFor(season, isDark = false))
            assertNotNull(seasonalPaletteFor(season, isDark = true))
        }
    }

    @Test
    fun ramadan_auto_islamic_calendar_respects_bangladesh_offset_and_ends_automatically() {
        val autoBd = com.example.ui.theme.RamadanConfig(
            mode = com.example.ui.theme.RamadanOverrideMode.AUTO,
            bangladeshDayOffset = 1
        )
        // 2026 Ramadan 1447 AH (civil Hijri Feb 18 -> Bangladesh +1 offset = Feb 19)
        assertEquals(false, com.example.ui.theme.RamadanCalendar.resolveForDate(2026, 2, 18, autoBd).isActive)
        assertEquals(true, com.example.ui.theme.RamadanCalendar.resolveForDate(2026, 2, 19, autoBd).isActive)
        assertEquals(true, com.example.ui.theme.RamadanCalendar.resolveForDate(2026, 3, 10, autoBd).isActive)
        // Automatically ends after Ramadan month completes
        assertEquals(false, com.example.ui.theme.RamadanCalendar.resolveForDate(2026, 3, 22, autoBd).isActive)
        // Winter date in Dec 2026 is not Ramadan
        assertEquals(false, com.example.ui.theme.RamadanCalendar.resolveForDate(2026, 12, 20, autoBd).isActive)
    }

    @Test
    fun ramadan_admin_override_custom_range_and_off_behave_accurately() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val custom = com.example.ui.theme.RamadanConfig(
            mode = com.example.ui.theme.RamadanOverrideMode.CUSTOM_RANGE,
            startDateIso = "2026-02-20",
            endDateIso = "2026-03-21"
        )
        val cal = Calendar.getInstance(dhakaTz).apply {
            clear()
            set(2026, Calendar.FEBRUARY, 19, 12, 0, 0)
        }
        // Day before custom range -> falls back to Rajshahi Spring, never stacks
        assertEquals(
            AppSeason.SPRING,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, true, false, custom, dhakaTz)
        )
        // Inside custom range -> Ramadan takes sole precedence
        cal.set(2026, Calendar.FEBRUARY, 20, 0, 5, 0)
        assertEquals(
            AppSeason.RAMADAN,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, true, false, custom, dhakaTz)
        )
        // Day after end -> immediately removes Ramadan and returns to Spring
        cal.set(2026, Calendar.MARCH, 22, 0, 5, 0)
        assertEquals(
            AppSeason.SPRING,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, true, false, custom, dhakaTz)
        )
        // Force OFF mode suppresses Ramadan even during valid range
        val forcedOff = com.example.ui.theme.RamadanConfig(mode = com.example.ui.theme.RamadanOverrideMode.OFF)
        cal.set(2026, Calendar.FEBRUARY, 25, 12, 0, 0)
        assertEquals(
            AppSeason.SPRING,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, true, false, forcedOff, dhakaTz)
        )
        // Lite mode or disabled theme returns NONE
        assertEquals(
            AppSeason.NONE,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, true, true, custom, dhakaTz)
        )
        assertEquals(
            AppSeason.NONE,
            com.example.ui.theme.resolveEffectiveSeason(cal.timeInMillis, false, false, custom, dhakaTz)
        )
    }

    @Test
    fun ramadan_custom_range_validation_rejects_invalid_ranges() {
        assertEquals(true, com.example.ui.theme.RamadanCalendar.isValidCustomRange("2026-02-19", "2026-03-20"))
        assertEquals(false, com.example.ui.theme.RamadanCalendar.isValidCustomRange("2026-03-20", "2026-02-19"))
        assertEquals(false, com.example.ui.theme.RamadanCalendar.isValidCustomRange("2026-02-30", "2026-03-20"))
        assertEquals(false, com.example.ui.theme.RamadanCalendar.isValidCustomRange("2026-01-01", "2026-04-01"))
    }
}
