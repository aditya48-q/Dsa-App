package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ChapterProgressDoc
import com.example.model.ConceptualStatus
import com.example.model.JourneyProfileDoc
import com.example.model.LearningSessionDoc
import com.example.model.PracticeProgressDoc
import com.example.model.PracticeStatus
import com.example.model.SessionCompletionStatus
import com.example.model.TopicProgressDoc
import com.example.model.UserProgressBundle
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

private val Context.demoProgressStore: DataStore<Preferences> by preferencesDataStore(
    name = "dsaverse_local_demo_progress"
)

/**
 * Persistent local storage for Demo Mode using Jetpack DataStore.
 * Completely isolated from Firestore so no unauthenticated cloud queries ever occur.
 */
class LocalDemoProgressRepository(private val context: Context) : ProgressRepository {

    override val isCloudSynced: Boolean = false

    private val bundleKey = stringPreferencesKey("demo_bundle_json_v1")
    private val demoUid = "local_demo_user"

    override fun observeProgress(): Flow<UserProgressBundle> =
        context.demoProgressStore.data.map { prefs ->
            val raw = prefs[bundleKey]
            if (raw.isNullOrBlank()) defaultBundle() else decodeBundle(raw)
        }

    override suspend fun ensureInitialized(displayName: String): Result<Unit> = runCatching {
        updateBundle { bundle ->
            if (bundle.profile.userId.isBlank()) {
                val firstChapter = DsaCurriculumCatalog.chapters.first()
                bundle.copy(
                    profile = bundle.profile.copy(
                        userId = demoUid,
                        displayName = displayName.ifBlank { "Local Learner" }.take(80),
                        currentPhase = firstChapter.phase.number.toLong(),
                        currentChapterId = firstChapter.id,
                        currentTopicId = firstChapter.lessons.first().id,
                    )
                )
            } else {
                bundle
            }
        }
    }

    override suspend fun recordLessonOpened(
        chapterId: String,
        lessonId: String,
        sectionIndex: Int,
    ): Result<String> = runCatching {
        val chapter = DsaCurriculumCatalog.getChapter(chapterId)
            ?: error("Unknown chapter: $chapterId")
        val lesson = DsaCurriculumCatalog.getLesson(lessonId)
            ?: error("Unknown lesson: $lessonId")
        val clamped = sectionIndex.coerceIn(0, (lesson.sections.size - 1).coerceAtLeast(0)).toLong()
        val dayKey = ProgressCalculator.todayDayKey()
        val sessionId = "demo_sess_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val nowTs = Timestamp(Date())

        updateBundle { bundle ->
            val oldTopic = bundle.topics[lessonId]
            val nextStatus = if (oldTopic == null || oldTopic.statusEnum() == ConceptualStatus.NOT_STARTED) {
                ConceptualStatus.IN_PROGRESS
            } else {
                oldTopic.statusEnum()
            }
            val newTopic = (oldTopic ?: TopicProgressDoc(
                id = lessonId,
                userId = demoUid,
                chapterId = chapterId,
                lessonId = lessonId,
            )).copy(
                status = nextStatus.name,
                lastSectionIndex = clamped,
                studied = true,
                updatedAt = nowTs,
            )

            val oldCh = bundle.chapters[chapterId]
            val newCh = (oldCh ?: ChapterProgressDoc(
                id = chapterId,
                userId = demoUid,
                chapterId = chapterId,
                status = ConceptualStatus.IN_PROGRESS.name,
            )).let { ch ->
                if (ch.statusEnum() == ConceptualStatus.NOT_STARTED) {
                    ch.copy(status = ConceptualStatus.IN_PROGRESS.name, updatedAt = nowTs)
                } else {
                    ch
                }
            }

            val sessionStatus = when (nextStatus) {
                ConceptualStatus.COMPLETED -> SessionCompletionStatus.COMPLETED
                ConceptualStatus.NEEDS_REVISION -> SessionCompletionStatus.NEEDS_REVISION
                else -> SessionCompletionStatus.IN_PROGRESS
            }
            val newSession = LearningSessionDoc(
                id = sessionId,
                userId = demoUid,
                chapterId = chapterId,
                chapterTitle = chapter.title,
                lessonId = lessonId,
                lessonTitle = lesson.title,
                startedAtMs = System.currentTimeMillis(),
                durationSec = 0L,
                dayKey = dayKey,
                completionStatus = sessionStatus.name,
                problemsSolvedDelta = 0L,
                lastActiveAt = nowTs,
                createdAt = nowTs,
            )

            val streak = updateStreak(bundle.profile.lastActiveDayKey, dayKey, bundle.profile.currentStreakDays)
            val newProfile = bundle.profile.copy(
                userId = demoUid,
                currentPhase = chapter.phase.number.toLong(),
                currentChapterId = chapterId,
                currentTopicId = lessonId,
                lastLessonId = lessonId,
                lastLessonTitle = lesson.title,
                lastChapterTitle = chapter.title,
                lastSectionIndex = clamped,
                currentStreakDays = streak,
                longestStreakDays = maxOf(bundle.profile.longestStreakDays, streak),
                lastActiveDayKey = dayKey,
                lastActiveAt = nowTs,
                updatedAt = nowTs,
            )

            bundle.copy(
                profile = newProfile,
                chapters = bundle.chapters + (chapterId to newCh),
                topics = bundle.topics + (lessonId to newTopic),
                sessions = (listOf(newSession) + bundle.sessions).take(80),
            )
        }
        sessionId
    }

    override suspend fun updateLessonSection(
        chapterId: String,
        lessonId: String,
        sectionIndex: Int,
    ): Result<Unit> = runCatching {
        val clamped = sectionIndex.coerceIn(0, 20).toLong()
        updateBundle { bundle ->
            val oldTopic = bundle.topics[lessonId]
            val topics = if (oldTopic != null) {
                bundle.topics + (lessonId to oldTopic.copy(lastSectionIndex = clamped))
            } else {
                bundle.topics
            }
            bundle.copy(
                profile = bundle.profile.copy(lastSectionIndex = clamped, lastActiveAt = Timestamp(Date())),
                topics = topics,
            )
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
    ): Result<Unit> = runCatching {
        val safeDelta = durationDeltaSec.coerceIn(0L, 86_400L)
        val safeTotal = totalSessionSec.coerceIn(0L, 86_400L)
        val nowTs = Timestamp(Date())
        updateBundle { bundle ->
            val updatedSessions = bundle.sessions.map { s ->
                if (s.id == sessionId) {
                    s.copy(
                        durationSec = safeTotal,
                        completionStatus = completionStatus.name,
                        problemsSolvedDelta = problemsSolvedDelta.toLong(),
                        lastActiveAt = nowTs,
                    )
                } else {
                    s
                }
            }
            val oldTopic = bundle.topics[lessonId]
            val updatedTopics = if (oldTopic != null && safeDelta > 0L) {
                bundle.topics + (lessonId to oldTopic.copy(timeSpentSec = oldTopic.timeSpentSec + safeDelta, updatedAt = nowTs))
            } else {
                bundle.topics
            }
            bundle.copy(
                profile = bundle.profile.copy(
                    totalLearningTimeSec = bundle.profile.totalLearningTimeSec + safeDelta,
                    lastActiveAt = nowTs,
                    updatedAt = nowTs,
                ),
                topics = updatedTopics,
                sessions = updatedSessions,
            )
        }
    }

    override suspend fun updateTopicStatus(
        chapterId: String,
        lessonId: String,
        status: ConceptualStatus,
    ): Result<Unit> = runCatching {
        val chapter = DsaCurriculumCatalog.getChapter(chapterId) ?: error("Unknown chapter")
        val lesson = DsaCurriculumCatalog.getLesson(lessonId) ?: error("Unknown lesson")
        val nowTs = Timestamp(Date())
        val dayKey = ProgressCalculator.todayDayKey()
        updateBundle { bundle ->
            val oldTopic = bundle.topics[lessonId]
            val updatedTopic = (oldTopic ?: TopicProgressDoc(
                id = lessonId,
                userId = demoUid,
                chapterId = chapterId,
                lessonId = lessonId,
            )).copy(
                status = status.name,
                studied = (status != ConceptualStatus.NOT_STARTED) || (oldTopic?.studied == true),
                updatedAt = nowTs,
            )

            val oldCh = bundle.chapters[chapterId]
            val updatedCh = if (oldCh == null) {
                ChapterProgressDoc(
                    id = chapterId,
                    userId = demoUid,
                    chapterId = chapterId,
                    status = if (status == ConceptualStatus.NEEDS_REVISION) ConceptualStatus.NEEDS_REVISION.name else ConceptualStatus.IN_PROGRESS.name,
                    updatedAt = nowTs,
                )
            } else if (!oldCh.manualOverride && status != ConceptualStatus.COMPLETED) {
                oldCh.copy(
                    status = if (status == ConceptualStatus.NEEDS_REVISION) ConceptualStatus.NEEDS_REVISION.name else ConceptualStatus.IN_PROGRESS.name,
                    completionConfirmed = false,
                    updatedAt = nowTs,
                )
            } else {
                oldCh
            }

            val updatedProfile = if (status == ConceptualStatus.COMPLETED) {
                val streak = updateStreak(bundle.profile.lastActiveDayKey, dayKey, bundle.profile.currentStreakDays)
                bundle.profile.copy(
                    currentPhase = chapter.phase.number.toLong(),
                    currentChapterId = chapterId,
                    currentTopicId = lessonId,
                    lastCompletedLessonId = lessonId,
                    lastLessonId = lessonId,
                    lastLessonTitle = lesson.title,
                    lastChapterTitle = chapter.title,
                    currentStreakDays = streak,
                    longestStreakDays = maxOf(bundle.profile.longestStreakDays, streak),
                    lastActiveDayKey = dayKey,
                    lastActiveAt = nowTs,
                    updatedAt = nowTs,
                )
            } else {
                bundle.profile
            }

            bundle.copy(
                profile = updatedProfile,
                chapters = bundle.chapters + (chapterId to updatedCh),
                topics = bundle.topics + (lessonId to updatedTopic),
            )
        }
    }

    override suspend fun resetTopicProgress(chapterId: String, lessonId: String): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        updateBundle { bundle ->
            val oldTopic = bundle.topics[lessonId]
            val topics = if (oldTopic != null) {
                bundle.topics + (lessonId to oldTopic.copy(
                    status = ConceptualStatus.NOT_STARTED.name,
                    lastSectionIndex = 0L,
                    studied = false,
                    updatedAt = nowTs,
                ))
            } else {
                bundle.topics
            }
            val oldCh = bundle.chapters[chapterId]
            val chapters = if (oldCh != null && !oldCh.manualOverride) {
                bundle.chapters + (chapterId to oldCh.copy(
                    completionConfirmed = false,
                    status = ConceptualStatus.IN_PROGRESS.name,
                    updatedAt = nowTs,
                ))
            } else {
                bundle.chapters
            }
            bundle.copy(chapters = chapters, topics = topics)
        }
    }

    override suspend fun confirmChapterCompletion(chapterId: String): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        updateBundle { bundle ->
            val oldCh = bundle.chapters[chapterId] ?: ChapterProgressDoc(
                id = chapterId,
                userId = demoUid,
                chapterId = chapterId,
            )
            val updatedCh = oldCh.copy(
                status = ConceptualStatus.COMPLETED.name,
                completionConfirmed = true,
                manualOverride = false,
                updatedAt = nowTs,
            )
            val nextCh = DsaCurriculumCatalog.getNextChapter(chapterId)
            val updatedProfile = if (nextCh != null) {
                bundle.profile.copy(
                    currentPhase = nextCh.phase.number.toLong(),
                    currentChapterId = nextCh.id,
                    currentTopicId = nextCh.lessons.first().id,
                    lastActiveAt = nowTs,
                    updatedAt = nowTs,
                )
            } else {
                bundle.profile
            }
            bundle.copy(
                profile = updatedProfile,
                chapters = bundle.chapters + (chapterId to updatedCh),
            )
        }
    }

    override suspend fun overrideChapterStatus(
        chapterId: String,
        status: ConceptualStatus,
        manualOverride: Boolean,
    ): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        updateBundle { bundle ->
            val oldCh = bundle.chapters[chapterId] ?: ChapterProgressDoc(
                id = chapterId,
                userId = demoUid,
                chapterId = chapterId,
            )
            val updatedCh = oldCh.copy(
                status = status.name,
                manualOverride = manualOverride,
                completionConfirmed = status == ConceptualStatus.COMPLETED,
                updatedAt = nowTs,
            )
            bundle.copy(chapters = bundle.chapters + (chapterId to updatedCh))
        }
    }

    override suspend fun recordChapterAssessment(
        chapterId: String,
        scorePercent: Int,
        passed: Boolean,
    ): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        val clamped = scorePercent.coerceIn(0, 100).toLong()
        updateBundle { bundle ->
            val oldCh = bundle.chapters[chapterId] ?: ChapterProgressDoc(
                id = chapterId,
                userId = demoUid,
                chapterId = chapterId,
                status = ConceptualStatus.IN_PROGRESS.name,
            )
            val updatedCh = oldCh.copy(
                assessmentPassed = oldCh.assessmentPassed || passed,
                assessmentBestScore = maxOf(oldCh.assessmentBestScore, clamped),
                updatedAt = nowTs,
            )
            bundle.copy(chapters = bundle.chapters + (chapterId to updatedCh))
        }
    }

    override suspend fun setAssessmentsEnabled(enabled: Boolean): Result<Unit> = runCatching {
        updateBundle { bundle ->
            bundle.copy(profile = bundle.profile.copy(assessmentsEnabled = enabled))
        }
    }

    override suspend fun updatePracticeStatus(
        problemId: String,
        chapterId: String,
        status: PracticeStatus,
        notes: String?,
    ): Result<Unit> = runCatching {
        val nowTs = Timestamp(Date())
        updateBundle { bundle ->
            val old = bundle.practice[problemId]
            val updated = PracticeProgressDoc(
                id = problemId,
                userId = demoUid,
                problemId = problemId,
                chapterId = chapterId,
                status = status.name,
                notes = (notes ?: old?.notes.orEmpty()).take(500),
                updatedAt = nowTs,
            )
            bundle.copy(practice = bundle.practice + (problemId to updated))
        }
    }

    private suspend fun updateBundle(transform: (UserProgressBundle) -> UserProgressBundle) {
        context.demoProgressStore.edit { prefs ->
            val current = prefs[bundleKey]?.let(::decodeBundle) ?: defaultBundle()
            val updated = transform(current)
            prefs[bundleKey] = encodeBundle(updated)
        }
    }

    private fun updateStreak(prevDay: String, today: String, prevStreak: Long): Long {
        if (prevDay == today) return maxOf(1L, prevStreak)
        val yesterday = ProgressCalculator.todayDayKey(System.currentTimeMillis() - 86_400_000L)
        return if (prevDay == yesterday) prevStreak + 1L else 1L
    }

    private fun defaultBundle(): UserProgressBundle = UserProgressBundle(
        profile = JourneyProfileDoc(
            id = "journey",
            userId = demoUid,
            displayName = "Local Learner",
            currentPhase = 1L,
            currentChapterId = "ch_01",
            currentTopicId = "ch_01_l1",
            assessmentsEnabled = true,
        )
    )

    private fun encodeBundle(b: UserProgressBundle): String {
        val root = JSONObject()
        val p = JSONObject().apply {
            put("userId", b.profile.userId)
            put("displayName", b.profile.displayName)
            put("currentPhase", b.profile.currentPhase)
            put("currentChapterId", b.profile.currentChapterId)
            put("currentTopicId", b.profile.currentTopicId)
            put("lastLessonId", b.profile.lastLessonId)
            put("lastLessonTitle", b.profile.lastLessonTitle)
            put("lastChapterTitle", b.profile.lastChapterTitle)
            put("lastSectionIndex", b.profile.lastSectionIndex)
            put("lastCompletedLessonId", b.profile.lastCompletedLessonId)
            put("assessmentsEnabled", b.profile.assessmentsEnabled)
            put("totalLearningTimeSec", b.profile.totalLearningTimeSec)
            put("currentStreakDays", b.profile.currentStreakDays)
            put("longestStreakDays", b.profile.longestStreakDays)
            put("lastActiveDayKey", b.profile.lastActiveDayKey)
        }
        root.put("profile", p)

        val chArr = JSONArray()
        b.chapters.values.forEach { c ->
            chArr.put(JSONObject().apply {
                put("chapterId", c.chapterId)
                put("status", c.status)
                put("manualOverride", c.manualOverride)
                put("completionConfirmed", c.completionConfirmed)
                put("assessmentPassed", c.assessmentPassed)
                put("assessmentBestScore", c.assessmentBestScore)
            })
        }
        root.put("chapters", chArr)

        val tArr = JSONArray()
        b.topics.values.forEach { t ->
            tArr.put(JSONObject().apply {
                put("chapterId", t.chapterId)
                put("lessonId", t.lessonId)
                put("status", t.status)
                put("lastSectionIndex", t.lastSectionIndex)
                put("timeSpentSec", t.timeSpentSec)
                put("studied", t.studied)
            })
        }
        root.put("topics", tArr)

        val prArr = JSONArray()
        b.practice.values.forEach { pr ->
            prArr.put(JSONObject().apply {
                put("problemId", pr.problemId)
                put("chapterId", pr.chapterId)
                put("status", pr.status)
                put("notes", pr.notes)
            })
        }
        root.put("practice", prArr)

        val sArr = JSONArray()
        b.sessions.forEach { s ->
            sArr.put(JSONObject().apply {
                put("id", s.id)
                put("chapterId", s.chapterId)
                put("chapterTitle", s.chapterTitle)
                put("lessonId", s.lessonId)
                put("lessonTitle", s.lessonTitle)
                put("startedAtMs", s.startedAtMs)
                put("durationSec", s.durationSec)
                put("dayKey", s.dayKey)
                put("completionStatus", s.completionStatus)
                put("problemsSolvedDelta", s.problemsSolvedDelta)
            })
        }
        root.put("sessions", sArr)
        return root.toString()
    }

    private fun decodeBundle(raw: String): UserProgressBundle = try {
        val root = JSONObject(raw)
        val p = root.optJSONObject("profile")
        val profile = if (p != null) {
            JourneyProfileDoc(
                id = "journey",
                userId = p.optString("userId", demoUid),
                displayName = p.optString("displayName", "Local Learner"),
                currentPhase = p.optLong("currentPhase", 1L),
                currentChapterId = p.optString("currentChapterId", "ch_01"),
                currentTopicId = p.optString("currentTopicId", "ch_01_l1"),
                lastLessonId = p.optString("lastLessonId", ""),
                lastLessonTitle = p.optString("lastLessonTitle", ""),
                lastChapterTitle = p.optString("lastChapterTitle", ""),
                lastSectionIndex = p.optLong("lastSectionIndex", 0L),
                lastCompletedLessonId = p.optString("lastCompletedLessonId", ""),
                assessmentsEnabled = p.optBoolean("assessmentsEnabled", true),
                totalLearningTimeSec = p.optLong("totalLearningTimeSec", 0L),
                currentStreakDays = p.optLong("currentStreakDays", 0L),
                longestStreakDays = p.optLong("longestStreakDays", 0L),
                lastActiveDayKey = p.optString("lastActiveDayKey", ""),
            )
        } else {
            defaultBundle().profile
        }

        val chapters = mutableMapOf<String, ChapterProgressDoc>()
        val chArr = root.optJSONArray("chapters") ?: JSONArray()
        for (i in 0 until chArr.length()) {
            val o = chArr.getJSONObject(i)
            val cid = o.getString("chapterId")
            chapters[cid] = ChapterProgressDoc(
                id = cid,
                userId = demoUid,
                chapterId = cid,
                status = o.optString("status", ConceptualStatus.NOT_STARTED.name),
                manualOverride = o.optBoolean("manualOverride", false),
                completionConfirmed = o.optBoolean("completionConfirmed", false),
                assessmentPassed = o.optBoolean("assessmentPassed", false),
                assessmentBestScore = o.optLong("assessmentBestScore", 0L),
            )
        }

        val topics = mutableMapOf<String, TopicProgressDoc>()
        val tArr = root.optJSONArray("topics") ?: JSONArray()
        for (i in 0 until tArr.length()) {
            val o = tArr.getJSONObject(i)
            val lid = o.getString("lessonId")
            topics[lid] = TopicProgressDoc(
                id = lid,
                userId = demoUid,
                chapterId = o.optString("chapterId", "ch_01"),
                lessonId = lid,
                status = o.optString("status", ConceptualStatus.NOT_STARTED.name),
                lastSectionIndex = o.optLong("lastSectionIndex", 0L),
                timeSpentSec = o.optLong("timeSpentSec", 0L),
                studied = o.optBoolean("studied", false),
            )
        }

        val practice = mutableMapOf<String, PracticeProgressDoc>()
        val prArr = root.optJSONArray("practice") ?: JSONArray()
        for (i in 0 until prArr.length()) {
            val o = prArr.getJSONObject(i)
            val pid = o.getString("problemId")
            practice[pid] = PracticeProgressDoc(
                id = pid,
                userId = demoUid,
                problemId = pid,
                chapterId = o.optString("chapterId", "ch_01"),
                status = o.optString("status", PracticeStatus.NOT_ATTEMPTED.name),
                notes = o.optString("notes", ""),
            )
        }

        val sessions = mutableListOf<LearningSessionDoc>()
        val sArr = root.optJSONArray("sessions") ?: JSONArray()
        for (i in 0 until sArr.length()) {
            val o = sArr.getJSONObject(i)
            sessions += LearningSessionDoc(
                id = o.optString("id", "demo_$i"),
                userId = demoUid,
                chapterId = o.optString("chapterId", "ch_01"),
                chapterTitle = o.optString("chapterTitle", ""),
                lessonId = o.optString("lessonId", ""),
                lessonTitle = o.optString("lessonTitle", ""),
                startedAtMs = o.optLong("startedAtMs", 0L),
                durationSec = o.optLong("durationSec", 0L),
                dayKey = o.optString("dayKey", ""),
                completionStatus = o.optString("completionStatus", SessionCompletionStatus.IN_PROGRESS.name),
                problemsSolvedDelta = o.optLong("problemsSolvedDelta", 0L),
            )
        }

        UserProgressBundle(
            profile = profile,
            chapters = chapters,
            topics = topics,
            practice = practice,
            sessions = sessions,
        )
    } catch (_: Exception) {
        defaultBundle()
    }
}
