package com.example.data

import com.example.model.ChapterSummary
import com.example.model.ConceptualStatus
import com.example.model.DailyActivityPoint
import com.example.model.LearningPhase
import com.example.model.OverallJourneySnapshot
import com.example.model.PracticeStatus
import com.example.model.UserProgressBundle
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ProgressCalculator {

    private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val shortDayFormat = SimpleDateFormat("EEE", Locale.US)

    fun todayDayKey(nowMs: Long = System.currentTimeMillis()): String =
        dayKeyFormat.format(Date(nowMs))

    fun compute(bundle: UserProgressBundle, nowMs: Long = System.currentTimeMillis()): OverallJourneySnapshot {
        val assessmentsEnabled = bundle.profile.assessmentsEnabled
        val chapters = DsaCurriculumCatalog.chapters

        val chapterSummaries = chapters.map { chapter ->
            val savedChapter = bundle.chapters[chapter.id]
            val lessonDocs = chapter.lessons.map { lesson -> bundle.topics[lesson.id] }

            val studiedCount = lessonDocs.count { doc ->
                doc != null && (doc.studied || doc.statusEnum() != ConceptualStatus.NOT_STARTED)
            }
            val completedCount = lessonDocs.count { it?.statusEnum() == ConceptualStatus.COMPLETED }
            val inProgressCount = lessonDocs.count { it?.statusEnum() == ConceptualStatus.IN_PROGRESS }
            val revisionCount = lessonDocs.count { it?.statusEnum() == ConceptualStatus.NEEDS_REVISION }
            val totalLessons = chapter.lessons.size
            val timeSpentSec = lessonDocs.sumOf { it?.timeSpentSec ?: 0L }

            val assessmentPassed = savedChapter?.assessmentPassed == true
            val assessmentBestScore = (savedChapter?.assessmentBestScore ?: 0L).toInt().coerceIn(0, 100)
            val completionConfirmed = savedChapter?.completionConfirmed == true
            val manualOverride = savedChapter?.manualOverride == true

            val allLessonsCompleted = totalLessons > 0 && completedCount == totalLessons
            val assessmentRequirementMet = !assessmentsEnabled || assessmentPassed
            val readyToConfirm = allLessonsCompleted && assessmentRequirementMet && !completionConfirmed && !manualOverride

            // Section E completion rule:
            // Completed ONLY if all lessons completed + explicit confirmation + assessment passed (if enabled),
            // OR user explicitly overrode the chapter status manually.
            // Solving LeetCode problems NEVER auto-completes conceptual learning.
            val effectiveStatus = when {
                manualOverride && savedChapter != null -> savedChapter.statusEnum()
                allLessonsCompleted && completionConfirmed && assessmentRequirementMet -> ConceptualStatus.COMPLETED
                revisionCount > 0 || savedChapter?.statusEnum() == ConceptualStatus.NEEDS_REVISION -> ConceptualStatus.NEEDS_REVISION
                studiedCount > 0 || completedCount > 0 || inProgressCount > 0 || savedChapter?.statusEnum() == ConceptualStatus.IN_PROGRESS -> ConceptualStatus.IN_PROGRESS
                else -> ConceptualStatus.NOT_STARTED
            }

            val chapterProblems = PracticeProblemCatalog.forChapter(chapter.id)
            val practiceSolved = chapterProblems.count { bundle.practice[it.id]?.statusEnum() == PracticeStatus.SOLVED }
            val practiceAttempted = chapterProblems.count {
                val st = bundle.practice[it.id]?.statusEnum()
                st == PracticeStatus.ATTEMPTED || st == PracticeStatus.NEEDS_REVISION
            }

            ChapterSummary(
                chapter = chapter,
                status = effectiveStatus,
                manualOverride = manualOverride,
                completionConfirmed = completionConfirmed,
                assessmentPassed = assessmentPassed,
                assessmentBestScore = assessmentBestScore,
                lessonsStudiedCount = studiedCount,
                lessonsCompletedCount = completedCount,
                lessonsInProgressCount = inProgressCount,
                lessonsNeedsRevisionCount = revisionCount,
                totalLessonsCount = totalLessons,
                readyToConfirmCompletion = readyToConfirm,
                practiceSolvedCount = practiceSolved,
                practiceAttemptedCount = practiceAttempted,
                practiceTotalCount = chapterProblems.size,
                timeSpentSec = timeSpentSec,
            )
        }

        val chaptersCompleted = chapterSummaries.count { it.status == ConceptualStatus.COMPLETED }
        val chaptersInProgress = chapterSummaries.count { it.status == ConceptualStatus.IN_PROGRESS }
        val chaptersNeedsRevision = chapterSummaries.count { it.status == ConceptualStatus.NEEDS_REVISION }
        val chaptersNotStarted = chapterSummaries.count { it.status == ConceptualStatus.NOT_STARTED }

        val totalTopics = DsaCurriculumCatalog.totalLessons
        val topicsCompleted = chapterSummaries.sumOf { it.lessonsCompletedCount }
        val topicsStudied = chapterSummaries.sumOf { it.lessonsStudiedCount }
        val topicsNeedsRevision = chapterSummaries.sumOf { it.lessonsNeedsRevisionCount }
        val topicsRemaining = (totalTopics - topicsCompleted).coerceAtLeast(0)

        // Overall conceptual DSA learning progress weighted by completed lessons + confirmed chapters
        val overallLearningPercent = if (totalTopics == 0) 0 else {
            ((topicsCompleted.toDouble() / totalTopics.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

        // Separate Coding Practice Progress (Striver A2Z LeetCode Checklist)
        val totalProblems = PracticeProblemCatalog.problems.size
        val practiceSolved = PracticeProblemCatalog.problems.count {
            bundle.practice[it.id]?.statusEnum() == PracticeStatus.SOLVED
        }
        val practiceAttempted = PracticeProblemCatalog.problems.count {
            bundle.practice[it.id]?.statusEnum() == PracticeStatus.ATTEMPTED
        }
        val practiceNeedsRevision = PracticeProblemCatalog.problems.count {
            bundle.practice[it.id]?.statusEnum() == PracticeStatus.NEEDS_REVISION
        }
        val practicePercent = if (totalProblems == 0) 0 else {
            ((practiceSolved.toDouble() / totalProblems.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

        // Determine active chapter, smart resume lesson, and next recommended lesson
        val lastOpenedLesson = DsaCurriculumCatalog.getLesson(bundle.profile.lastLessonId)
        val firstUnfinishedLesson = DsaCurriculumCatalog.allLessons.firstOrNull { lesson ->
            bundle.topics[lesson.id]?.statusEnum() != ConceptualStatus.COMPLETED
        } ?: DsaCurriculumCatalog.allLessons.last()

        val resumeLesson = when {
            lastOpenedLesson != null && bundle.topics[lastOpenedLesson.id]?.statusEnum() != ConceptualStatus.COMPLETED -> lastOpenedLesson
            else -> firstUnfinishedLesson
        }
        val resumeChapter = DsaCurriculumCatalog.getChapter(resumeLesson.chapterId) ?: chapters.first()
        val resumeSectionIndex = when {
            lastOpenedLesson != null && lastOpenedLesson.id == resumeLesson.id ->
                bundle.profile.lastSectionIndex.toInt().coerceIn(0, (resumeLesson.sections.size - 1).coerceAtLeast(0))
            else -> (bundle.topics[resumeLesson.id]?.lastSectionIndex ?: 0L).toInt()
                .coerceIn(0, (resumeLesson.sections.size - 1).coerceAtLeast(0))
        }

        val currentChapterSummary = chapterSummaries.firstOrNull { it.chapter.id == resumeChapter.id }
            ?: chapterSummaries.firstOrNull { it.status == ConceptualStatus.IN_PROGRESS }
            ?: chapterSummaries.firstOrNull { it.status != ConceptualStatus.COMPLETED }
            ?: chapterSummaries.last()

        val currentChapter = currentChapterSummary.chapter
        val currentPhase = currentChapter.phase
        val nextChapter = DsaCurriculumCatalog.getNextChapter(currentChapter.id)

        val revisionBacklogTopics = chapters.flatMap { ch ->
            ch.lessons.filter { lesson ->
                bundle.topics[lesson.id]?.statusEnum() == ConceptualStatus.NEEDS_REVISION
            }.map { lesson -> ch to lesson }
        }

        val nextRecommendedLesson = revisionBacklogTopics.firstOrNull()?.second
            ?: firstUnfinishedLesson

        // Sessions & study time analytics
        val sortedSessions = bundle.sessions.sortedByDescending { it.startedAtMs }
        val lastSession = sortedSessions.firstOrNull()
        val hasPriorSession = bundle.profile.lastLessonId.isNotBlank() || lastSession != null

        val sessionTotalSec = sortedSessions.sumOf { it.durationSec }
        val totalStudyTimeSec = maxOf(bundle.profile.totalLearningTimeSec, sessionTotalSec)

        val sevenDaysAgoMs = nowMs - 7L * 24L * 60L * 60L * 1000L
        val thirtyDaysAgoMs = nowMs - 30L * 24L * 60L * 60L * 1000L
        val weeklyStudyTimeSec = sortedSessions
            .filter { it.startedAtMs >= sevenDaysAgoMs }
            .sumOf { it.durationSec }
        val monthlyStudyTimeSec = sortedSessions
            .filter { it.startedAtMs >= thirtyDaysAgoMs }
            .sumOf { it.durationSec }

        // Build 7-day rolling activity series
        val sessionsByDay = sortedSessions.groupBy { it.dayKey }
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val weeklyActivity = (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = dayKeyFormat.format(dayCal.time)
            val label = shortDayFormat.format(dayCal.time)
            val daySessions = sessionsByDay[key].orEmpty()
            DailyActivityPoint(
                dayKey = key,
                shortLabel = label,
                studyMinutes = (daySessions.sumOf { it.durationSec } / 60L).toInt(),
                sessionsCount = daySessions.size,
                problemsSolved = daySessions.sumOf { it.problemsSolvedDelta }.toInt(),
            )
        }

        // Learning streak & 30-day consistency
        val activeDayKeys = sortedSessions.map { it.dayKey }.toMutableSet().apply {
            if (bundle.profile.lastActiveDayKey.isNotBlank()) add(bundle.profile.lastActiveDayKey)
        }
        val computedStreak = computeStreak(activeDayKeys, nowMs)
        val currentStreakDays = maxOf(computedStreak, bundle.profile.currentStreakDays.toInt())
        val longestStreakDays = maxOf(currentStreakDays, bundle.profile.longestStreakDays.toInt())

        val last30DayKeys = (0 until 30).map { offset ->
            val d = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            dayKeyFormat.format(d.time)
        }.toSet()
        val activeDaysIn30 = activeDayKeys.count { it in last30DayKeys }
        val consistencyPercent = ((activeDaysIn30.toDouble() / 30.0) * 100.0).toInt().coerceIn(0, 100)

        return OverallJourneySnapshot(
            totalChapters = chapters.size,
            chaptersCompleted = chaptersCompleted,
            chaptersInProgress = chaptersInProgress,
            chaptersNeedsRevision = chaptersNeedsRevision,
            chaptersNotStarted = chaptersNotStarted,
            totalTopics = totalTopics,
            topicsCompleted = topicsCompleted,
            topicsStudied = topicsStudied,
            topicsNeedsRevision = topicsNeedsRevision,
            topicsRemaining = topicsRemaining,
            overallLearningPercent = overallLearningPercent,
            totalPracticeProblems = totalProblems,
            practiceSolved = practiceSolved,
            practiceAttempted = practiceAttempted,
            practiceNeedsRevision = practiceNeedsRevision,
            practicePercent = practicePercent,
            currentPhase = currentPhase,
            currentChapter = currentChapter,
            currentTopic = resumeLesson,
            nextChapter = nextChapter,
            nextRecommendedLesson = nextRecommendedLesson,
            resumeLesson = resumeLesson,
            resumeChapter = resumeChapter,
            resumeSectionIndex = resumeSectionIndex,
            hasPriorSession = hasPriorSession,
            lastSessionSummary = lastSession,
            totalStudyTimeSec = totalStudyTimeSec,
            weeklyStudyTimeSec = weeklyStudyTimeSec,
            monthlyStudyTimeSec = monthlyStudyTimeSec,
            currentStreakDays = currentStreakDays,
            longestStreakDays = longestStreakDays,
            consistencyPercent = consistencyPercent,
            assessmentsEnabled = assessmentsEnabled,
            chapterSummaries = chapterSummaries,
            revisionBacklogTopics = revisionBacklogTopics,
            weeklyActivity = weeklyActivity,
        )
    }

    private fun computeStreak(activeDays: Set<String>, nowMs: Long): Int {
        if (activeDays.isEmpty()) return 0
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val today = dayKeyFormat.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = dayKeyFormat.format(cal.time)

        val startOffset = when {
            today in activeDays -> 0
            yesterday in activeDays -> 1
            else -> return 0
        }

        var streak = 0
        val probe = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -startOffset)
        }
        while (dayKeyFormat.format(probe.time) in activeDays) {
            streak++
            probe.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    fun formatDuration(seconds: Long): String {
        val totalMin = seconds / 60L
        val hrs = totalMin / 60L
        val mins = totalMin % 60L
        return when {
            hrs > 0 -> "${hrs}h ${mins}m"
            totalMin > 0 -> "${totalMin}m"
            seconds > 0 -> "${seconds}s"
            else -> "0m"
        }
    }
}
