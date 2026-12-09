package com.example

import com.example.data.CloudDataMerger
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.ExamEntry
import com.example.data.NoticeEntry
import com.example.data.RoutineEntry
import com.example.data.TeacherEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudDataMergerUnitTest {

    @Test
    fun `land resources and geoinformatics default to confirmed without admin review warning`() {
        val depts = DefaultScheduleData.defaultDepartments.associateBy { it.id }

        val land = depts[DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID]!!
        val geo = depts[DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID]!!
        assertTrue(land.effectiveRoutineReviewed)
        assertTrue(geo.effectiveRoutineReviewed)

        // Legacy cloud docs without explicit routineReviewed field also default to confirmed
        val legacyGeo = DepartmentEntry(
            id = DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID,
            nameEn = "Geoinformatics",
            routineReviewed = null
        )
        val legacyLand = DepartmentEntry(
            id = DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID,
            nameEn = "Land Resources",
            routineReviewed = null
        )
        assertTrue(legacyGeo.effectiveRoutineReviewed)
        assertTrue(legacyLand.effectiveRoutineReviewed)

        // Explicit admin mark-review-needed flag still works if intentionally set to false
        assertFalse(legacyGeo.copy(routineReviewed = false).effectiveRoutineReviewed)
    }

    @Test
    fun `partial cloud departments snapshot retains all four institute departments`() {
        val cloudOnlyGeo = listOf(
            DepartmentEntry(
                id = DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID,
                nameEn = "Geoinformatics",
                nameBn = "জিওইনফরমেটিক্স",
                active = true,
                displayOrder = 4,
                routineReviewed = true
            )
        )

        val merged = CloudDataMerger.mergeDepartments(cloudOnlyGeo)
        val ids = merged.map { it.id }
        assertEquals(
            listOf(
                DefaultScheduleData.SURVEYING_DEPARTMENT_ID,
                DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
                DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID,
                DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID
            ),
            ids
        )
        assertTrue(merged.all { it.effectiveRoutineReviewed })
    }

    @Test
    fun `partial cloud departments preserves custom cloud departments and edits`() {
        val cloudDocs = listOf(
            DepartmentEntry(
                id = DefaultScheduleData.SURVEYING_DEPARTMENT_ID,
                nameEn = "Surveying Updated",
                displayOrder = 1,
                routineReviewed = true
            ),
            DepartmentEntry(
                id = "custom_gis",
                nameEn = "GIS Lab",
                displayOrder = 5,
                routineReviewed = true
            )
        )

        val merged = CloudDataMerger.mergeDepartments(cloudDocs)
        assertEquals(5, merged.size)
        assertEquals("Surveying Updated", merged.first { it.id == DefaultScheduleData.SURVEYING_DEPARTMENT_ID }.nameEn)
        assertTrue(merged.any { it.id == "custom_gis" })
        assertTrue(merged.any { it.id == DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID })
        assertTrue(merged.any { it.id == DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID })
    }

    @Test
    fun `partial cloud routine retains bundled routines for unseeded departments`() {
        // Simulates Firestore having only Photogrammetry routine entries while Geo, Land, Surveying are unseeded
        val cloudPhotoOnly = listOf(
            RoutineEntry(
                id = "cloud_pg_1",
                departmentId = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
                dayOfWeek = "SUNDAY",
                startPeriod = 1,
                endPeriod = 2,
                startTime = "08:00",
                endTime = "09:30",
                subject = "Cloud Photogrammetry Class",
                teacher = "Md. Anamul Haque",
                teacherCode = "ANA",
                room = "2203"
            )
        )

        val merged = CloudDataMerger.mergeRoutineEntries(cloudPhotoOnly)

        val pgItems = merged.filter { it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID }
        val geoItems = merged.filter { it.departmentId == DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID }
        val lrItems = merged.filter { it.departmentId == DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID }
        val survItems = merged.filter { it.departmentId == DefaultScheduleData.SURVEYING_DEPARTMENT_ID }

        // Photogrammetry uses the cloud override
        assertEquals(listOf("cloud_pg_1"), pgItems.map { it.id })
        // Unseeded departments keep their full bundled routines (never empty after login!)
        assertEquals(DefaultScheduleData.geoinformaticsRoutineEntries.size, geoItems.size)
        assertEquals(DefaultScheduleData.landResourcesRoutineEntries.size, lrItems.size)
        assertEquals(DefaultScheduleData.surveyingRoutineEntries.size, survItems.size)
    }

    @Test
    fun `partial cloud teachers exams and notices retain missing defaults`() {
        val cloudPgTeachers = listOf(
            TeacherEntry(
                id = "cloud_pg_t1",
                departmentId = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
                name = "Custom PG Teacher",
                abbreviation = "CPT",
                active = true
            )
        )
        val mergedTeachers = CloudDataMerger.mergeTeachers(cloudPgTeachers)
        assertEquals(
            listOf("cloud_pg_t1"),
            mergedTeachers.filter { it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID }.map { it.id }
        )
        assertEquals(
            DefaultScheduleData.bundledTeachersForDepartment(DefaultScheduleData.SURVEYING_DEPARTMENT_ID).size,
            mergedTeachers.count { it.departmentId == DefaultScheduleData.SURVEYING_DEPARTMENT_ID }
        )

        val surveyingExam = listOf(
            ExamEntry(
                id = "surv_exam_1",
                departmentId = DefaultScheduleData.SURVEYING_DEPARTMENT_ID,
                subject = "Physics-1",
                subjectCode = "25912",
                dateIso = "2026-12-20",
                startTime = "09:00",
                endTime = "10:00"
            )
        )
        val mergedExams = CloudDataMerger.mergeExams(surveyingExam)
        assertTrue(mergedExams.any { it.id == "surv_exam_1" })
        assertTrue(mergedExams.any { it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID })

        val geoNotice = listOf(
            NoticeEntry(
                id = "geo_notice_1",
                departmentId = DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID,
                title = "Geo Field Trip",
                body = "Bring instruments.",
                publishedDateIso = "2026-11-01"
            )
        )
        val mergedNotices = CloudDataMerger.mergeNotices(geoNotice)
        assertTrue(mergedNotices.any { it.id == "geo_notice_1" })
        assertTrue(mergedNotices.any { it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID })
    }
}
