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
                    val sorted = docs.sortedWith(
                        compareBy<RoutineEntry> { ClassDay.fromKey(it.dayOfWeek).ordinal }
                            .thenBy { it.startPeriod }
                    )
                    if (sorted.isEmpty()) {
                        SyncSnapshot(
                            items = DefaultScheduleData.routineEntries,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = false
                        )
                    } else {
                        SyncSnapshot(
                            items = sorted,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = true
                        )
                    }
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
                    ).sortedWith(compareBy<ExamEntry> { it.dateIso }.thenBy { it.startTime })

                    if (docs.isEmpty()) {
                        SyncSnapshot(
                            items = DefaultScheduleData.examEntries,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = false
                        )
                    } else {
                        SyncSnapshot(
                            items = docs,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = true
                        )
                    }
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
                    ).sortedWith(
                        compareByDescending<NoticeEntry> { it.pinned }
                            .thenByDescending { it.publishedDateIso }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )

                    if (docs.isEmpty()) {
                        SyncSnapshot(
                            items = DefaultScheduleData.initialNotices,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = false
                        )
                    } else {
                        SyncSnapshot(
                            items = docs,
                            isFromCache = snapshot.metadata.isFromCache,
                            isFromCloud = true
                        )
                    }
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

    // --- Admin CRUD: Routine ---
    suspend fun saveRoutineEntry(entry: RoutineEntry, isExistingCloudDoc: Boolean): Result<Unit> {
        var docPath = COLLECTION_ROUTINE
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
                    "dayOfWeek" to cleanDay,
                    "startPeriod" to entry.startPeriod,
                    "endPeriod" to entry.endPeriod,
                    "startTime" to entry.startTime.trim(),
                    "endTime" to entry.endTime.trim(),
                    "subject" to subject,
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
                val createMap = mapOf<String, Any?>(
                    "scope" to "public",
                    "dayOfWeek" to cleanDay,
                    "startPeriod" to entry.startPeriod,
                    "endPeriod" to entry.endPeriod,
                    "startTime" to entry.startTime.trim(),
                    "endTime" to entry.endTime.trim(),
                    "subject" to subject,
                    "subjectColorHex" to colorHex,
                    "teacher" to teacher,
                    "teacherCode" to teacherCode,
                    "room" to room,
                    "note" to note,
                    "freePeriod" to entry.freePeriod,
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
     */
    suspend fun seedDefaultData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            DefaultScheduleData.routineEntries.forEach { entry ->
                val ref = db.collection(COLLECTION_ROUTINE).document(entry.id)
                val map = mapOf<String, Any?>(
                    "scope" to "public",
                    "dayOfWeek" to entry.dayOfWeek,
                    "startPeriod" to entry.startPeriod,
                    "endPeriod" to entry.endPeriod,
                    "startTime" to entry.startTime,
                    "endTime" to entry.endTime,
                    "subject" to entry.subject,
                    "subjectColorHex" to entry.subjectColorHex,
                    "teacher" to entry.teacher,
                    "teacherCode" to entry.teacherCode,
                    "room" to entry.room,
                    "note" to entry.note,
                    "freePeriod" to entry.freePeriod,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(ref, map)
            }
            DefaultScheduleData.examEntries.forEach { exam ->
                val ref = db.collection(COLLECTION_EXAMS).document(exam.id)
                val map = mapOf<String, Any?>(
                    "scope" to "public",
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
                ).filterValues { it != null }
                batch.set(ref, map)
            }
            DefaultScheduleData.initialNotices.forEach { notice ->
                val ref = db.collection(COLLECTION_NOTICES).document(notice.id)
                val map = mapOf<String, Any?>(
                    "scope" to "public",
                    "title" to notice.title,
                    "body" to notice.body,
                    "publishedDateIso" to notice.publishedDateIso,
                    "pinned" to notice.pinned,
                    "imageUrl" to notice.imageUrl,
                    "authorName" to notice.authorName,
                    "updatedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(ref, map)
            }
            batch.commit().await()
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
