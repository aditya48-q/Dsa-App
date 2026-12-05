package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ConceptualStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    NEEDS_REVISION("Needs Revision");

    companion object {
        fun safeParse(raw: String?): ConceptualStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

enum class PracticeStatus(val label: String) {
    NOT_ATTEMPTED("Not Attempted"),
    ATTEMPTED("Attempted"),
    SOLVED("Solved"),
    NEEDS_REVISION("Needs Revision");

    companion object {
        fun safeParse(raw: String?): PracticeStatus =
            entries.firstOrNull { it.name == raw } ?: NOT_ATTEMPTED
    }
}

enum class SessionCompletionStatus(val label: String) {
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    NEEDS_REVISION("Needs Revision");

    companion object {
        fun safeParse(raw: String?): SessionCompletionStatus =
            entries.firstOrNull { it.name == raw } ?: IN_PROGRESS
    }
}

@Keep
@IgnoreExtraProperties
data class JourneyProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val currentPhase: Long = 1L,
    val currentChapterId: String = "ch_01",
    val currentTopicId: String = "ch_01_l1",
    val lastLessonId: String = "",
    val lastLessonTitle: String = "",
    val lastChapterTitle: String = "",
    val lastSectionIndex: Long = 0L,
    val lastCompletedLessonId: String = "",
    val assessmentsEnabled: Boolean = true,
    val totalLearningTimeSec: Long = 0L,
    val currentStreakDays: Long = 0L,
    val longestStreakDays: Long = 0L,
    val lastActiveDayKey: String = "",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChapterProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val status: String = ConceptualStatus.NOT_STARTED.name,
    val manualOverride: Boolean = false,
    val completionConfirmed: Boolean = false,
    val assessmentPassed: Boolean = false,
    val assessmentBestScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): ConceptualStatus = ConceptualStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class TopicProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val lessonId: String = "",
    val status: String = ConceptualStatus.NOT_STARTED.name,
    val lastSectionIndex: Long = 0L,
    val timeSpentSec: Long = 0L,
    val studied: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): ConceptualStatus = ConceptualStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class PracticeProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val problemId: String = "",
    val chapterId: String = "",
    val status: String = PracticeStatus.NOT_ATTEMPTED.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun statusEnum(): PracticeStatus = PracticeStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class LearningSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chapterId: String = "",
    val chapterTitle: String = "",
    val lessonId: String = "",
    val lessonTitle: String = "",
    val startedAtMs: Long = 0L,
    val durationSec: Long = 0L,
    val dayKey: String = "",
    val completionStatus: String = SessionCompletionStatus.IN_PROGRESS.name,
    val problemsSolvedDelta: Long = 0L,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun statusEnum(): SessionCompletionStatus = SessionCompletionStatus.safeParse(completionStatus)
}

data class UserProgressBundle(
    val profile: JourneyProfileDoc = JourneyProfileDoc(),
    val chapters: Map<String, ChapterProgressDoc> = emptyMap(),
    val topics: Map<String, TopicProgressDoc> = emptyMap(),
    val practice: Map<String, PracticeProgressDoc> = emptyMap(),
    val sessions: List<LearningSessionDoc> = emptyList(),
)

data class ChapterSummary(
    val chapter: ChapterDef,
    val status: ConceptualStatus,
    val manualOverride: Boolean,
    val completionConfirmed: Boolean,
    val assessmentPassed: Boolean,
    val assessmentBestScore: Int,
    val lessonsStudiedCount: Int,
    val lessonsCompletedCount: Int,
    val lessonsInProgressCount: Int,
    val lessonsNeedsRevisionCount: Int,
    val totalLessonsCount: Int,
    val readyToConfirmCompletion: Boolean,
    val practiceSolvedCount: Int,
    val practiceAttemptedCount: Int,
    val practiceTotalCount: Int,
    val timeSpentSec: Long,
) {
    val conceptualProgressFraction: Float
        get() = if (totalLessonsCount == 0) 0f else lessonsCompletedCount.toFloat() / totalLessonsCount

    val practiceProgressFraction: Float
        get() = if (practiceTotalCount == 0) 0f else practiceSolvedCount.toFloat() / practiceTotalCount
}

data class DailyActivityPoint(
    val dayKey: String,
    val shortLabel: String,
    val studyMinutes: Int,
    val sessionsCount: Int,
    val problemsSolved: Int,
)

data class OverallJourneySnapshot(
    val totalChapters: Int,
    val chaptersCompleted: Int,
    val chaptersInProgress: Int,
    val chaptersNeedsRevision: Int,
    val chaptersNotStarted: Int,
    val totalTopics: Int,
    val topicsCompleted: Int,
    val topicsStudied: Int,
    val topicsNeedsRevision: Int,
    val topicsRemaining: Int,
    val overallLearningPercent: Int,
    val totalPracticeProblems: Int,
    val practiceSolved: Int,
    val practiceAttempted: Int,
    val practiceNeedsRevision: Int,
    val practicePercent: Int,
    val currentPhase: LearningPhase,
    val currentChapter: ChapterDef,
    val currentTopic: LessonDef,
    val nextChapter: ChapterDef?,
    val nextRecommendedLesson: LessonDef,
    val resumeLesson: LessonDef,
    val resumeChapter: ChapterDef,
    val resumeSectionIndex: Int,
    val hasPriorSession: Boolean,
    val lastSessionSummary: LearningSessionDoc?,
    val totalStudyTimeSec: Long,
    val weeklyStudyTimeSec: Long,
    val monthlyStudyTimeSec: Long,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val consistencyPercent: Int,
    val assessmentsEnabled: Boolean,
    val chapterSummaries: List<ChapterSummary>,
    val revisionBacklogTopics: List<Pair<ChapterDef, LessonDef>>,
    val weeklyActivity: List<DailyActivityPoint>,
)

data class AiRecommendationItem(
    val category: String,
    val title: String,
    val message: String,
    val actionLabel: String,
    val targetChapterId: String?,
    val targetLessonId: String?,
)

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Loading : AiCoachUiState
    data class Success(
        val headline: String,
        val recommendations: List<AiRecommendationItem>,
        val generatedAtMs: Long,
    ) : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

sealed interface ProgressUiState {
    data object Loading : ProgressUiState
    data class Ready(
        val bundle: UserProgressBundle,
        val snapshot: OverallJourneySnapshot,
    ) : ProgressUiState
    data class Error(val message: String) : ProgressUiState
}
