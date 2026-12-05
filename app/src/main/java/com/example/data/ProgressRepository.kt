package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ChapterProgressDoc
import com.example.model.ConceptualStatus
import com.example.model.JourneyProfileDoc
import com.example.model.LearningSessionDoc
import com.example.model.PracticeProgressDoc
import com.example.model.PracticeStatus
import com.example.model.SessionCompletionStatus
import com.example.model.TopicProgressDoc
import com.example.model.UserProgressBundle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

interface ProgressRepository {
    val isCloudSynced: Boolean
    fun observeProgress(): Flow<UserProgressBundle>
    suspend fun ensureInitialized(displayName: String): Result<Unit>
    suspend fun recordLessonOpened(chapterId: String, lessonId: String, sectionIndex: Int): Result<String>
    suspend fun updateLessonSection(chapterId: String, lessonId: String, sectionIndex: Int): Result<Unit>
    suspend fun flushLearningSession(
        sessionId: String,
        chapterId: String,
        lessonId: String,
        durationDeltaSec: Long,
        totalSessionSec: Long,
        completionStatus: SessionCompletionStatus,
        problemsSolvedDelta: Int,
    ): Result<Unit>
    suspend fun updateTopicStatus(chapterId: String, lessonId: String, status: ConceptualStatus): Result<Unit>
    suspend fun resetTopicProgress(chapterId: String, lessonId: String): Result<Unit>
    suspend fun confirmChapterCompletion(chapterId: String): Result<Unit>
    suspend fun overrideChapterStatus(chapterId: String, status: ConceptualStatus, manualOverride: Boolean): Result<Unit>
    suspend fun recordChapterAssessment(chapterId: String, scorePercent: Int, passed: Boolean): Result<Unit>
    suspend fun setAssessmentsEnabled(enabled: Boolean): Result<Unit>
    suspend fun updatePracticeStatus(problemId: String, chapterId: String, status: PracticeStatus, notes: String? = null): Result<Unit>
}

class FirestoreProgressRepository(
    private val db: FirebaseFirestore,
    private val userId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) : ProgressRepository {

    constructor(context: Context, userId: String) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        userId = userId,
    )

    override val isCloudSynced: Boolean = true

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == userId) { "Signed-in user changed; refusing cross-user Firestore operation." }
        return uid
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    override fun observeProgress(): Flow<UserProgressBundle> = flow {
        val uid = requireUserId()
        val root = userRoot(uid)
        val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

        val profileFlow = root.collection("profile").document("journey")
            .snapshots()
            .map { snap ->
                snap.toObject(JourneyProfileDoc::class.java, est) ?: JourneyProfileDoc(userId = uid)
            }
            .wrapFirestoreErrors(uid, OperationType.GET, "users/$uid/profile/journey")

        val chaptersFlow = root.collection("chapter_progress")
            .snapshots()
            .map { qs -> qs.toObjects(ChapterProgressDoc::class.java, est).associateBy { it.chapterId } }
            .wrapFirestoreErrors(uid, OperationType.LIST, "users/$uid/chapter_progress")

        val topicsFlow = root.collection("topic_progress")
            .snapshots()
            .map { qs -> qs.toObjects(TopicProgressDoc::class.java, est).associateBy { it.lessonId } }
            .wrapFirestoreErrors(uid, OperationType.LIST, "users/$uid/topic_progress")

        val practiceFlow = root.collection("practice_progress")
            .snapshots()
            .map { qs -> qs.toObjects(PracticeProgressDoc::class.java, est).associateBy { it.problemId } }
            .wrapFirestoreErrors(uid, OperationType.LIST, "users/$uid/practice_progress")

        val sessionsFlow = root.collection("learning_sessions")
            .orderBy("startedAtMs", Query.Direction.DESCENDING)
            .limit(80)
            .snapshots()
            .map { qs -> qs.toObjects(LearningSessionDoc::class.java, est) }
            .wrapFirestoreErrors(uid, OperationType.LIST, "users/$uid/learning_sessions")

        emitAll(
            combine(profileFlow, chaptersFlow, topicsFlow, practiceFlow, sessionsFlow) {
                profile, chapters, topics, practice, sessions ->
                UserProgressBundle(
                    profile = profile,
                    chapters = chapters,
                    topics = topics,
                    practice = practice,
                    sessions = sessions,
                )
            }
        )
    }

    private fun <T> Flow<T>.wrapFirestoreErrors(
        uid: String,
        op: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    override suspend fun ensureInitialized(displayName: String): Result<Unit> {
        val safeName = displayName.trim().take(80)
        var path = "users/$userId/profile/journey"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("profile").document("journey")
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val firstChapter = DsaCurriculumCatalog.chapters.first()
                val firstLesson = firstChapter.lessons.first()
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "currentPhase" to firstChapter.phase.number.toLong(),
                        "currentChapterId" to firstChapter.id,
                        "currentTopicId" to firstLesson.id,
                        "lastLessonId" to "",
                        "lastLessonTitle" to "",
                        "lastChapterTitle" to "",
                        "lastSectionIndex" to 0L,
                        "lastCompletedLessonId" to "",
                        "assessmentsEnabled" to true,
                        "totalLearningTimeSec" to 0L,
                        "currentStreakDays" to 0L,
                        "longestStreakDays" to 0L,
                        "lastActiveDayKey" to "",
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordLessonOpened(
        chapterId: String,
        lessonId: String,
        sectionIndex: Int,
    ): Result<String> {
        var path = "users/$userId/learning_sessions"
        return try {
            val uid = requireUserId()
            val chapter = DsaCurriculumCatalog.getChapter(chapterId)
                ?: throw IllegalArgumentException("Unknown chapter: $chapterId")
            val lesson = DsaCurriculumCatalog.getLesson(lessonId)
                ?: throw IllegalArgumentException("Unknown lesson: $lessonId")
            val clampedSection = sectionIndex.coerceIn(0, (lesson.sections.size - 1).coerceAtLeast(0)).toLong()
            val dayKey = ProgressCalculator.todayDayKey()
            val root = userRoot(uid)

            // 1. Update topic progress (DO NOT auto-mark COMPLETED merely because opened!)
            val topicRef = root.collection("topic_progress").document(lessonId)
            path = topicRef.path
            val topicSnap = topicRef.get().await()
            val existingTopicStatus = if (topicSnap.exists()) {
                ConceptualStatus.safeParse(topicSnap.getString("status"))
            } else {
                ConceptualStatus.NOT_STARTED
            }
            val nextTopicStatus = if (existingTopicStatus == ConceptualStatus.NOT_STARTED) {
                ConceptualStatus.IN_PROGRESS
            } else {
                existingTopicStatus
            }
            if (!topicSnap.exists()) {
                topicRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "lessonId" to lessonId,
                        "status" to nextTopicStatus.name,
                        "lastSectionIndex" to clampedSection,
                        "timeSpentSec" to 0L,
                        "studied" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                topicRef.update(
                    mapOf(
                        "status" to nextTopicStatus.name,
                        "lastSectionIndex" to clampedSection,
                        "studied" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // 2. Ensure chapter doc exists and moves NOT_STARTED -> IN_PROGRESS
            val chRef = root.collection("chapter_progress").document(chapterId)
            path = chRef.path
            val chSnap = chRef.get().await()
            if (!chSnap.exists()) {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "status" to ConceptualStatus.IN_PROGRESS.name,
                        "manualOverride" to false,
                        "completionConfirmed" to false,
                        "assessmentPassed" to false,
                        "assessmentBestScore" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else if (ConceptualStatus.safeParse(chSnap.getString("status")) == ConceptualStatus.NOT_STARTED) {
                chRef.update(
                    mapOf(
                        "status" to ConceptualStatus.IN_PROGRESS.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // 3. Create automatic learning session record
            val sessionId = "sess_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val sessionRef = root.collection("learning_sessions").document(sessionId)
            path = sessionRef.path
            val sessionStatus = when (nextTopicStatus) {
                ConceptualStatus.COMPLETED -> SessionCompletionStatus.COMPLETED
                ConceptualStatus.NEEDS_REVISION -> SessionCompletionStatus.NEEDS_REVISION
                else -> SessionCompletionStatus.IN_PROGRESS
            }
            sessionRef.set(
                mapOf(
                    "userId" to uid,
                    "chapterId" to chapterId,
                    "chapterTitle" to chapter.title.take(120),
                    "lessonId" to lessonId,
                    "lessonTitle" to lesson.title.take(120),
                    "startedAtMs" to System.currentTimeMillis(),
                    "durationSec" to 0L,
                    "dayKey" to dayKey,
                    "completionStatus" to sessionStatus.name,
                    "problemsSolvedDelta" to 0L,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 4. Update journey cursor for Smart Resume
            val journeyRef = root.collection("profile").document("journey")
            path = journeyRef.path
            val jSnap = journeyRef.get().await()
            val prevDay = jSnap.getString("lastActiveDayKey").orEmpty()
            val prevStreak = (jSnap.getLong("currentStreakDays") ?: 0L)
            val prevLongest = (jSnap.getLong("longestStreakDays") ?: 0L)
            val newStreak = computeUpdatedStreak(prevDay, dayKey, prevStreak)
            val newLongest = maxOf(prevLongest, newStreak)

            if (jSnap.exists()) {
                journeyRef.update(
                    mapOf(
                        "currentPhase" to chapter.phase.number.toLong(),
                        "currentChapterId" to chapterId,
                        "currentTopicId" to lessonId,
                        "lastLessonId" to lessonId,
                        "lastLessonTitle" to lesson.title.take(120),
                        "lastChapterTitle" to chapter.title.take(120),
                        "lastSectionIndex" to clampedSection,
                        "currentStreakDays" to newStreak,
                        "longestStreakDays" to newLongest,
                        "lastActiveDayKey" to dayKey,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ensureInitialized(auth.currentUser?.displayName.orEmpty())
            }

            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateLessonSection(
        chapterId: String,
        lessonId: String,
        sectionIndex: Int,
    ): Result<Unit> {
        var path = "users/$userId/topic_progress/$lessonId"
        return try {
            val uid = requireUserId()
            val clamped = sectionIndex.coerceIn(0, 20).toLong()
            val root = userRoot(uid)
            val topicRef = root.collection("topic_progress").document(lessonId)
            path = topicRef.path
            if (topicRef.get().await().exists()) {
                topicRef.update(
                    mapOf(
                        "lastSectionIndex" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val journeyRef = root.collection("profile").document("journey")
            path = journeyRef.path
            if (journeyRef.get().await().exists()) {
                journeyRef.update(
                    mapOf(
                        "lastSectionIndex" to clamped,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun flushLearningSession(
        sessionId: String,
        chapterId: String,
        lessonId: String,
        durationDeltaSec: Long,
        totalSessionSec: Long,
        completionStatus: SessionCompletionStatus,
        problemsSolvedDelta: Int,
    ): Result<Unit> {
        var path = "users/$userId/learning_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            val safeDelta = durationDeltaSec.coerceIn(0L, 86_400L)
            val safeTotal = totalSessionSec.coerceIn(0L, 86_400L)
            val root = userRoot(uid)

            val sessionRef = root.collection("learning_sessions").document(sessionId)
            path = sessionRef.path
            if (sessionRef.get().await().exists()) {
                sessionRef.update(
                    mapOf(
                        "durationSec" to safeTotal,
                        "completionStatus" to completionStatus.name,
                        "problemsSolvedDelta" to problemsSolvedDelta.coerceIn(0, 500).toLong(),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            if (safeDelta > 0L) {
                val topicRef = root.collection("topic_progress").document(lessonId)
                path = topicRef.path
                if (topicRef.get().await().exists()) {
                    topicRef.update(
                        mapOf(
                            "timeSpentSec" to FieldValue.increment(safeDelta),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }

                val journeyRef = root.collection("profile").document("journey")
                path = journeyRef.path
                if (journeyRef.get().await().exists()) {
                    journeyRef.update(
                        mapOf(
                            "totalLearningTimeSec" to FieldValue.increment(safeDelta),
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateTopicStatus(
        chapterId: String,
        lessonId: String,
        status: ConceptualStatus,
    ): Result<Unit> {
        var path = "users/$userId/topic_progress/$lessonId"
        return try {
            val uid = requireUserId()
            val chapter = DsaCurriculumCatalog.getChapter(chapterId)
                ?: throw IllegalArgumentException("Unknown chapter: $chapterId")
            val lesson = DsaCurriculumCatalog.getLesson(lessonId)
                ?: throw IllegalArgumentException("Unknown lesson: $lessonId")
            val root = userRoot(uid)
            val topicRef = root.collection("topic_progress").document(lessonId)
            path = topicRef.path
            val snap = topicRef.get().await()
            val studied = status != ConceptualStatus.NOT_STARTED

            if (!snap.exists()) {
                topicRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "lessonId" to lessonId,
                        "status" to status.name,
                        "lastSectionIndex" to 0L,
                        "timeSpentSec" to 0L,
                        "studied" to studied,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                topicRef.update(
                    mapOf(
                        "status" to status.name,
                        "studied" to (studied || (snap.getBoolean("studied") == true)),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Update chapter progress if not manually overridden
            val chRef = root.collection("chapter_progress").document(chapterId)
            path = chRef.path
            val chSnap = chRef.get().await()
            if (!chSnap.exists()) {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "status" to if (status == ConceptualStatus.NEEDS_REVISION) ConceptualStatus.NEEDS_REVISION.name else ConceptualStatus.IN_PROGRESS.name,
                        "manualOverride" to false,
                        "completionConfirmed" to false,
                        "assessmentPassed" to false,
                        "assessmentBestScore" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else if (chSnap.getBoolean("manualOverride") != true && status != ConceptualStatus.COMPLETED) {
                val updatedChStatus = if (status == ConceptualStatus.NEEDS_REVISION) {
                    ConceptualStatus.NEEDS_REVISION.name
                } else {
                    ConceptualStatus.IN_PROGRESS.name
                }
                chRef.update(
                    mapOf(
                        "status" to updatedChStatus,
                        "completionConfirmed" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Update journey cursor if lesson completed
            if (status == ConceptualStatus.COMPLETED) {
                val journeyRef = root.collection("profile").document("journey")
                path = journeyRef.path
                val jSnap = journeyRef.get().await()
                if (jSnap.exists()) {
                    val dayKey = ProgressCalculator.todayDayKey()
                    val newStreak = computeUpdatedStreak(
                        jSnap.getString("lastActiveDayKey").orEmpty(),
                        dayKey,
                        jSnap.getLong("currentStreakDays") ?: 0L,
                    )
                    journeyRef.update(
                        mapOf(
                            "currentPhase" to chapter.phase.number.toLong(),
                            "currentChapterId" to chapterId,
                            "currentTopicId" to lessonId,
                            "lastCompletedLessonId" to lessonId,
                            "lastLessonId" to lessonId,
                            "lastLessonTitle" to lesson.title.take(120),
                            "lastChapterTitle" to chapter.title.take(120),
                            "currentStreakDays" to newStreak,
                            "longestStreakDays" to maxOf(jSnap.getLong("longestStreakDays") ?: 0L, newStreak),
                            "lastActiveDayKey" to dayKey,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun resetTopicProgress(chapterId: String, lessonId: String): Result<Unit> {
        var path = "users/$userId/topic_progress/$lessonId"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            val topicRef = root.collection("topic_progress").document(lessonId)
            path = topicRef.path
            if (topicRef.get().await().exists()) {
                topicRef.update(
                    mapOf(
                        "status" to ConceptualStatus.NOT_STARTED.name,
                        "lastSectionIndex" to 0L,
                        "studied" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val chRef = root.collection("chapter_progress").document(chapterId)
            path = chRef.path
            val chSnap = chRef.get().await()
            if (chSnap.exists() && chSnap.getBoolean("manualOverride") != true) {
                chRef.update(
                    mapOf(
                        "completionConfirmed" to false,
                        "status" to ConceptualStatus.IN_PROGRESS.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun confirmChapterCompletion(chapterId: String): Result<Unit> {
        var path = "users/$userId/chapter_progress/$chapterId"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            val chRef = root.collection("chapter_progress").document(chapterId)
            path = chRef.path
            val snap = chRef.get().await()
            if (!snap.exists()) {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "status" to ConceptualStatus.COMPLETED.name,
                        "manualOverride" to false,
                        "completionConfirmed" to true,
                        "assessmentPassed" to false,
                        "assessmentBestScore" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                chRef.update(
                    mapOf(
                        "status" to ConceptualStatus.COMPLETED.name,
                        "completionConfirmed" to true,
                        "manualOverride" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // Advance cursor to next chapter's first lesson if available
            val nextChapter = DsaCurriculumCatalog.getNextChapter(chapterId)
            if (nextChapter != null) {
                val nextLesson = nextChapter.lessons.first()
                val journeyRef = root.collection("profile").document("journey")
                path = journeyRef.path
                if (journeyRef.get().await().exists()) {
                    journeyRef.update(
                        mapOf(
                            "currentPhase" to nextChapter.phase.number.toLong(),
                            "currentChapterId" to nextChapter.id,
                            "currentTopicId" to nextLesson.id,
                            "lastActiveAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun overrideChapterStatus(
        chapterId: String,
        status: ConceptualStatus,
        manualOverride: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/chapter_progress/$chapterId"
        return try {
            val uid = requireUserId()
            val chRef = userRoot(uid).collection("chapter_progress").document(chapterId)
            path = chRef.path
            val snap = chRef.get().await()
            val confirmed = status == ConceptualStatus.COMPLETED
            if (!snap.exists()) {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "status" to status.name,
                        "manualOverride" to manualOverride,
                        "completionConfirmed" to confirmed,
                        "assessmentPassed" to false,
                        "assessmentBestScore" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                chRef.update(
                    mapOf(
                        "status" to status.name,
                        "manualOverride" to manualOverride,
                        "completionConfirmed" to confirmed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun recordChapterAssessment(
        chapterId: String,
        scorePercent: Int,
        passed: Boolean,
    ): Result<Unit> {
        var path = "users/$userId/chapter_progress/$chapterId"
        return try {
            val uid = requireUserId()
            val clampedScore = scorePercent.coerceIn(0, 100).toLong()
            val chRef = userRoot(uid).collection("chapter_progress").document(chapterId)
            path = chRef.path
            val snap = chRef.get().await()
            if (!snap.exists()) {
                chRef.set(
                    mapOf(
                        "userId" to uid,
                        "chapterId" to chapterId,
                        "status" to ConceptualStatus.IN_PROGRESS.name,
                        "manualOverride" to false,
                        "completionConfirmed" to false,
                        "assessmentPassed" to passed,
                        "assessmentBestScore" to clampedScore,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val prevBest = snap.getLong("assessmentBestScore") ?: 0L
                val prevPassed = snap.getBoolean("assessmentPassed") == true
                chRef.update(
                    mapOf(
                        "assessmentPassed" to (prevPassed || passed),
                        "assessmentBestScore" to maxOf(prevBest, clampedScore),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun setAssessmentsEnabled(enabled: Boolean): Result<Unit> {
        var path = "users/$userId/profile/journey"
        return try {
            val uid = requireUserId()
            val journeyRef = userRoot(uid).collection("profile").document("journey")
            path = journeyRef.path
            if (journeyRef.get().await().exists()) {
                journeyRef.update(
                    mapOf(
                        "assessmentsEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updatePracticeStatus(
        problemId: String,
        chapterId: String,
        status: PracticeStatus,
        notes: String?,
    ): Result<Unit> {
        var path = "users/$userId/practice_progress/$problemId"
        return try {
            val uid = requireUserId()
            // NOTE: Intentionally does NOT touch topic_progress or chapter_progress.
            // Coding practice progress is strictly separate from conceptual learning!
            val ref = userRoot(uid).collection("practice_progress").document(problemId)
            path = ref.path
            val snap = ref.get().await()
            val safeNotes = (notes ?: snap.getString("notes").orEmpty()).take(500)
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "problemId" to problemId,
                        "chapterId" to chapterId,
                        "status" to status.name,
                        "notes" to safeNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "status" to status.name,
                        "notes" to safeNotes,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun computeUpdatedStreak(prevDay: String, today: String, prevStreak: Long): Long {
        if (prevDay == today) return maxOf(1L, prevStreak)
        val yesterday = ProgressCalculator.todayDayKey(System.currentTimeMillis() - 86_400_000L)
        return if (prevDay == yesterday) prevStreak + 1L else 1L
    }
}
