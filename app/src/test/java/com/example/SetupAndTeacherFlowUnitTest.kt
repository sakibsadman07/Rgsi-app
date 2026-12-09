package com.example

import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.TeacherEntry
import com.example.data.UserPreferences
import com.example.data.mergeLpgRoutineEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupAndTeacherFlowUnitTest {

    private fun resolveTeacherWithFallback(
        prefs: UserPreferences,
        teachers: List<TeacherEntry>
    ): TeacherEntry? {
        return TeacherEntry.findSaved(
            teachers = teachers,
            savedId = prefs.selectedTeacherId,
            savedName = prefs.selectedTeacherName,
            savedAbbr = prefs.selectedTeacherAbbr
        ) ?: if (
            prefs.setupCompleted &&
            (!prefs.selectedTeacherId.isNullOrBlank() || !prefs.selectedTeacherName.isNullOrBlank())
        ) {
            TeacherEntry(
                id = prefs.selectedTeacherId.orEmpty(),
                name = prefs.selectedTeacherName.orEmpty(),
                abbreviation = prefs.selectedTeacherAbbr.orEmpty(),
                active = true
            )
        } else {
            null
        }
    }

    private fun needsSetup(prefs: UserPreferences, resolvedTeacher: TeacherEntry?): Boolean {
        return !prefs.setupCompleted || (resolvedTeacher == null && prefs.selectedDepartmentId.isNullOrBlank())
    }

    @Test
    fun `teacher setup completes without department and skips department setup on reopen`() {
        val teacher = DefaultScheduleData.defaultTeachers.first { it.abbreviation == "ANA" }
        val savedPrefs = UserPreferences(
            setupCompleted = true,
            selectedDepartmentId = null,
            selectedTeacherId = teacher.id,
            selectedTeacherName = teacher.name,
            selectedTeacherAbbr = teacher.abbreviation
        )

        val resolved = resolveTeacherWithFallback(savedPrefs, DefaultScheduleData.defaultTeachers)
        assertNotNull(resolved)
        assertFalse(needsSetup(savedPrefs, resolved))

        // Even before cloud teachers finish loading (empty list), saved teacher remains active without bouncing to setup
        val resolvedBeforeCloudSync = resolveTeacherWithFallback(savedPrefs, emptyList())
        assertNotNull(resolvedBeforeCloudSync)
        assertEquals(teacher.id, resolvedBeforeCloudSync?.id)
        assertFalse(needsSetup(savedPrefs, resolvedBeforeCloudSync))
    }

    @Test
    fun `student setup without teacher completes with department and stays in department view`() {
        val studentPrefs = UserPreferences(
            setupCompleted = true,
            selectedDepartmentId = DefaultScheduleData.SURVEYING_DEPARTMENT_ID,
            selectedTeacherId = null,
            selectedTeacherName = null,
            selectedTeacherAbbr = null
        )

        val resolved = resolveTeacherWithFallback(studentPrefs, DefaultScheduleData.defaultTeachers)
        assertNull(resolved)
        assertFalse(needsSetup(studentPrefs, resolved))
        assertTrue(DefaultScheduleData.bundledRoutineForDepartment(studentPrefs.selectedDepartmentId!!).isNotEmpty())
    }

    @Test
    fun `teacher schedule finds classes across departments and merges LPG classes`() {
        val srTeacher = DefaultScheduleData.defaultTeachers.first { it.abbreviation == "SR" }
        val matched = DefaultScheduleData.allBundledRoutineEntries.filter { it.matchesTeacher(srTeacher) }
        val merged = mergeLpgRoutineEntries(matched)

        // SR teaches Surveying AND shared LPG classes -> both should appear, with LPG combined cleanly
        assertTrue(merged.any { DefaultScheduleData.SURVEYING_DEPARTMENT_ID in it.departmentIds })
        assertTrue(merged.any { it.isLpgCombined })
        // Each merged entry preserves time, subject, room, and period range
        merged.forEach { slot ->
            assertTrue(slot.representative.startTime.isNotBlank())
            assertTrue(slot.representative.endTime.isNotBlank())
            assertTrue(slot.representative.subject.isNotBlank())
            assertTrue(slot.representative.startPeriod >= 1)
            assertTrue(slot.representative.endPeriod >= slot.representative.startPeriod)
            assertTrue(ClassDay.fromKey(slot.representative.dayOfWeek) in ClassDay.classDays)
        }
    }
}
