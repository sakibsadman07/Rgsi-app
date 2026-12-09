package com.example.data

import android.content.Context
import com.example.R
import com.example.util.LocaleUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RgsiRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    companion object {
        const val COLLECTION_DEPARTMENTS = "departments"
        const val COLLECTION_TEACHERS = "teachers"
        const val COLLECTION_ROUTINE = "routine_entries"
        const val COLLECTION_EXAMS = "exams"
        const val COLLECTION_NOTICES = "notices"
        const val COLLECTION_ADMINS = "admins"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    /**
     * Checks whether the current authenticated user is an authorized admin:
     * either verified bootstrapped admin email OR has a trusted /admins/{uid} doc.
     * Note: Server-side firestore.rules independently enforce this on every write.
     */
    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.uid.isBlank()) return false
        if (user.isEmailVerified &&
            user.email.equals(DefaultScheduleData.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
        ) {
            return true
        }
        val path = "$COLLECTION_ADMINS/${user.uid}"
        return try {
            val doc = db.collection(COLLECTION_ADMINS).document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    fun observeDepartments(): Flow<SyncSnapshot<DepartmentEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_DEPARTMENTS)
                .whereEqualTo("scope", "public")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        DepartmentEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val cloudIds = docs.mapTo(HashSet()) { it.id }
                    val merged = CloudDataMerger.mergeDepartments(docs)
                    SyncSnapshot(
                        items = merged,
                        isFromCache = snapshot.metadata.isFromCache,
                        isFromCloud = docs.isNotEmpty(),
                        cloudIds = cloudIds
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COLLECTION_DEPARTMENTS)
                    }
                    throw error
                }
        )
    }

    fun observeTeachers(): Flow<SyncSnapshot<TeacherEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_TEACHERS)
                .whereEqualTo("scope", "public")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        TeacherEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val cloudIds = docs.mapTo(HashSet()) { it.id }
                    val merged = CloudDataMerger.mergeTeachers(docs)
                    SyncSnapshot(
                        items = merged,
                        isFromCache = snapshot.metadata.isFromCache,
                        isFromCloud = docs.isNotEmpty(),
                        cloudIds = cloudIds
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COLLECTION_TEACHERS)
                    }
                    throw error
                }
        )
    }

    fun observeRoutine(): Flow<SyncSnapshot<RoutineEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_ROUTINE)
                .whereEqualTo("scope", "public")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        RoutineEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val cloudIds = docs.mapTo(HashSet()) { it.id }
                    val merged = CloudDataMerger.mergeRoutineEntries(docs)
                    SyncSnapshot(
                        items = merged,
                        isFromCache = snapshot.metadata.isFromCache,
                        isFromCloud = docs.isNotEmpty(),
                        cloudIds = cloudIds
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COLLECTION_ROUTINE)
                    }
                    throw error
                }
        )
    }

    fun observeExams(): Flow<SyncSnapshot<ExamEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_EXAMS)
                .whereEqualTo("scope", "public")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        ExamEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val cloudIds = docs.mapTo(HashSet()) { it.id }
                    val merged = CloudDataMerger.mergeExams(docs)
                    SyncSnapshot(
                        items = merged,
                        isFromCache = snapshot.metadata.isFromCache,
                        isFromCloud = docs.isNotEmpty(),
                        cloudIds = cloudIds
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COLLECTION_EXAMS)
                    }
                    throw error
                }
        )
    }

    fun observeNotices(): Flow<SyncSnapshot<NoticeEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_NOTICES)
                .whereEqualTo("scope", "public")
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        NoticeEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val cloudIds = docs.mapTo(HashSet()) { it.id }
                    val merged = CloudDataMerger.mergeNotices(docs)
                    SyncSnapshot(
                        items = merged,
                        isFromCache = snapshot.metadata.isFromCache,
                        isFromCloud = docs.isNotEmpty(),
                        cloudIds = cloudIds
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, COLLECTION_NOTICES)
                    }
                    throw error
                }
        )
    }

    // --- Admin CRUD: Departments ---
    suspend fun saveDepartment(entry: DepartmentEntry, isExistingCloudDoc: Boolean): Result<Unit> {
        var docPath = COLLECTION_DEPARTMENTS
        return try {
            val uid = requireUserId()
            val nameEn = entry.nameEn.trim()
            require(nameEn.isNotEmpty() && nameEn.length <= 80) {
                "Department English name is required (max 80 chars)."
            }
            val nameBn = entry.nameBn.trim().take(80)
            require(entry.displayOrder in 0..1000) {
                "Display order must be between 0 and 1000."
            }

            val slugId = if (entry.id.isNotBlank() && isValidDocId(entry.id)) {
                entry.id
            } else {
                val base = nameEn.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .take(48)
                if (base.isNotEmpty() && isValidDocId(base)) base else db.collection(COLLECTION_DEPARTMENTS).document().id
            }
            val docRef = db.collection(COLLECTION_DEPARTMENTS).document(slugId)
            docPath = docRef.path

            val reviewed = entry.effectiveRoutineReviewed
            if (isExistingCloudDoc) {
                docRef.update(
                    mapOf(
                        "nameEn" to nameEn,
                        "nameBn" to nameBn,
                        "active" to entry.active,
                        "displayOrder" to entry.displayOrder,
                        "routineReviewed" to reviewed,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "scope" to "public",
                        "nameEn" to nameEn,
                        "nameBn" to nameBn,
                        "active" to entry.active,
                        "displayOrder" to entry.displayOrder,
                        "routineReviewed" to reviewed,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun toggleDepartmentActive(deptId: String, active: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_DEPARTMENTS/$deptId"
        return try {
            val uid = requireUserId()
            require(isValidDocId(deptId)) { "Invalid department ID." }
            db.collection(COLLECTION_DEPARTMENTS).document(deptId).update(
                mapOf(
                    "active" to active,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDepartmentRoutineReviewed(
        dept: DepartmentEntry,
        reviewed: Boolean,
        isExistingCloudDoc: Boolean
    ): Result<Unit> {
        val docPath = "$COLLECTION_DEPARTMENTS/${dept.id}"
        return try {
            val uid = requireUserId()
            require(isValidDocId(dept.id)) { "Invalid department ID." }
            val docRef = db.collection(COLLECTION_DEPARTMENTS).document(dept.id)
            if (isExistingCloudDoc) {
                docRef.update(
                    mapOf(
                        "routineReviewed" to reviewed,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "scope" to "public",
                        "nameEn" to dept.nameEn.trim().take(80),
                        "nameBn" to dept.nameBn.trim().take(80),
                        "active" to dept.active,
                        "displayOrder" to dept.displayOrder.coerceIn(0, 1000),
                        "routineReviewed" to reviewed,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateDepartmentOrder(deptId: String, displayOrder: Int): Result<Unit> {
        val docPath = "$COLLECTION_DEPARTMENTS/$deptId"
        return try {
            val uid = requireUserId()
            require(isValidDocId(deptId)) { "Invalid department ID." }
            require(displayOrder in 0..1000) { "Display order must be 0..1000." }
            db.collection(COLLECTION_DEPARTMENTS).document(deptId).update(
                mapOf(
                    "displayOrder" to displayOrder,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDepartment(deptId: String): Result<Unit> {
        val docPath = "$COLLECTION_DEPARTMENTS/$deptId"
        return try {
            requireUserId()
            require(isValidDocId(deptId)) { "Invalid department ID." }
            db.collection(COLLECTION_DEPARTMENTS).document(deptId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin CRUD: Teachers ---
    suspend fun saveTeacher(
        entry: TeacherEntry,
        isExistingCloudDoc: Boolean,
        seedMissingEntries: List<TeacherEntry> = emptyList()
    ): Result<Unit> {
        var docPath = COLLECTION_TEACHERS
        return try {
            val uid = requireUserId()
            val deptId = entry.departmentId.trim()
            require(isValidDocId(deptId)) { "Department selection is required." }
            val name = entry.name.trim()
            require(name.isNotEmpty() && name.length <= 100) {
                "Teacher full name is required (max 100 chars)."
            }
            val abbr = entry.abbreviation.trim().uppercase()
            require(abbr.isNotEmpty() && abbr.length <= 16) {
                "Teacher abbreviation is required (max 16 chars)."
            }

            val docRef = if (entry.id.isNotBlank() && isValidDocId(entry.id)) {
                db.collection(COLLECTION_TEACHERS).document(entry.id)
            } else {
                db.collection(COLLECTION_TEACHERS).document()
            }
            docPath = docRef.path

            if (isExistingCloudDoc) {
                docRef.update(
                    mapOf(
                        "departmentId" to deptId,
                        "name" to name,
                        "abbreviation" to abbr,
                        "active" to entry.active,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val extras = seedMissingEntries.filter { it.id != docRef.id && isValidDocId(it.id) }
                if (extras.isEmpty()) {
                    docRef.set(
                        mapOf(
                            "scope" to "public",
                            "departmentId" to deptId,
                            "name" to name,
                            "abbreviation" to abbr,
                            "active" to entry.active,
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    val batch = db.batch()
                    batch.set(
                        docRef,
                        mapOf(
                            "scope" to "public",
                            "departmentId" to deptId,
                            "name" to name,
                            "abbreviation" to abbr,
                            "active" to entry.active,
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    extras.forEach { seed ->
                        batch.set(
                            db.collection(COLLECTION_TEACHERS).document(seed.id),
                            mapOf(
                                "scope" to "public",
                                "departmentId" to seed.departmentId,
                                "name" to seed.name,
                                "abbreviation" to seed.abbreviation,
                                "active" to seed.active,
                                "updatedBy" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteTeacher(teacherId: String): Result<Unit> {
        val docPath = "$COLLECTION_TEACHERS/$teacherId"
        return try {
            requireUserId()
            require(isValidDocId(teacherId)) { "Invalid teacher ID." }
            db.collection(COLLECTION_TEACHERS).document(teacherId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin CRUD: Routine ---
    suspend fun saveRoutineEntry(
        entry: RoutineEntry,
        isExistingCloudDoc: Boolean,
        seedMissingEntries: List<RoutineEntry> = emptyList()
    ): Result<Unit> {
        var docPath = COLLECTION_ROUTINE
        return try {
            val uid = requireUserId()
            val cleanDeptId = entry.departmentId.trim()
            require(isValidDocId(cleanDeptId)) { "Department selection is required." }
            val cleanDay = entry.dayOfWeek.uppercase()
            require(cleanDay in listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY")) {
                "Day must be Sunday through Thursday."
            }
            require(entry.startPeriod in 1..7 && entry.endPeriod in entry.startPeriod..7) {
                "Period range must be between 1 and 7."
            }
            require(LocaleUtils.isValidTime(entry.startTime) && LocaleUtils.isValidTime(entry.endTime)) {
                "Time must use 24-hour HH:mm format."
            }
            val subject = entry.subject.trim()
            require(subject.isNotEmpty() && subject.length <= 100) {
                "Subject name is required (max 100 chars)."
            }
            val colorHex = entry.subjectColorHex.trim().uppercase()
            require(LocaleUtils.isValidHexColor(colorHex)) {
                "Subject color must be a valid #RRGGBB hex."
            }
            val subjectCode = entry.subjectCode.trim().take(24)
            val semester = entry.semester.trim().ifEmpty { DefaultScheduleData.SEMESTER_EN }.take(60)
            val teacher = entry.teacher.trim().take(100)
            val teacherCode = entry.teacherCode.trim().take(16)
            val room = entry.room.trim().take(60)
            val note = entry.note?.trim()?.takeIf { it.isNotEmpty() }?.take(160)

            val docRef = if (entry.id.isNotBlank() && isValidDocId(entry.id)) {
                db.collection(COLLECTION_ROUTINE).document(entry.id)
            } else {
                db.collection(COLLECTION_ROUTINE).document()
            }
            docPath = docRef.path

            if (isExistingCloudDoc) {
                val updateMap = mutableMapOf<String, Any?>(
                    "departmentId" to cleanDeptId,
                    "semester" to semester,
                    "dayOfWeek" to cleanDay,
                    "startPeriod" to entry.startPeriod,
                    "endPeriod" to entry.endPeriod,
                    "startTime" to entry.startTime.trim(),
                    "endTime" to entry.endTime.trim(),
                    "subject" to subject,
                    "subjectCode" to subjectCode,
                    "subjectColorHex" to colorHex,
                    "teacher" to teacher,
                    "teacherCode" to teacherCode,
                    "room" to room,
                    "note" to note,
                    "freePeriod" to entry.freePeriod,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = routineCreateMap(
                    uid = uid,
                    deptId = cleanDeptId,
                    semester = semester,
                    dayOfWeek = cleanDay,
                    startPeriod = entry.startPeriod,
                    endPeriod = entry.endPeriod,
                    startTime = entry.startTime.trim(),
                    endTime = entry.endTime.trim(),
                    subject = subject,
                    subjectCode = subjectCode,
                    subjectColorHex = colorHex,
                    teacher = teacher,
                    teacherCode = teacherCode,
                    room = room,
                    note = note,
                    freePeriod = entry.freePeriod
                )
                val extras = seedMissingEntries.filter { it.id != docRef.id && isValidDocId(it.id) }
                if (extras.isEmpty()) {
                    docRef.set(createMap).await()
                } else {
                    val batch = db.batch()
                    batch.set(docRef, createMap)
                    extras.forEach { seed ->
                        batch.set(
                            db.collection(COLLECTION_ROUTINE).document(seed.id),
                            routineCreateMap(
                                uid = uid,
                                deptId = seed.departmentId,
                                semester = seed.semester,
                                dayOfWeek = seed.dayOfWeek,
                                startPeriod = seed.startPeriod,
                                endPeriod = seed.endPeriod,
                                startTime = seed.startTime,
                                endTime = seed.endTime,
                                subject = seed.subject,
                                subjectCode = seed.subjectCode,
                                subjectColorHex = seed.subjectColorHex,
                                teacher = seed.teacher,
                                teacherCode = seed.teacherCode,
                                room = seed.room,
                                note = seed.note,
                                freePeriod = seed.freePeriod
                            )
                        )
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    /**
     * Atomically creates or updates a shared LPG routine class across all three LPG departments
     * (Photogrammetry, Land Resources, Geoinformatics) in a single Firestore WriteBatch.
     */
    suspend fun saveSharedLpgRoutineEntry(
        entry: RoutineEntry,
        existingCloudEntries: List<RoutineEntry>,
        seedMissingEntriesByDept: Map<String, List<RoutineEntry>> = emptyMap()
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanDay = entry.dayOfWeek.uppercase()
            require(cleanDay in listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY")) {
                "Day must be Sunday through Thursday."
            }
            require(entry.startPeriod in 1..7 && entry.endPeriod in entry.startPeriod..7) {
                "Period range must be between 1 and 7."
            }
            require(LocaleUtils.isValidTime(entry.startTime) && LocaleUtils.isValidTime(entry.endTime)) {
                "Time must use 24-hour HH:mm format."
            }
            val subject = entry.subject.trim()
            require(subject.isNotEmpty() && subject.length <= 100) {
                "Subject name is required (max 100 chars)."
            }
            val colorHex = entry.subjectColorHex.trim().uppercase()
            require(LocaleUtils.isValidHexColor(colorHex)) {
                "Subject color must be a valid #RRGGBB hex."
            }
            val subjectCode = entry.subjectCode.trim().take(24)
            val semester = entry.semester.trim().ifEmpty { DefaultScheduleData.SEMESTER_EN }.take(60)
            val teacher = entry.teacher.trim().take(100)
            val teacherCode = entry.teacherCode.trim().take(16)
            val room = entry.room.trim().take(60)
            val note = entry.note?.trim()?.takeIf { it.isNotEmpty() }?.take(160)

            val existingByDept = existingCloudEntries
                .filter { it.id.isNotBlank() && isValidDocId(it.id) }
                .associateBy { it.departmentId }

            val batch = db.batch()
            DefaultScheduleData.lpgDepartmentIds.forEach { deptId ->
                val existing = existingByDept[deptId]
                if (existing != null) {
                    val docRef = db.collection(COLLECTION_ROUTINE).document(existing.id)
                    val updateMap = mutableMapOf<String, Any?>(
                        "departmentId" to deptId,
                        "semester" to semester,
                        "dayOfWeek" to cleanDay,
                        "startPeriod" to entry.startPeriod,
                        "endPeriod" to entry.endPeriod,
                        "startTime" to entry.startTime.trim(),
                        "endTime" to entry.endTime.trim(),
                        "subject" to subject,
                        "subjectCode" to subjectCode,
                        "subjectColorHex" to colorHex,
                        "teacher" to teacher,
                        "teacherCode" to teacherCode,
                        "room" to room,
                        "note" to note,
                        "freePeriod" to entry.freePeriod,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.update(docRef, updateMap)
                } else {
                    val docRef = db.collection(COLLECTION_ROUTINE).document()
                    batch.set(
                        docRef,
                        routineCreateMap(
                            uid = uid,
                            deptId = deptId,
                            semester = semester,
                            dayOfWeek = cleanDay,
                            startPeriod = entry.startPeriod,
                            endPeriod = entry.endPeriod,
                            startTime = entry.startTime.trim(),
                            endTime = entry.endTime.trim(),
                            subject = subject,
                            subjectCode = subjectCode,
                            subjectColorHex = colorHex,
                            teacher = teacher,
                            teacherCode = teacherCode,
                            room = room,
                            note = note,
                            freePeriod = entry.freePeriod
                        )
                    )
                    seedMissingEntriesByDept[deptId]
                        .orEmpty()
                        .filter { it.id != docRef.id && isValidDocId(it.id) }
                        .forEach { seed ->
                            batch.set(
                                db.collection(COLLECTION_ROUTINE).document(seed.id),
                                routineCreateMap(
                                    uid = uid,
                                    deptId = seed.departmentId,
                                    semester = seed.semester,
                                    dayOfWeek = seed.dayOfWeek,
                                    startPeriod = seed.startPeriod,
                                    endPeriod = seed.endPeriod,
                                    startTime = seed.startTime,
                                    endTime = seed.endTime,
                                    subject = seed.subject,
                                    subjectCode = seed.subjectCode,
                                    subjectColorHex = seed.subjectColorHex,
                                    teacher = seed.teacher,
                                    teacherCode = seed.teacherCode,
                                    room = seed.room,
                                    note = seed.note,
                                    freePeriod = seed.freePeriod
                                )
                            )
                        }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingCloudEntries.isNotEmpty()) OperationType.UPDATE else OperationType.CREATE,
                COLLECTION_ROUTINE
            )
            Result.failure(e)
        }
    }

    private fun routineCreateMap(
        uid: String,
        deptId: String,
        semester: String,
        dayOfWeek: String,
        startPeriod: Int,
        endPeriod: Int,
        startTime: String,
        endTime: String,
        subject: String,
        subjectCode: String?,
        subjectColorHex: String,
        teacher: String,
        teacherCode: String,
        room: String,
        note: String?,
        freePeriod: Boolean
    ): Map<String, Any> = mapOf<String, Any?>(
        "scope" to "public",
        "departmentId" to deptId,
        "semester" to semester,
        "dayOfWeek" to dayOfWeek,
        "startPeriod" to startPeriod,
        "endPeriod" to endPeriod,
        "startTime" to startTime,
        "endTime" to endTime,
        "subject" to subject,
        "subjectCode" to subjectCode?.takeIf { it.isNotBlank() },
        "subjectColorHex" to subjectColorHex,
        "teacher" to teacher,
        "teacherCode" to teacherCode,
        "room" to room,
        "note" to note?.takeIf { it.isNotBlank() },
        "freePeriod" to freePeriod,
        "updatedBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }

    /** Atomically deletes matching shared LPG routine docs across departments. */
    suspend fun deleteSharedLpgRoutineEntries(entryIds: List<String>): Result<Unit> {
        return try {
            requireUserId()
            val validIds = entryIds.distinct().filter { it.isNotBlank() && isValidDocId(it) }
            require(validIds.isNotEmpty()) { "No valid routine entries to delete." }
            val batch = db.batch()
            validIds.forEach { id ->
                batch.delete(db.collection(COLLECTION_ROUTINE).document(id))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, COLLECTION_ROUTINE)
            Result.failure(e)
        }
    }

    /** Atomically updates routineReviewed for all three LPG departments. */
    suspend fun setLpgDepartmentsRoutineReviewed(
        departments: List<DepartmentEntry>,
        reviewed: Boolean,
        existingCloudIds: Set<String>
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val byId = departments.associateBy { it.id }
            DefaultScheduleData.lpgDepartmentIds.forEach { deptId ->
                val dept = byId[deptId]
                    ?: DefaultScheduleData.defaultDepartments.first { it.id == deptId }
                val docRef = db.collection(COLLECTION_DEPARTMENTS).document(deptId)
                if (deptId in existingCloudIds) {
                    batch.update(
                        docRef,
                        mapOf(
                            "routineReviewed" to reviewed,
                            "updatedBy" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        docRef,
                        mapOf(
                            "scope" to "public",
                            "nameEn" to dept.nameEn.trim(),
                            "nameBn" to dept.nameBn.trim(),
                            "active" to dept.active,
                            "displayOrder" to dept.displayOrder,
                            "routineReviewed" to reviewed,
                            "updatedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, COLLECTION_DEPARTMENTS)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineEntry(entryId: String): Result<Unit> {
        val docPath = "$COLLECTION_ROUTINE/$entryId"
        return try {
            requireUserId()
            require(isValidDocId(entryId)) { "Invalid entry ID." }
            db.collection(COLLECTION_ROUTINE).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin CRUD: Exams ---
    suspend fun saveExamEntry(entry: ExamEntry, isExistingCloudDoc: Boolean): Result<Unit> {
        var docPath = COLLECTION_EXAMS
        return try {
            val uid = requireUserId()
            val cleanDeptId = entry.departmentId.trim()
            require(isValidDocId(cleanDeptId)) { "Department selection is required." }
            val subject = entry.subject.trim()
            require(subject.isNotEmpty() && subject.length <= 100) {
                "Exam subject is required (max 100 chars)."
            }
            val code = entry.subjectCode.trim()
            require(code.isNotEmpty() && code.length <= 24) {
                "Subject code is required."
            }
            val colorHex = entry.subjectColorHex.trim().uppercase()
            require(LocaleUtils.isValidHexColor(colorHex)) {
                "Subject color must be a valid #RRGGBB hex."
            }
            require(LocaleUtils.isValidIsoDate(entry.dateIso)) {
                "Date must use YYYY-MM-DD format."
            }
            require(LocaleUtils.isValidTime(entry.startTime) && LocaleUtils.isValidTime(entry.endTime)) {
                "Time must use 24-hour HH:mm format."
            }
            val room = entry.room?.trim()?.takeIf { it.isNotEmpty() }?.take(60)

            val docRef = if (entry.id.isNotBlank() && isValidDocId(entry.id)) {
                db.collection(COLLECTION_EXAMS).document(entry.id)
            } else {
                db.collection(COLLECTION_EXAMS).document()
            }
            docPath = docRef.path

            if (isExistingCloudDoc) {
                val updateMap = mapOf<String, Any?>(
                    "departmentId" to cleanDeptId,
                    "subject" to subject,
                    "subjectCode" to code,
                    "subjectColorHex" to colorHex,
                    "dateIso" to entry.dateIso.trim(),
                    "startTime" to entry.startTime.trim(),
                    "endTime" to entry.endTime.trim(),
                    "room" to room,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf<String, Any?>(
                    "scope" to "public",
                    "departmentId" to cleanDeptId,
                    "subject" to subject,
                    "subjectCode" to code,
                    "subjectColorHex" to colorHex,
                    "dateIso" to entry.dateIso.trim(),
                    "startTime" to entry.startTime.trim(),
                    "endTime" to entry.endTime.trim(),
                    "room" to room,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteExamEntry(examId: String): Result<Unit> {
        val docPath = "$COLLECTION_EXAMS/$examId"
        return try {
            requireUserId()
            require(isValidDocId(examId)) { "Invalid exam ID." }
            db.collection(COLLECTION_EXAMS).document(examId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin CRUD: Notices ---
    suspend fun saveNoticeEntry(entry: NoticeEntry, isExistingCloudDoc: Boolean): Result<Unit> {
        var docPath = COLLECTION_NOTICES
        return try {
            val uid = requireUserId()
            val cleanDeptId = entry.departmentId.trim()
            require(isValidDocId(cleanDeptId)) { "Department selection is required." }
            val title = entry.title.trim()
            require(title.isNotEmpty() && title.length <= 140) {
                "Notice title is required (max 140 chars)."
            }
            val body = entry.body.trim()
            require(body.isNotEmpty() && body.length <= 3000) {
                "Notice description is required (max 3000 chars)."
            }
            require(LocaleUtils.isValidIsoDate(entry.publishedDateIso)) {
                "Publish date must use YYYY-MM-DD format."
            }
            val rawUrl = entry.imageUrl?.trim()?.takeIf { it.isNotEmpty() }
            if (rawUrl != null) {
                require(LocaleUtils.isSafeNoticeImageUrl(rawUrl)) {
                    "Image URL must use HTTPS from raw.githubusercontent.com, firebasestorage.googleapis.com, images.unsplash.com, or i.imgur.com."
                }
            }
            val authorName = (entry.authorName.trim().ifEmpty {
                auth.currentUser?.displayName ?: "RGSI Admin"
            }).take(80)

            val docRef = if (entry.id.isNotBlank() && isValidDocId(entry.id)) {
                db.collection(COLLECTION_NOTICES).document(entry.id)
            } else {
                db.collection(COLLECTION_NOTICES).document()
            }
            docPath = docRef.path

            if (isExistingCloudDoc) {
                val updateMap = mapOf<String, Any?>(
                    "departmentId" to cleanDeptId,
                    "title" to title,
                    "body" to body,
                    "publishedDateIso" to entry.publishedDateIso.trim(),
                    "pinned" to entry.pinned,
                    "imageUrl" to rawUrl,
                    "authorName" to authorName,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            } else {
                val createMap = mapOf<String, Any?>(
                    "scope" to "public",
                    "departmentId" to cleanDeptId,
                    "title" to title,
                    "body" to body,
                    "publishedDateIso" to entry.publishedDateIso.trim(),
                    "pinned" to entry.pinned,
                    "imageUrl" to rawUrl,
                    "authorName" to authorName,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingCloudDoc) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun toggleNoticePin(noticeId: String, pinned: Boolean): Result<Unit> {
        val docPath = "$COLLECTION_NOTICES/$noticeId"
        return try {
            val uid = requireUserId()
            require(isValidDocId(noticeId)) { "Invalid notice ID." }
            db.collection(COLLECTION_NOTICES).document(noticeId).update(
                mapOf(
                    "pinned" to pinned,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNoticeEntry(noticeId: String): Result<Unit> {
        val docPath = "$COLLECTION_NOTICES/$noticeId"
        return try {
            requireUserId()
            require(isValidDocId(noticeId)) { "Invalid notice ID." }
            db.collection(COLLECTION_NOTICES).document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * One-tap admin batch seed of all official 1st Semester 2026 routine, exams, and welcome notice.
     * Safely updates pre-existing documents without overwriting `createdAt` (required by firestore.rules).
     */
    suspend fun seedDefaultData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val existingDeptIds = db.collection(COLLECTION_DEPARTMENTS)
                .whereEqualTo("scope", "public").get().await().documents.mapTo(HashSet()) { it.id }
            val existingTeacherIds = db.collection(COLLECTION_TEACHERS)
                .whereEqualTo("scope", "public").get().await().documents.mapTo(HashSet()) { it.id }
            val existingRoutineIds = db.collection(COLLECTION_ROUTINE)
                .whereEqualTo("scope", "public").get().await().documents.mapTo(HashSet()) { it.id }
            val existingExamIds = db.collection(COLLECTION_EXAMS)
                .whereEqualTo("scope", "public").get().await().documents.mapTo(HashSet()) { it.id }
            val existingNoticeIds = db.collection(COLLECTION_NOTICES)
                .whereEqualTo("scope", "public").get().await().documents.mapTo(HashSet()) { it.id }

            val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Pair<Boolean, Map<String, Any>>>>()

            DefaultScheduleData.defaultDepartments.forEach { dept ->
                val ref = db.collection(COLLECTION_DEPARTMENTS).document(dept.id)
                val exists = dept.id in existingDeptIds
                val map = if (exists) {
                    mapOf<String, Any>(
                        "nameEn" to dept.nameEn,
                        "nameBn" to dept.nameBn,
                        "active" to dept.active,
                        "displayOrder" to dept.displayOrder,
                        "routineReviewed" to dept.effectiveRoutineReviewed,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf<String, Any>(
                        "scope" to "public",
                        "nameEn" to dept.nameEn,
                        "nameBn" to dept.nameBn,
                        "active" to dept.active,
                        "displayOrder" to dept.displayOrder,
                        "routineReviewed" to dept.effectiveRoutineReviewed,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                writes += ref to (exists to map)
            }

            DefaultScheduleData.defaultTeachers.forEach { teacher ->
                val ref = db.collection(COLLECTION_TEACHERS).document(teacher.id)
                val exists = teacher.id in existingTeacherIds
                val map = if (exists) {
                    mapOf<String, Any>(
                        "departmentId" to teacher.departmentId,
                        "name" to teacher.name,
                        "abbreviation" to teacher.abbreviation,
                        "active" to teacher.active,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf<String, Any>(
                        "scope" to "public",
                        "departmentId" to teacher.departmentId,
                        "name" to teacher.name,
                        "abbreviation" to teacher.abbreviation,
                        "active" to teacher.active,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                writes += ref to (exists to map)
            }

            DefaultScheduleData.allBundledRoutineEntries.forEach { entry ->
                val ref = db.collection(COLLECTION_ROUTINE).document(entry.id)
                val exists = entry.id in existingRoutineIds
                val map = if (exists) {
                    mapOf<String, Any?>(
                        "departmentId" to entry.departmentId,
                        "semester" to entry.semester,
                        "dayOfWeek" to entry.dayOfWeek,
                        "startPeriod" to entry.startPeriod,
                        "endPeriod" to entry.endPeriod,
                        "startTime" to entry.startTime,
                        "endTime" to entry.endTime,
                        "subject" to entry.subject,
                        "subjectCode" to entry.subjectCode.takeIf { it.isNotBlank() },
                        "subjectColorHex" to entry.subjectColorHex,
                        "teacher" to entry.teacher,
                        "teacherCode" to entry.teacherCode,
                        "room" to entry.room,
                        "note" to entry.note,
                        "freePeriod" to entry.freePeriod,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }.mapValues { it.value!! }
                } else {
                    routineCreateMap(
                        uid = uid,
                        deptId = entry.departmentId,
                        semester = entry.semester,
                        dayOfWeek = entry.dayOfWeek,
                        startPeriod = entry.startPeriod,
                        endPeriod = entry.endPeriod,
                        startTime = entry.startTime,
                        endTime = entry.endTime,
                        subject = entry.subject,
                        subjectCode = entry.subjectCode,
                        subjectColorHex = entry.subjectColorHex,
                        teacher = entry.teacher,
                        teacherCode = entry.teacherCode,
                        room = entry.room,
                        note = entry.note,
                        freePeriod = entry.freePeriod
                    )
                }
                writes += ref to (exists to map)
            }

            DefaultScheduleData.examEntries.forEach { exam ->
                val ref = db.collection(COLLECTION_EXAMS).document(exam.id)
                val exists = exam.id in existingExamIds
                val map = if (exists) {
                    mapOf<String, Any?>(
                        "departmentId" to exam.departmentId,
                        "subject" to exam.subject,
                        "subjectCode" to exam.subjectCode,
                        "subjectColorHex" to exam.subjectColorHex,
                        "dateIso" to exam.dateIso,
                        "startTime" to exam.startTime,
                        "endTime" to exam.endTime,
                        "room" to exam.room,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }.mapValues { it.value!! }
                } else {
                    mapOf<String, Any?>(
                        "scope" to "public",
                        "departmentId" to exam.departmentId,
                        "subject" to exam.subject,
                        "subjectCode" to exam.subjectCode,
                        "subjectColorHex" to exam.subjectColorHex,
                        "dateIso" to exam.dateIso,
                        "startTime" to exam.startTime,
                        "endTime" to exam.endTime,
                        "room" to exam.room,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }.mapValues { it.value!! }
                }
                writes += ref to (exists to map)
            }

            DefaultScheduleData.initialNotices.forEach { notice ->
                val ref = db.collection(COLLECTION_NOTICES).document(notice.id)
                val exists = notice.id in existingNoticeIds
                val map = if (exists) {
                    mapOf<String, Any?>(
                        "departmentId" to notice.departmentId,
                        "title" to notice.title,
                        "body" to notice.body,
                        "publishedDateIso" to notice.publishedDateIso,
                        "pinned" to notice.pinned,
                        "imageUrl" to notice.imageUrl,
                        "authorName" to notice.authorName,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }.mapValues { it.value!! }
                } else {
                    mapOf<String, Any?>(
                        "scope" to "public",
                        "departmentId" to notice.departmentId,
                        "title" to notice.title,
                        "body" to notice.body,
                        "publishedDateIso" to notice.publishedDateIso,
                        "pinned" to notice.pinned,
                        "imageUrl" to notice.imageUrl,
                        "authorName" to notice.authorName,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }.mapValues { it.value!! }
                }
                writes += ref to (exists to map)
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, info) ->
                    val (exists, map) = info
                    if (exists) {
                        batch.update(ref, map)
                    } else {
                        batch.set(ref, map)
                    }
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_batch")
            Result.failure(e)
        }
    }

    private fun isValidDocId(id: String): Boolean =
        id.length in 1..128 && Regex("^[a-zA-Z0-9_\\-]+$").matches(id)
}
