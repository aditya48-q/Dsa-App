package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStudyCoach
import com.example.data.DsaCurriculumCatalog
import com.example.data.ProgressCalculator
import com.example.data.ProgressRepository
import com.example.model.AiCoachUiState
import com.example.model.ConceptualStatus
import com.example.model.PracticeStatus
import com.example.model.ProgressUiState
import com.example.model.SessionCompletionStatus
import com.example.model.UserProgressBundle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "DSAverseVM"

data class ActiveLessonSession(
    val sessionId: String,
    val chapterId: String,
    val lessonId: String,
    val startedAtMs: Long,
    val elapsedSec: Long = 0L,
    val flushedSec: Long = 0L,
    val currentSectionIndex: Int = 0,
    val problemsSolvedDelta: Int = 0,
)

class DSAverseViewModel(
    private val repository: ProgressRepository,
    private val studyCoach: GeminiStudyCoach,
    val learnerDisplayName: String,
) : ViewModel() {

    val isCloudSynced: Boolean = repository.isCloudSynced

    val progressState: StateFlow<ProgressUiState> = repository.observeProgress()
        .map<UserProgressBundle, ProgressUiState> { bundle ->
            ProgressUiState.Ready(
                bundle = bundle,
                snapshot = ProgressCalculator.compute(bundle),
            )
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing learning progress", rootError)
            emit(ProgressUiState.Error(rootError.message ?: "Unable to load learning progress"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ProgressUiState.Loading,
        )

    private val _activeSession = MutableStateFlow<ActiveLessonSession?>(null)
    val activeSession: StateFlow<ActiveLessonSession?> = _activeSession.asStateFlow()

    private val _aiState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val aiState: StateFlow<AiCoachUiState> = _aiState.asStateFlow()

    private val _celebratingChapterId = MutableStateFlow<String?>(null)
    val celebratingChapterId: StateFlow<String?> = _celebratingChapterId.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var tickerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialized(learnerDisplayName).onFailure { err ->
                Log.w(TAG, "Initialization warning: ${err.message}")
            }
        }
    }

    fun openLesson(chapterId: String, lessonId: String, initialSection: Int? = null) {
        viewModelScope.launch {
            flushActiveSessionInternal()
            val ready = progressState.value as? ProgressUiState.Ready
            val savedSection = initialSection
                ?: ready?.bundle?.topics?.get(lessonId)?.lastSectionIndex?.toInt()
                ?: 0

            val result = repository.recordLessonOpened(chapterId, lessonId, savedSection)
            result.onSuccess { sessionId ->
                _activeSession.value = ActiveLessonSession(
                    sessionId = sessionId,
                    chapterId = chapterId,
                    lessonId = lessonId,
                    startedAtMs = System.currentTimeMillis(),
                    elapsedSec = 0L,
                    flushedSec = 0L,
                    currentSectionIndex = savedSection,
                    problemsSolvedDelta = 0,
                )
                startSessionTicker()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not start learning session"
            }
        }
    }

    private fun startSessionTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val current = _activeSession.value ?: break
                val updated = current.copy(elapsedSec = current.elapsedSec + 1L)
                _activeSession.value = updated
                val delta = updated.elapsedSec - updated.flushedSec
                if (delta >= 20L) {
                    persistSessionDelta(updated)
                }
            }
        }
    }

    fun selectLessonSection(sectionIndex: Int) {
        val current = _activeSession.value ?: return
        if (current.currentSectionIndex == sectionIndex) return
        _activeSession.value = current.copy(currentSectionIndex = sectionIndex)
        viewModelScope.launch {
            repository.updateLessonSection(current.chapterId, current.lessonId, sectionIndex)
        }
    }

    fun closeActiveLesson() {
        tickerJob?.cancel()
        tickerJob = null
        viewModelScope.launch {
            flushActiveSessionInternal()
            _activeSession.value = null
        }
    }

    private suspend fun flushActiveSessionInternal() {
        val current = _activeSession.value ?: return
        persistSessionDelta(current)
    }

    private suspend fun persistSessionDelta(session: ActiveLessonSession) {
        val delta = (session.elapsedSec - session.flushedSec).coerceAtLeast(0L)
        val ready = progressState.value as? ProgressUiState.Ready
        val topicStatus = ready?.bundle?.topics?.get(session.lessonId)?.statusEnum()
            ?: ConceptualStatus.IN_PROGRESS
        val sessionStatus = when (topicStatus) {
            ConceptualStatus.COMPLETED -> SessionCompletionStatus.COMPLETED
            ConceptualStatus.NEEDS_REVISION -> SessionCompletionStatus.NEEDS_REVISION
            else -> SessionCompletionStatus.IN_PROGRESS
        }
        withContext(NonCancellable) {
            repository.flushLearningSession(
                sessionId = session.sessionId,
                chapterId = session.chapterId,
                lessonId = session.lessonId,
                durationDeltaSec = delta,
                totalSessionSec = session.elapsedSec,
                completionStatus = sessionStatus,
                problemsSolvedDelta = session.problemsSolvedDelta,
            ).onSuccess {
                _activeSession.value = _activeSession.value?.let { live ->
                    if (live.sessionId == session.sessionId) {
                        live.copy(flushedSec = maxOf(live.flushedSec, session.elapsedSec))
                    } else {
                        live
                    }
                }
            }
        }
    }

    fun setTopicStatus(chapterId: String, lessonId: String, status: ConceptualStatus) {
        viewModelScope.launch {
            repository.updateTopicStatus(chapterId, lessonId, status).onSuccess {
                val active = _activeSession.value
                if (active != null && active.lessonId == lessonId) {
                    persistSessionDelta(active)
                }
                if (status == ConceptualStatus.COMPLETED) {
                    checkIfChapterReadyForCelebration(chapterId, lessonId)
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update topic status"
            }
        }
    }

    private fun checkIfChapterReadyForCelebration(chapterId: String, justCompletedLessonId: String) {
        val ready = progressState.value as? ProgressUiState.Ready ?: return
        val chapter = DsaCurriculumCatalog.getChapter(chapterId) ?: return
        val allLessonsDone = chapter.lessons.all { lesson ->
            lesson.id == justCompletedLessonId ||
                ready.bundle.topics[lesson.id]?.statusEnum() == ConceptualStatus.COMPLETED
        }
        val alreadyConfirmed = ready.bundle.chapters[chapterId]?.completionConfirmed == true
        if (allLessonsDone && !alreadyConfirmed) {
            _celebratingChapterId.value = chapterId
        }
    }

    fun resetTopicProgress(chapterId: String, lessonId: String) {
        viewModelScope.launch {
            repository.resetTopicProgress(chapterId, lessonId).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to reset lesson progress"
            }
        }
    }

    fun confirmChapterCompletion(chapterId: String) {
        viewModelScope.launch {
            repository.confirmChapterCompletion(chapterId).onSuccess {
                _celebratingChapterId.value = chapterId
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to confirm chapter completion"
            }
        }
    }

    fun overrideChapterStatus(chapterId: String, status: ConceptualStatus, manualOverride: Boolean) {
        viewModelScope.launch {
            repository.overrideChapterStatus(chapterId, status, manualOverride).onSuccess {
                if (status == ConceptualStatus.COMPLETED) {
                    _celebratingChapterId.value = chapterId
                } else {
                    _statusBanner.value = "Chapter status set to ${status.label}"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update chapter status"
            }
        }
    }

    fun submitQuizResult(chapterId: String, correctAnswers: Int, totalQuestions: Int) {
        val scorePercent = if (totalQuestions == 0) 0 else ((correctAnswers * 100.0) / totalQuestions).toInt()
        val passed = scorePercent >= 67
        viewModelScope.launch {
            repository.recordChapterAssessment(chapterId, scorePercent, passed).onSuccess {
                _statusBanner.value = if (passed) {
                    "Assessment passed with $scorePercent%!"
                } else {
                    "Scored $scorePercent%. Score 67%+ to pass this chapter's assessment."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save quiz score"
            }
        }
    }

    fun toggleAssessmentsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAssessmentsEnabled(enabled).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update assessment rule"
            }
        }
    }

    fun setPracticeStatus(
        problemId: String,
        chapterId: String,
        status: PracticeStatus,
        notes: String? = null,
    ) {
        viewModelScope.launch {
            val prevStatus = (progressState.value as? ProgressUiState.Ready)
                ?.bundle?.practice?.get(problemId)?.statusEnum()
            repository.updatePracticeStatus(problemId, chapterId, status, notes).onSuccess {
                if (status == PracticeStatus.SOLVED && prevStatus != PracticeStatus.SOLVED) {
                    _activeSession.value = _activeSession.value?.let { live ->
                        live.copy(problemsSolvedDelta = live.problemsSolvedDelta + 1)
                    }
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update practice status"
            }
        }
    }

    fun refreshAiRecommendations() {
        val ready = progressState.value as? ProgressUiState.Ready ?: return
        viewModelScope.launch {
            _aiState.value = AiCoachUiState.Loading
            try {
                val result = studyCoach.generateRecommendations(ready.bundle, ready.snapshot)
                _aiState.value = AiCoachUiState.Success(
                    headline = result.headline,
                    recommendations = result.recommendations,
                    generatedAtMs = System.currentTimeMillis(),
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini recommendation timed out after fallback", e)
                _aiState.value = AiCoachUiState.Error("Analysis timed out. Tap to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini recommendation failed", e)
                _aiState.value = AiCoachUiState.Error(
                    e.localizedMessage ?: "Could not generate AI recommendations right now."
                )
            }
        }
    }

    fun dismissCelebration() {
        _celebratingChapterId.value = null
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }
}
