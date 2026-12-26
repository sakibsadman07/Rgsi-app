package com.example.data

object DefaultScheduleData {

    const val INSTITUTE_NAME_EN = "Rajshahi Government Survey Institute"
    const val INSTITUTE_NAME_BN = "রাজশাহী সরকারি সার্ভে ইনস্টিটিউট"
    const val SEMESTER_EN = "1st Semester, 2026"
    const val SEMESTER_BN = "১ম সেমিস্টার, ২০২৬"
    const val CLASS_START_ISO = "2026-10-11"
    const val CREDIT_URL = "https://sakibsadman.xyz/"
    const val BOOTSTRAP_ADMIN_EMAIL = "sakib.sadman.jim@gmail.com"
    val BOOTSTRAP_ADMIN_EMAILS: Set<String> = setOf(
        BOOTSTRAP_ADMIN_EMAIL,
        "re217221@gmail.com"
    )
    fun isBootstrapAdminEmail(email: String?): Boolean {
        val clean = email?.trim() ?: return false
        return BOOTSTRAP_ADMIN_EMAILS.any { it.equals(clean, ignoreCase = true) }
    }
    const val DEFAULT_DEPARTMENT_ID = "photogrammetry"
    const val SURVEYING_DEPARTMENT_ID = "surveying"
    const val LAND_RESOURCES_DEPARTMENT_ID = "land_resources"
    const val GEOINFORMATICS_DEPARTMENT_ID = "geoinformatics"

    const val LPG_SHARED_FILTER_ID = "__lpg_shared__"
    const val LPG_LABEL = "LPG"
    const val LPG_FULL_NAMES = "Photogrammetry · Land Resources · Geoinformatics"
    val lpgDepartmentIds: List<String> = listOf(
        DEFAULT_DEPARTMENT_ID,
        LAND_RESOURCES_DEPARTMENT_ID,
        GEOINFORMATICS_DEPARTMENT_ID
    )
    val lpgDepartmentIdSet: Set<String> = lpgDepartmentIds.toSet()

    val defaultDepartments: List<DepartmentEntry> = listOf(
        DepartmentEntry(
            id = SURVEYING_DEPARTMENT_ID,
            nameEn = "Surveying",
            nameBn = "সার্ভেয়িং",
            active = true,
            displayOrder = 1,
            routineReviewed = true
        ),
        DepartmentEntry(
            id = DEFAULT_DEPARTMENT_ID,
            nameEn = "Photogrammetry",
            nameBn = "ফটোগ্রামেট্রি",
            active = true,
            displayOrder = 2,
            routineReviewed = true
        ),
        DepartmentEntry(
            id = LAND_RESOURCES_DEPARTMENT_ID,
            nameEn = "Land Resources",
            nameBn = "ল্যান্ড রিসোর্সেস",
            active = true,
            displayOrder = 3,
            routineReviewed = true
        ),
        DepartmentEntry(
            id = GEOINFORMATICS_DEPARTMENT_ID,
            nameEn = "Geoinformatics",
            nameBn = "জিওইনফরমেটিক্স",
            active = true,
            displayOrder = 4,
            routineReviewed = true
        )
    )

    val teachers: List<TeacherMeta> = listOf(
        TeacherMeta("Md. Anamul Haque", "ANA"),
        TeacherMeta("Md. Shahinur Rahman", "SR"),
        TeacherMeta("Abdur Nur Sardar", "ANS"),
        TeacherMeta("Md. Saruar Hossain", "SH"),
        TeacherMeta("Md. Musfikur Rahman", "MR"),
        TeacherMeta("Golam Azam", "GA")
    )

    val defaultTeachers: List<TeacherEntry> = listOf(
        // Surveying teachers (strictly scoped to Surveying)
        TeacherEntry(id = "surv_msh", departmentId = SURVEYING_DEPARTMENT_ID, name = "Md. Sharful Hassan", abbreviation = "MSH", active = true),
        TeacherEntry(id = "surv_sr", departmentId = SURVEYING_DEPARTMENT_ID, name = "Md. Shahinur Rahman", abbreviation = "SR", active = true),
        TeacherEntry(id = "surv_ans", departmentId = SURVEYING_DEPARTMENT_ID, name = "Abdur Nur Sardar", abbreviation = "ANS", active = true),
        TeacherEntry(id = "surv_sh", departmentId = SURVEYING_DEPARTMENT_ID, name = "Md. Saruar Hossain", abbreviation = "SH", active = true),
        TeacherEntry(id = "surv_at", departmentId = SURVEYING_DEPARTMENT_ID, name = "Md. Ataur Rahman", abbreviation = "AT", active = true),
        TeacherEntry(id = "surv_jbl", departmentId = SURVEYING_DEPARTMENT_ID, name = "Jahanara Begum Laily", abbreviation = "JBL", active = true),
        TeacherEntry(id = "surv_ana", departmentId = SURVEYING_DEPARTMENT_ID, name = "Md. Anamul Haque", abbreviation = "ANA", active = true),
        TeacherEntry(id = "surv_ga", departmentId = SURVEYING_DEPARTMENT_ID, name = "Golam Azam", abbreviation = "GA", active = true),

        // Photogrammetry teachers (strictly scoped to Photogrammetry)
        TeacherEntry(id = "pg_ana", departmentId = DEFAULT_DEPARTMENT_ID, name = "Md. Anamul Haque", abbreviation = "ANA", active = true),
        TeacherEntry(id = "pg_sr", departmentId = DEFAULT_DEPARTMENT_ID, name = "Md. Shahinur Rahman", abbreviation = "SR", active = true),
        TeacherEntry(id = "pg_ans", departmentId = DEFAULT_DEPARTMENT_ID, name = "Abdur Nur Sardar", abbreviation = "ANS", active = true),
        TeacherEntry(id = "pg_sh", departmentId = DEFAULT_DEPARTMENT_ID, name = "Md. Saruar Hossain", abbreviation = "SH", active = true),
        TeacherEntry(id = "pg_mr", departmentId = DEFAULT_DEPARTMENT_ID, name = "Md. Musfikur Rahman", abbreviation = "MR", active = true),
        TeacherEntry(id = "pg_ga", departmentId = DEFAULT_DEPARTMENT_ID, name = "Golam Azam", abbreviation = "GA", active = true)
    )

    /** Strict per-department bundled data — NEVER returns another department's schedule as fallback. */
    fun bundledRoutineForDepartment(departmentId: String): List<RoutineEntry> = when (departmentId) {
        SURVEYING_DEPARTMENT_ID -> surveyingRoutineEntries
        DEFAULT_DEPARTMENT_ID -> routineEntries
        LAND_RESOURCES_DEPARTMENT_ID -> landResourcesRoutineEntries
        GEOINFORMATICS_DEPARTMENT_ID -> geoinformaticsRoutineEntries
        else -> emptyList()
    }

    fun bundledExamsForDepartment(departmentId: String): List<ExamEntry> =
        if (departmentId == DEFAULT_DEPARTMENT_ID) examEntries else emptyList()

    fun bundledNoticesForDepartment(departmentId: String): List<NoticeEntry> =
        if (departmentId == DEFAULT_DEPARTMENT_ID) initialNotices else emptyList()

    fun bundledTeachersForDepartment(departmentId: String): List<TeacherEntry> =
        defaultTeachers.filter { it.departmentId == departmentId && it.active }

    val subjects: List<SubjectMeta> = listOf(
        SubjectMeta("Engineering Drawing", "#7C3AED", "21011"),
        SubjectMeta("Bangla-1", "#DC2626", "25711"),
        SubjectMeta("English-1", "#2563EB", "25712"),
        SubjectMeta("Social Science", "#D97706", "25811"),
        SubjectMeta("Mathematics-1", "#0D9488", "25911"),
        SubjectMeta("Physics-1", "#DB2777", "25912"),
        SubjectMeta("Civil Engineering Materials", "#4D7C0F", "26411"),
        SubjectMeta("Basic Electricity", "#EA580C", "26711")
    )

    val subjectColorMap: Map<String, String> =
        subjects.associate { it.name.lowercase() to it.colorHex } +
            ("free period" to "#64748B")

    val subjectCodeMap: Map<String, String> =
        subjects.associate { it.name.lowercase() to it.defaultCode }

    fun colorHexForSubject(subject: String): String {
        return subjectColorMap[subject.trim().lowercase()] ?: "#0D9488"
    }

    /**
     * Resolves a subject's canonical hex color so routine cards, spotlight cards,
     * calendar dots, labels, and exam items always display the exact matching color
     * for all 8 official subjects even if a cloud document holds a stale/missing hex.
     */
    fun resolveSubjectColorHex(subject: String, storedHex: String? = null): String {
        val canonical = subjectColorMap[subject.trim().lowercase()]
        if (canonical != null) return canonical
        val trimmed = storedHex?.trim()
        return if (!trimmed.isNullOrBlank()) trimmed else "#0D9488"
    }

    fun resolveSubjectColor(
        subject: String,
        storedHex: String? = null
    ): androidx.compose.ui.graphics.Color {
        return parseHexColor(resolveSubjectColorHex(subject, storedHex))
    }

    val presetSwatches: List<GradientSwatch> = listOf(
        GradientSwatch(0, "Survey Teal", "সার্ভে টিল", "#0F766E", "#0284C7"),
        GradientSwatch(1, "Padma Blue", "পদ্মা নীল", "#1D4ED8", "#0EA5E9"),
        GradientSwatch(2, "Silk Emerald", "সিল্ক সবুজ", "#047857", "#14B8A6"),
        GradientSwatch(3, "Terracotta", "টেরাকোটা", "#C2410C", "#D97706"),
        GradientSwatch(4, "Indigo Blueprint", "ইন্ডিগো ব্লুপ্রিন্ট", "#4338CA", "#6366F1"),
        GradientSwatch(5, "Royal Violet", "রয়েল ভায়োলেট", "#6D28D9", "#A855F7"),
        GradientSwatch(6, "Crimson Brick", "লাল ইট", "#BE123C", "#F43F5E"),
        GradientSwatch(7, "Slate Graphite", "স্লেট গ্রাফাইট", "#334155", "#0F766E")
    )

    val periodSlotTimes: List<Pair<String, String>> = listOf(
        "08:00" to "08:45", // Period 1
        "08:45" to "09:30", // Period 2
        "09:30" to "10:15", // Period 3
        "10:15" to "11:00", // Period 4
        "11:00" to "11:45", // Period 5
        "11:45" to "12:30", // Period 6
        "12:30" to "13:15"  // Period 7
    )

    val routineEntries: List<RoutineEntry> = listOf(
        // SUNDAY
        RoutineEntry(
            id = "sun_p1",
            dayOfWeek = "SUNDAY",
            startPeriod = 1,
            endPeriod = 1,
            startTime = "08:00",
            endTime = "08:45",
            subject = "Physics-1",
            subjectColorHex = "#DB2777",
            teacher = "Md. Musfikur Rahman",
            teacherCode = "MR",
            room = "2203"
        ),
        RoutineEntry(
            id = "sun_p2",
            dayOfWeek = "SUNDAY",
            startPeriod = 2,
            endPeriod = 2,
            startTime = "08:45",
            endTime = "09:30",
            subject = "Basic Electricity",
            subjectColorHex = "#EA580C",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "2203"
        ),
        RoutineEntry(
            id = "sun_p3",
            dayOfWeek = "SUNDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "English-1",
            subjectColorHex = "#2563EB",
            teacher = "Abdur Nur Sardar",
            teacherCode = "ANS",
            room = "2203"
        ),
        RoutineEntry(
            id = "sun_p4",
            dayOfWeek = "SUNDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Mathematics-1",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2203"
        ),
        RoutineEntry(
            id = "sun_p5_7",
            dayOfWeek = "SUNDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Engineering Drawing",
            subjectColorHex = "#7C3AED",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "3301 & 3302",
            note = "Multi.P.B"
        ),

        // MONDAY
        RoutineEntry(
            id = "mon_p1_3",
            dayOfWeek = "MONDAY",
            startPeriod = 1,
            endPeriod = 3,
            startTime = "08:00",
            endTime = "10:15",
            subject = "Basic Electricity",
            subjectColorHex = "#EA580C",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "2503 (Lab)"
        ),
        RoutineEntry(
            id = "mon_p4",
            dayOfWeek = "MONDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Mathematics-1",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2203"
        ),
        RoutineEntry(
            id = "mon_p5_7",
            dayOfWeek = "MONDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Physics-1",
            subjectColorHex = "#DB2777",
            teacher = "Md. Musfikur Rahman",
            teacherCode = "MR",
            room = "2403",
            note = "L+P/1"
        ),

        // TUESDAY
        RoutineEntry(
            id = "tue_p1_3",
            dayOfWeek = "TUESDAY",
            startPeriod = 1,
            endPeriod = 3,
            startTime = "08:00",
            endTime = "10:15",
            subject = "Civil Engineering Materials",
            subjectColorHex = "#4D7C0F",
            teacher = "Golam Azam",
            teacherCode = "GA",
            room = "2101 (Lab)"
        ),
        RoutineEntry(
            id = "tue_p4",
            dayOfWeek = "TUESDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Basic Electricity",
            subjectColorHex = "#EA580C",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "2203"
        ),
        RoutineEntry(
            id = "tue_p5",
            dayOfWeek = "TUESDAY",
            startPeriod = 5,
            endPeriod = 5,
            startTime = "11:00",
            endTime = "11:45",
            subject = "Physics-1",
            subjectColorHex = "#DB2777",
            teacher = "Md. Musfikur Rahman",
            teacherCode = "MR",
            room = "2203"
        ),
        RoutineEntry(
            id = "tue_p6",
            dayOfWeek = "TUESDAY",
            startPeriod = 6,
            endPeriod = 6,
            startTime = "11:45",
            endTime = "12:30",
            subject = "Social Science",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2203"
        ),
        RoutineEntry(
            id = "tue_p7",
            dayOfWeek = "TUESDAY",
            startPeriod = 7,
            endPeriod = 7,
            startTime = "12:30",
            endTime = "13:15",
            subject = "Bangla-1",
            subjectColorHex = "#DC2626",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2203"
        ),

        // WEDNESDAY
        RoutineEntry(
            id = "wed_p1_2",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 1,
            endPeriod = 2,
            startTime = "08:00",
            endTime = "09:30",
            subject = "Engineering Drawing",
            subjectColorHex = "#7C3AED",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "3301 & 3302",
            note = "Multi.P.B"
        ),
        RoutineEntry(
            id = "wed_p3",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "Basic Electricity",
            subjectColorHex = "#EA580C",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "2203"
        ),
        RoutineEntry(
            id = "wed_p4",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Civil Engineering Materials",
            subjectColorHex = "#4D7C0F",
            teacher = "Golam Azam",
            teacherCode = "GA",
            room = "2203"
        ),
        RoutineEntry(
            id = "wed_p5",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 5,
            endPeriod = 5,
            startTime = "11:00",
            endTime = "11:45",
            subject = "Mathematics-1",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2203"
        ),
        RoutineEntry(
            id = "wed_p6",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 6,
            endPeriod = 6,
            startTime = "11:45",
            endTime = "12:30",
            subject = "Bangla-1",
            subjectColorHex = "#DC2626",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2203"
        ),
        RoutineEntry(
            id = "wed_p7",
            dayOfWeek = "WEDNESDAY",
            startPeriod = 7,
            endPeriod = 7,
            startTime = "12:30",
            endTime = "13:15",
            subject = "Free Period",
            subjectColorHex = "#64748B",
            teacher = "",
            teacherCode = "",
            room = "—",
            freePeriod = true
        ),

        // THURSDAY
        RoutineEntry(
            id = "thu_p1_3",
            dayOfWeek = "THURSDAY",
            startPeriod = 1,
            endPeriod = 3,
            startTime = "08:00",
            endTime = "10:15",
            subject = "Mathematics-1",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2203"
        ),
        RoutineEntry(
            id = "thu_p4",
            dayOfWeek = "THURSDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Social Science",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2203"
        ),
        RoutineEntry(
            id = "thu_p5",
            dayOfWeek = "THURSDAY",
            startPeriod = 5,
            endPeriod = 5,
            startTime = "11:00",
            endTime = "11:45",
            subject = "Physics-1",
            subjectColorHex = "#DB2777",
            teacher = "Md. Musfikur Rahman",
            teacherCode = "MR",
            room = "2203"
        ),
        RoutineEntry(
            id = "thu_p6",
            dayOfWeek = "THURSDAY",
            startPeriod = 6,
            endPeriod = 6,
            startTime = "11:45",
            endTime = "12:30",
            subject = "Civil Engineering Materials",
            subjectColorHex = "#4D7C0F",
            teacher = "Golam Azam",
            teacherCode = "GA",
            room = "2203"
        ),
        RoutineEntry(
            id = "thu_p7",
            dayOfWeek = "THURSDAY",
            startPeriod = 7,
            endPeriod = 7,
            startTime = "12:30",
            endTime = "13:15",
            subject = "English-1",
            subjectColorHex = "#2563EB",
            teacher = "Abdur Nur Sardar",
            teacherCode = "ANS",
            room = "2203"
        )
    )

    /**
     * SURVEYING — 1st Semester 2026 Class Routine (Total Load: 35 periods, Sun–Thu).
     * Strictly scoped to departmentId = "surveying" — never merged with Photogrammetry.
     */
    val surveyingRoutineEntries: List<RoutineEntry> = listOf(
        // SUNDAY (7 periods)
        RoutineEntry(
            id = "surv_sun_p1",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "SUNDAY",
            startPeriod = 1,
            endPeriod = 1,
            startTime = "08:00",
            endTime = "08:45",
            subject = "Physics-1",
            subjectCode = "25912",
            subjectColorHex = "#DB2777",
            teacher = "Md. Ataur Rahman",
            teacherCode = "AT",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_sun_p2",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "SUNDAY",
            startPeriod = 2,
            endPeriod = 2,
            startTime = "08:45",
            endTime = "09:30",
            subject = "Bangla-1",
            subjectCode = "25711",
            subjectColorHex = "#DC2626",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_sun_p3",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "SUNDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "Social Science",
            subjectCode = "25811",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_sun_p4",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "SUNDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Bangla-1",
            subjectCode = "25711",
            subjectColorHex = "#DC2626",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_sun_p5_7",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "SUNDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "Lab 2202",
            note = null
        ),

        // MONDAY (7 periods)
        RoutineEntry(
            id = "surv_mon_p1",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "MONDAY",
            startPeriod = 1,
            endPeriod = 1,
            startTime = "08:00",
            endTime = "08:45",
            subject = "Civil Engineering Materials",
            subjectCode = "26411",
            subjectColorHex = "#4D7C0F",
            teacher = "Jahanara Begum Laily",
            teacherCode = "JBL",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_mon_p2",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "MONDAY",
            startPeriod = 2,
            endPeriod = 2,
            startTime = "08:45",
            endTime = "09:30",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_mon_p3",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "MONDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_mon_p4",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "MONDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Civil Engineering Materials",
            subjectCode = "26411",
            subjectColorHex = "#4D7C0F",
            teacher = "Golam Azam",
            teacherCode = "GA",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_mon_p5_7",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "MONDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Social Science",
            subjectCode = "25811",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2201",
            note = null
        ),

        // TUESDAY (7 periods)
        RoutineEntry(
            id = "surv_tue_p1_3",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "TUESDAY",
            startPeriod = 1,
            endPeriod = 3,
            startTime = "08:00",
            endTime = "10:15",
            subject = "Basic Electricity",
            subjectCode = "26711",
            subjectColorHex = "#EA580C",
            teacher = "Md. Anamul Haque",
            teacherCode = "ANA",
            room = "Lab 2503",
            note = null
        ),
        RoutineEntry(
            id = "surv_tue_p4",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "TUESDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "English-1",
            subjectCode = "25712",
            subjectColorHex = "#2563EB",
            teacher = "Abdur Nur Sardar",
            teacherCode = "ANS",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_tue_p5_7",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "TUESDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Physics-1",
            subjectCode = "25912",
            subjectColorHex = "#DB2777",
            teacher = "Md. Ataur Rahman",
            teacherCode = "AT",
            room = "Lab 2405",
            note = null
        ),

        // WEDNESDAY (7 periods)
        RoutineEntry(
            id = "surv_wed_p1",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "WEDNESDAY",
            startPeriod = 1,
            endPeriod = 1,
            startTime = "08:00",
            endTime = "08:45",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_wed_p2",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "WEDNESDAY",
            startPeriod = 2,
            endPeriod = 2,
            startTime = "08:45",
            endTime = "09:30",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_wed_p3",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "WEDNESDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "English-1",
            subjectCode = "25712",
            subjectColorHex = "#2563EB",
            teacher = "Abdur Nur Sardar",
            teacherCode = "ANS",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_wed_p4_6",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "WEDNESDAY",
            startPeriod = 4,
            endPeriod = 6,
            startTime = "10:15",
            endTime = "12:30",
            subject = "Civil Engineering Materials",
            subjectCode = "26411",
            subjectColorHex = "#4D7C0F",
            teacher = "Jahanara Begum Laily",
            teacherCode = "JBL",
            room = "2105",
            note = null
        ),
        RoutineEntry(
            id = "surv_wed_p7",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "WEDNESDAY",
            startPeriod = 7,
            endPeriod = 7,
            startTime = "12:30",
            endTime = "13:15",
            subject = "Social Science",
            subjectCode = "25811",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2202",
            note = null
        ),

        // THURSDAY (7 periods)
        RoutineEntry(
            id = "surv_thu_p1",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "THURSDAY",
            startPeriod = 1,
            endPeriod = 1,
            startTime = "08:00",
            endTime = "08:45",
            subject = "Bangla-1",
            subjectCode = "25711",
            subjectColorHex = "#DC2626",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_thu_p2",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "THURSDAY",
            startPeriod = 2,
            endPeriod = 2,
            startTime = "08:45",
            endTime = "09:30",
            subject = "Social Science",
            subjectCode = "25811",
            subjectColorHex = "#D97706",
            teacher = "Md. Shahinur Rahman",
            teacherCode = "SR",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_thu_p3",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "THURSDAY",
            startPeriod = 3,
            endPeriod = 3,
            startTime = "09:30",
            endTime = "10:15",
            subject = "English-1",
            subjectCode = "25712",
            subjectColorHex = "#2563EB",
            teacher = "Abdur Nur Sardar",
            teacherCode = "ANS",
            room = "2202",
            note = null
        ),
        RoutineEntry(
            id = "surv_thu_p4",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "THURSDAY",
            startPeriod = 4,
            endPeriod = 4,
            startTime = "10:15",
            endTime = "11:00",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            teacher = "Md. Saruar Hossain",
            teacherCode = "SH",
            room = "2201",
            note = null
        ),
        RoutineEntry(
            id = "surv_thu_p5_7",
            departmentId = SURVEYING_DEPARTMENT_ID,
            semester = SEMESTER_EN,
            dayOfWeek = "THURSDAY",
            startPeriod = 5,
            endPeriod = 7,
            startTime = "11:00",
            endTime = "13:15",
            subject = "Engineering Drawing",
            subjectCode = "21011",
            subjectColorHex = "#7C3AED",
            teacher = "Md. Sharful Hassan",
            teacherCode = "MSH",
            room = "Lab 3102",
            note = null
        )
    )

    /**
     * Independent confirmed copy of Photogrammetry's routine for Land Resources.
     * Has its own unique IDs (`lr_*`) and departmentId so edits NEVER affect other departments.
     */
    val landResourcesRoutineEntries: List<RoutineEntry> = routineEntries.map { entry ->
        entry.copy(
            id = "lr_${entry.id}",
            departmentId = LAND_RESOURCES_DEPARTMENT_ID
        )
    }

    /**
     * Independent confirmed copy of Photogrammetry's routine for Geoinformatics.
     * Has its own unique IDs (`geo_*`) and departmentId so edits NEVER affect other departments.
     */
    val geoinformaticsRoutineEntries: List<RoutineEntry> = routineEntries.map { entry ->
        entry.copy(
            id = "geo_${entry.id}",
            departmentId = GEOINFORMATICS_DEPARTMENT_ID
        )
    }

    /** Combined pool tagged by each entry's own departmentId (for Firestore seed & unseeded cloud stream). */
    val allBundledRoutineEntries: List<RoutineEntry> =
        surveyingRoutineEntries +
            routineEntries +
            landResourcesRoutineEntries +
            geoinformaticsRoutineEntries

    val examEntries: List<ExamEntry> = listOf(
        ExamEntry(
            id = "exam_25911",
            subject = "Mathematics-1",
            subjectCode = "25911",
            subjectColorHex = "#0D9488",
            dateIso = "2026-12-13",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_25712",
            subject = "English-1",
            subjectCode = "25712",
            subjectColorHex = "#2563EB",
            dateIso = "2026-12-14",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_25811",
            subject = "Social Science",
            subjectCode = "25811",
            subjectColorHex = "#D97706",
            dateIso = "2026-12-15",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_25711",
            subject = "Bangla-1",
            subjectCode = "25711",
            subjectColorHex = "#DC2626",
            dateIso = "2026-12-17",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_25912",
            subject = "Physics-1",
            subjectCode = "25912",
            subjectColorHex = "#DB2777",
            dateIso = "2026-12-20",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_26711",
            subject = "Basic Electricity",
            subjectCode = "26711",
            subjectColorHex = "#EA580C",
            dateIso = "2026-12-21",
            startTime = "09:00",
            endTime = "10:00"
        ),
        ExamEntry(
            id = "exam_26411",
            subject = "Civil Engineering Materials",
            subjectCode = "26411",
            subjectColorHex = "#4D7C0F",
            dateIso = "2026-12-22",
            startTime = "09:00",
            endTime = "10:00"
        )
    )

    val initialNotices: List<NoticeEntry> = listOf(
        NoticeEntry(
            id = "notice_semester_start",
            title = "1st Semester 2026 Routine & Exam Schedule Published",
            body = "Classes for 1st Semester 2026 at Rajshahi Government Survey Institute run Sunday–Thursday from 8:00 AM to 1:15 PM (7 periods × 45 min), starting 11 October 2026. The 7-exam schedule runs 13–22 December 2026 (9:00 AM–10:00 AM). Authorized admins can post updates directly from the Admin panel.",
            publishedDateIso = "2026-10-11",
            pinned = true,
            authorName = "RGSI Academic Office"
        )
    )
}
