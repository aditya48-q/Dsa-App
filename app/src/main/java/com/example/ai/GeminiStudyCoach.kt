package com.example.ai

import android.util.Log
import com.example.data.DsaCurriculumCatalog
import com.example.data.ProgressCalculator
import com.example.model.AiRecommendationItem
import com.example.model.ConceptualStatus
import com.example.model.OverallJourneySnapshot
import com.example.model.UserProgressBundle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiStudyCoach"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class CoachAnalysisResult(
    val headline: String,
    val recommendations: List<AiRecommendationItem>,
)

class GeminiStudyCoach {

    private val coachResponseSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "One-sentence factual summary of the learner's verified progress."),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.enumeration(
                            values = listOf("NEXT_STEP", "REVISION", "PRACTICE_GAP", "PREREQUISITE"),
                            description = "Type of study recommendation.",
                        ),
                        "title" to Schema.string(description = "Short actionable title under 7 words."),
                        "message" to Schema.string(description = "Concrete recommendation grounded strictly in the provided progress facts."),
                        "actionLabel" to Schema.string(description = "Button label like Study Lesson or Open Chapter."),
                        "targetChapterId" to Schema.string(description = "Exact chapter ID from ch_01..ch_18, or empty string.", nullable = true),
                        "targetLessonId" to Schema.string(description = "Exact lesson ID from the curriculum, or empty string.", nullable = true),
                    ),
                    optionalProperties = listOf("targetChapterId", "targetLessonId"),
                ),
                description = "3 to 4 prioritized recommendations grounded strictly in the saved progress.",
            ),
        ),
    )

    private val systemPrompt = content {
        text(
            """
            You are DSAverse's strict, factual DSA Study Coach.
            RULES (CRITICAL):
            1. NEVER claim the learner has studied, started, or completed ANY chapter, topic, or LeetCode problem unless the provided VERIFIED PROGRESS DATA explicitly lists it as studied, in progress, completed, or solved.
            2. Keep Conceptual Learning Progress and Coding Practice (LeetCode) Progress strictly distinct. Solving LeetCode problems does NOT mean a conceptual chapter is completed.
            3. Reference exact chapter numbers, topic titles, and IDs from the provided data.
            4. Give 3 to 4 concise, high-impact recommendations covering next topic/chapter, prerequisite revision, revision backlog, or practice-vs-theory imbalance.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coachResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateRecommendations(
        bundle: UserProgressBundle,
        snapshot: OverallJourneySnapshot,
    ): CoachAnalysisResult {
        val prompt = buildFactualProgressPrompt(bundle, snapshot)
        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty recommendation response.")
        }

        val root = JSONObject(jsonText)
        val headline = root.optString("headline", "Personalized study plan based on your saved progress.")
        val arr = root.optJSONArray("recommendations")
        val items = mutableListOf<AiRecommendationItem>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val rawChapter = obj.optString("targetChapterId", "").takeIf { it.isNotBlank() && DsaCurriculumCatalog.getChapter(it) != null }
                val rawLesson = obj.optString("targetLessonId", "").takeIf { it.isNotBlank() && DsaCurriculumCatalog.getLesson(it) != null }
                items += AiRecommendationItem(
                    category = obj.optString("category", "NEXT_STEP"),
                    title = obj.optString("title", "Next Study Step"),
                    message = obj.optString("message", ""),
                    actionLabel = obj.optString("actionLabel", "Open"),
                    targetChapterId = rawChapter,
                    targetLessonId = rawLesson,
                )
            }
        }
        return CoachAnalysisResult(headline = headline, recommendations = items)
    }

    private fun buildFactualProgressPrompt(
        bundle: UserProgressBundle,
        snapshot: OverallJourneySnapshot,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("VERIFIED PROGRESS DATA (ONLY TRUST FACTS BELOW):")
        sb.appendLine("- Overall Conceptual Learning Progress: ${snapshot.overallLearningPercent}% (${snapshot.topicsCompleted}/${snapshot.totalTopics} topics completed)")
        sb.appendLine("- Chapters Completed: ${snapshot.chaptersCompleted}/${snapshot.totalChapters}")
        sb.appendLine("- Chapters In Progress: ${snapshot.chaptersInProgress}, Needs Revision: ${snapshot.chaptersNeedsRevision}, Not Started: ${snapshot.chaptersNotStarted}")
        sb.appendLine("- Coding Practice (LeetCode Striver A2Z): ${snapshot.practiceSolved}/${snapshot.totalPracticeProblems} solved (${snapshot.practicePercent}%), ${snapshot.practiceAttempted} attempted, ${snapshot.practiceNeedsRevision} needs revision")
        sb.appendLine("- Current Phase: ${snapshot.currentPhase.title}")
        sb.appendLine("- Current Chapter: Chapter ${snapshot.currentChapter.number} (${snapshot.currentChapter.id}) - ${snapshot.currentChapter.title}")
        sb.appendLine("- Resume Lesson: ${snapshot.resumeLesson.id} - ${snapshot.resumeLesson.title}")
        sb.appendLine("- Total Study Time: ${ProgressCalculator.formatDuration(snapshot.totalStudyTimeSec)}, Current Streak: ${snapshot.currentStreakDays} days")
        sb.appendLine()
        sb.appendLine("CHAPTER-BY-CHAPTER FACTUAL STATUS:")
        snapshot.chapterSummaries.forEach { cs ->
            val uncompletedTopics = cs.chapter.lessons
                .filter { bundle.topics[it.id]?.statusEnum() != ConceptualStatus.COMPLETED }
                .take(3)
                .joinToString(", ") { "${it.title} (${it.id})" }
            val revisionTopics = cs.chapter.lessons
                .filter { bundle.topics[it.id]?.statusEnum() == ConceptualStatus.NEEDS_REVISION }
                .joinToString(", ") { "${it.title} (${it.id})" }

            sb.appendLine(
                "Ch ${cs.chapter.number} [${cs.chapter.id}] ${cs.chapter.title}: " +
                    "status=${cs.status.name}, lessonsCompleted=${cs.lessonsCompletedCount}/${cs.totalLessonsCount}, " +
                    "lessonsStudied=${cs.lessonsStudiedCount}, assessmentPassed=${cs.assessmentPassed}, " +
                    "leetcodeSolved=${cs.practiceSolvedCount}/${cs.practiceTotalCount}" +
                    (if (uncompletedTopics.isNotEmpty()) ", pendingTopics=[$uncompletedTopics]" else "") +
                    (if (revisionTopics.isNotEmpty()) ", revisionTopics=[$revisionTopics]" else "")
            )
        }
        sb.appendLine()
        sb.appendLine("Generate 3-4 specific, encouraging, strictly factual DSA recommendations in JSON.")
        return sb.toString()
    }
}
