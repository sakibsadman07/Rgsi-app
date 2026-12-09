package com.example

import com.example.data.AppLanguage
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.notifications.ClassReminderScheduler
import com.example.notifications.ReminderPersistence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.CopyOnWriteArrayList

class ClassReminderSchedulerUnitTest {

    private class FakePersistence(
        var enabled: Boolean = true,
        val notified: MutableSet<String> = LinkedHashSet(),
        val specs: MutableSet<String> = LinkedHashSet()
    ) : ReminderPersistence {
        override suspend fun isNotificationsEnabled(): Boolean = enabled
        override suspend fun getNotifiedClassKeys(): Set<String> = notified.toSet()
        override suspend fun hasNotified(key: String): Boolean = key in notified
        override suspend fun markNotified(key: String, activeDateIso: String?) {
            notified.add(key)
        }
        override suspend fun getScheduledAlarmSpecs(): Set<String> = specs.toSet()
        override suspend fun saveScheduledAlarmSpecs(specs: Set<String>) {
            this.specs.clear()
            this.specs.addAll(specs)
        }
    }

    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        ClassReminderScheduler.resetForTesting(dispatcher = Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        ClassReminderScheduler.resetForTesting()
        TimeZone.setDefault(originalTimeZone)
    }

    private fun localMillis(
        timeZone: TimeZone,
        year: Int,
        monthOneBased: Int,
        day: Int,
        hour24: Int,
        minute: Int,
        second: Int = 0
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(year, monthOneBased - 1, day, hour24, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun sampleEntry(
        id: String = "pg_tue_1",
        deptId: String = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
        day: String = "TUESDAY",
        startTime: String = "08:00",
        endTime: String = "08:45",
        subject: String = "Physics-1",
        freePeriod: Boolean = false
    ) = RoutineEntry(
        id = id,
        departmentId = deptId,
        dayOfWeek = day,
        startPeriod = 1,
        endPeriod = 1,
        startTime = startTime,
        endTime = endTime,
        subject = subject,
        room = "2202",
        freePeriod = freePeriod
    )

    @Test
    fun `local timezone calculation matches device timezone without UTC drift`() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka") // UTC+6
        val nowDhaka = localMillis(dhakaTz, 2026, 12, 8, 8, 10, 0)
        val expectedEndDhaka = localMillis(dhakaTz, 2026, 12, 8, 8, 45, 0)

        val (isWeekend, candidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry()),
            nowMillis = nowDhaka,
            timeZone = dhakaTz
        )
        assertFalse(isWeekend)
        assertEquals(1, candidates.size)
        assertEquals("2026-12-08", candidates[0].dateIso)
        assertEquals(expectedEndDhaka, candidates[0].triggerEndMillis)

        // Late night in UTC-5 stays on 2026-12-08 locally even though UTC is already 2026-12-09
        val nyTz = TimeZone.getTimeZone("America/New_York")
        val nowNy = localMillis(nyTz, 2026, 12, 8, 22, 30, 0)
        val expectedEndNy = localMillis(nyTz, 2026, 12, 8, 23, 15, 0)
        val (_, nyCandidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry(startTime = "22:30", endTime = "23:15")),
            nowMillis = nowNy,
            timeZone = nyTz
        )
        assertEquals(1, nyCandidates.size)
        assertEquals("2026-12-08", nyCandidates[0].dateIso)
        assertEquals(expectedEndNy, nyCandidates[0].triggerEndMillis)
    }

    @Test
    fun `already ended class is skipped on reopen even within same minute`() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val reopenAt084520 = localMillis(dhakaTz, 2026, 12, 8, 8, 45, 20)
        val (_, candidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry(startTime = "08:00", endTime = "08:45")),
            nowMillis = reopenAt084520,
            timeZone = dhakaTz
        )
        assertTrue(candidates.isEmpty())
    }

    @Test
    fun `weekends and free-period-only days return zero candidates`() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val fridayMillis = localMillis(dhakaTz, 2026, 12, 11, 8, 0, 0)
        val (isWeekendFri, friCandidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry(day = "FRIDAY")),
            nowMillis = fridayMillis,
            timeZone = dhakaTz
        )
        assertTrue(isWeekendFri)
        assertTrue(friCandidates.isEmpty())

        val saturdayMillis = localMillis(dhakaTz, 2026, 12, 12, 8, 0, 0)
        val (isWeekendSat, satCandidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry(day = "SATURDAY")),
            nowMillis = saturdayMillis,
            timeZone = dhakaTz
        )
        assertTrue(isWeekendSat)
        assertTrue(satCandidates.isEmpty())

        val tuesdayMillis = localMillis(dhakaTz, 2026, 12, 8, 8, 0, 0)
        val (isWeekendTue, freeOnlyCandidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry(freePeriod = true)),
            nowMillis = tuesdayMillis,
            timeZone = dhakaTz
        )
        assertFalse(isWeekendTue)
        assertTrue(freeOnlyCandidates.isEmpty())
    }

    @Test
    fun `teacher mode merges LPG slots into one stable unique class ID`() {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val nowMillis = localMillis(dhakaTz, 2026, 12, 8, 8, 10, 0)
        val lpgEntries = listOf(
            sampleEntry(id = "pg_1", deptId = DefaultScheduleData.DEFAULT_DEPARTMENT_ID),
            sampleEntry(id = "lr_1", deptId = DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID),
            sampleEntry(id = "geo_1", deptId = DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID)
        )

        val (_, teacherCandidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = lpgEntries,
            nowMillis = nowMillis,
            timeZone = dhakaTz,
            isTeacherMode = true
        )
        assertEquals(1, teacherCandidates.size)
        assertEquals("2026-12-08|lpg|08:00|08:45|physics-1", teacherCandidates[0].uniqueClassId)
    }

    @Test
    fun `concurrent foreground and alarm deliveries fire strictly once and persist sent ID`() = runBlocking {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        var fakeNow = localMillis(dhakaTz, 2026, 12, 8, 8, 10, 0)
        val postedIds = CopyOnWriteArrayList<Int>()
        val persistence = FakePersistence(enabled = true)

        ClassReminderScheduler.resetForTesting(
            dispatcher = Dispatchers.Unconfined,
            nowFn = { fakeNow },
            timeZoneFn = { dhakaTz },
            posterOverride = { notifId, _, _, _, _, _ ->
                postedIds.add(notifId)
                true
            }
        )

        val (_, candidates) = ClassReminderScheduler.computeTodayCandidates(
            routine = listOf(sampleEntry()),
            nowMillis = fakeNow,
            timeZone = dhakaTz
        )
        val candidate = candidates.single()

        // Advance to exact scheduled class end time 08:45:00
        fakeNow = localMillis(dhakaTz, 2026, 12, 8, 8, 45, 0)

        // Fire foreground + broadcast concurrently
        val results = listOf(
            async(Dispatchers.Default) {
                ClassReminderScheduler.deliverCandidateIfEligible(
                    context = null,
                    candidate = candidate,
                    language = AppLanguage.EN,
                    prefsRepo = persistence
                )
            },
            async(Dispatchers.Default) {
                ClassReminderScheduler.deliverBroadcastIfEligible(
                    context = null,
                    uniqueClassId = candidate.uniqueClassId,
                    dateIso = candidate.dateIso,
                    triggerEndMillis = candidate.triggerEndMillis,
                    notificationId = candidate.notificationId,
                    subject = candidate.subject,
                    room = candidate.room,
                    endTimeLabel = "8:45 AM",
                    departmentLabel = "",
                    isBangla = false,
                    prefsRepo = persistence
                )
            }
        ).awaitAll()

        assertEquals(1, results.count { it })
        assertEquals(1, postedIds.size)
        assertTrue(candidate.uniqueClassId in persistence.notified)

        // Simulating app reopen with fresh session memory: persisted notified ID prevents resend!
        ClassReminderScheduler.resetForTesting(
            dispatcher = Dispatchers.Unconfined,
            nowFn = { fakeNow },
            timeZoneFn = { dhakaTz },
            posterOverride = { notifId, _, _, _, _, _ ->
                postedIds.add(notifId)
                true
            }
        )
        val afterReopen = ClassReminderScheduler.deliverCandidateIfEligible(
            context = null,
            candidate = candidate,
            language = AppLanguage.EN,
            prefsRepo = persistence
        )
        assertFalse(afterReopen)
        assertEquals(1, postedIds.size)
    }

    @Test
    fun `disabled notifications or expired late window never delivers`() = runBlocking {
        val dhakaTz = TimeZone.getTimeZone("Asia/Dhaka")
        val endMillis = localMillis(dhakaTz, 2026, 12, 8, 8, 45, 0)
        var fakeNow = endMillis
        val postedIds = CopyOnWriteArrayList<Int>()
        val persistence = FakePersistence(enabled = false)

        ClassReminderScheduler.resetForTesting(
            dispatcher = Dispatchers.Unconfined,
            nowFn = { fakeNow },
            timeZoneFn = { dhakaTz },
            posterOverride = { notifId, _, _, _, _, _ ->
                postedIds.add(notifId)
                true
            }
        )

        // Disabled -> blocked even at exact end time
        val whenDisabled = ClassReminderScheduler.deliverBroadcastIfEligible(
            context = null,
            uniqueClassId = "2026-12-08|photogrammetry|08:00|08:45|physics-1",
            dateIso = "2026-12-08",
            triggerEndMillis = endMillis,
            notificationId = 1,
            subject = "Physics-1",
            room = "2202",
            endTimeLabel = "8:45 AM",
            departmentLabel = "",
            isBangla = false,
            prefsRepo = persistence
        )
        assertFalse(whenDisabled)

        // Enable, but advance clock 3 minutes past end time (stale timer / background wake)
        persistence.enabled = true
        fakeNow = endMillis + 180_000L
        val whenStale = ClassReminderScheduler.deliverBroadcastIfEligible(
            context = null,
            uniqueClassId = "2026-12-08|photogrammetry|08:00|08:45|physics-1",
            dateIso = "2026-12-08",
            triggerEndMillis = endMillis,
            notificationId = 1,
            subject = "Physics-1",
            room = "2202",
            endTimeLabel = "8:45 AM",
            departmentLabel = "",
            isBangla = false,
            prefsRepo = persistence
        )
        assertFalse(whenStale)
        assertTrue(postedIds.isEmpty())
    }
}
