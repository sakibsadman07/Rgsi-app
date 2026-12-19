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
}
