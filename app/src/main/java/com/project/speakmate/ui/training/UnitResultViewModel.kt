package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.ContentStatus
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.repository.TrainingRepository
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.domain.rules.TrainingProgressRules
import com.project.speakmate.ui.training.state.UnitResultNextStep
import com.project.speakmate.ui.training.state.UnitResultUiState
import com.project.speakmate.utils.extension.canRetrySave
import com.project.speakmate.utils.extension.defaultEmpty
import com.project.speakmate.utils.extension.defaultFalse
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class UnitResultViewModel
@Inject
constructor(
    savedStateHandle: SavedStateHandle,
    private val completionRepository: PracticeCompletionRepository,
    private val trainingRepository: TrainingRepository,
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {
    private val route =
        try {
            savedStateHandle.toRoute<AppRoute.UnitResult>()
        } catch (_: IllegalArgumentException) {
            null
        }
    private val attemptId = route?.attemptId.defaultEmpty()
    private val isReplay = route?.isReplay.defaultFalse()
    private val _uiState = MutableStateFlow(UnitResultUiState())
    val uiState: StateFlow<UnitResultUiState> = _uiState.asStateFlow()
    private var observationJob: Job? = null
    private var countdownJob: Job? = null
    private var expiryJob: Job? = null
    private var hasAcknowledgedExpired = false
    private var lastCompletionState: PracticeCompletionState? = null
    private var observedUserId: String? = null

    init {
        observeResult()
    }

    override fun onCleared() {
        completionRepository.releaseCompletion(attemptId)
        super.onCleared()
    }

    fun retryGrading() {
        hasAcknowledgedExpired = false
        completionRepository.retryGrading(attemptId)
    }

    fun saveUnassessed() {
        hasAcknowledgedExpired = true
        completionRepository.saveUnassessed(attemptId)
    }

    fun acknowledgeExpired() {
        hasAcknowledgedExpired = true
        _uiState.update { it.copy(isEvidenceExpired = false) }
        if (lastCompletionState is PracticeCompletionState.AwaitingGrading) {
            completionRepository.saveUnassessed(attemptId)
        }
    }

    fun showDetail() {
        _uiState.update { it.copy(isDetailVisible = true) }
    }

    fun hideDetail() {
        _uiState.update { it.copy(isDetailVisible = false) }
    }

    fun retrySave() {
        val state = _uiState.value
        if (!state.saveFailed || state.isSaving || !state.canRetrySave) return
        _uiState.update { it.copy(isSaving = true) }
        completionRepository.retrySave(attemptId)
    }

    fun retry() {
        observeResult()
    }

    private fun observeResult() {
        observationJob?.cancel()
        countdownJob?.cancel()
        expiryJob?.cancel()
        val initialState = UnitResultUiState(isReplay = isReplay)
        _uiState.update { initialState }
        observationJob = viewModelScope.launch {
            try {
                if (attemptId.isBlank() || route?.unitId.isNullOrBlank()) {
                    _uiState.update { initialState.copy(isUnavailable = true) }
                    return@launch
                }
                authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { userId ->
                    countdownJob?.cancel()
                    expiryJob?.cancel()
                    if (userId != observedUserId) {
                        observedUserId = userId
                        hasAcknowledgedExpired = false
                        lastCompletionState = null
                    }
                    _uiState.update {
                        if (userId == null) UnitResultUiState(isReplay = initialState.isReplay, isUnavailable = true)
                        else initialState
                    }
                    if (userId == null) return@collectLatest
                    completionRepository.observeCompletion(attemptId).collectLatest { state ->
                        val previousState = lastCompletionState
                        lastCompletionState = state
                        countdownJob?.cancel()
                        expiryJob?.cancel()
                        val preservedDetailVisible = _uiState.value.isDetailVisible
                        val wasExpired = _uiState.value.isEvidenceExpired
                        val expiredDuringAwaiting =
                            isExpiredDuringAwaiting(
                                previousState = previousState,
                                currentState = state,
                                wasExpired = wasExpired,
                                hasAcknowledgedExpired = hasAcknowledgedExpired
                            )
                        val awaitingRemainingMillis =
                            if (state is PracticeCompletionState.AwaitingGrading) {
                                state.expiresAtMillis - System.currentTimeMillis()
                            } else {
                                null
                            }
                        _uiState.update {
                            when (state) {
                                PracticeCompletionState.Grading -> initialState
                                PracticeCompletionState.RetryingGrading ->
                                    initialState.copy(isRetryingGrading = true)
                                is PracticeCompletionState.AwaitingGrading -> {
                                    if (checkNotNull(awaitingRemainingMillis) <= 0L && !hasAcknowledgedExpired) {
                                        initialState.copy(
                                            isEvidenceExpired = true,
                                            insufficientReason = state.reason
                                        )
                                    } else {
                                        initialState.copy(
                                            isAwaitingGrading = true,
                                            insufficientReason = state.reason
                                        )
                                    }
                                }
                                is PracticeCompletionState.Saving ->
                                    mapCompletion(state.completion).copy(
                                        isSaving = true,
                                        isEvidenceExpired = expiredDuringAwaiting
                                    )
                                PracticeCompletionState.Unavailable -> initialState.copy(isUnavailable = true)
                                is PracticeCompletionState.Saved ->
                                    mapCompletion(state.completion).copy(
                                        isSaved = true,
                                        isEvidenceExpired = expiredDuringAwaiting,
                                        isDetailVisible = preservedDetailVisible && !expiredDuringAwaiting
                                    )
                                is PracticeCompletionState.SaveFailed -> mapCompletion(state.completion).copy(
                                    saveFailed = true,
                                    isSaving = state.isSaving,
                                    saveFailure = state.reason
                                )
                            }
                        }
                        if (awaitingRemainingMillis != null && awaitingRemainingMillis > 0L && !hasAcknowledgedExpired) {
                            expiryJob = this@launch.launch {
                                delay(awaitingRemainingMillis)
                                if (!hasAcknowledgedExpired) {
                                    _uiState.update {
                                        it.copy(isAwaitingGrading = false, isEvidenceExpired = true)
                                    }
                                }
                            }
                        }
                        if (state is PracticeCompletionState.SaveFailed && shouldStartRetryCountdown(state)) {
                            val targetMillis = checkNotNull(state.nextRetryAtEpochMillis)
                            countdownJob = this@launch.launch {
                                while (true) {
                                    val remaining =
                                        getRetryCountdownSeconds(
                                            targetEpochMillis = targetMillis,
                                            nowMillis = System.currentTimeMillis()
                                        )
                                    if (remaining == null) {
                                        _uiState.update { it.copy(retryCountdownSeconds = null) }
                                        break
                                    }
                                    _uiState.update { it.copy(retryCountdownSeconds = remaining) }
                                    delay(1_000L)
                                }
                            }
                        }
                        val completion =
                            when (state) {
                                is PracticeCompletionState.Saving -> state.completion
                                is PracticeCompletionState.Saved -> state.completion
                                is PracticeCompletionState.SaveFailed -> state.completion
                                else -> null
                            }
                        if (completion != null) {
                            readProgress(
                                completion = completion,
                                userId = userId,
                                isSaved = state is PracticeCompletionState.Saved
                            )
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { initialState.copy(isUnavailable = true) }
            }
        }
    }

    private suspend fun readProgress(completion: PracticeCompletion, userId: String, isSaved: Boolean) {
        if (completion.attempt.result != AssessmentResult.PASS) return
        if (isReplay && !isSaved) return
        if (isSaved) {
            _uiState.update { it.copy(progressReadError = false) }
        }
        try {
            val training = checkNotNull(completion.training)
            val activity = checkNotNull(training.activity as? TrainingActivity.UnitActivity)
            val path = trainingRepository.getTrainingPath(
                level = training.targetLevel,
                requireServer = isSaved
            ).getOrThrow()
            currentCoroutineContext().ensureActive()
            check(authRepository.requireCurrentUserId() == userId && path.targetLevel == training.targetLevel)
            val goal = checkNotNull(path.goals.getOrNull(activity.goalIndex))
            check(goal.units.getOrNull(activity.unitIndex)?.unitId == route?.unitId)
            val isLastUnit = activity.unitIndex == goal.units.lastIndex
            _uiState.update { it.copy(isLastUnit = isLastUnit) }
            if (!isSaved) return
            val user = checkNotNull(userRepository.getUser(userId = userId, requireServer = true).getOrThrow())
            currentCoroutineContext().ensureActive()
            check(authRepository.requireCurrentUserId() == userId)
            val progress = checkNotNull(user.trainingProgress)
            if (user.level != training.targetLevel) return
            if (isReplay) {
                if (!TrainingProgressRules.isReplay(path = path, progress = progress, activity = activity)) return
                val currentGoal = path.goals.getOrNull(progress.currentGoalOrder) ?: return
                val currentAssessmentStatus = TrainingProgressRules.getGoalAssessmentStatus(
                    path = path,
                    progress = progress,
                    goalIndex = progress.currentGoalOrder
                )
                if (currentAssessmentStatus == ContentStatus.CURRENT) {
                    _uiState.update {
                        it.copy(nextStep = UnitResultNextStep.ReplayCurrentGoalAssessment(currentGoal.title))
                    }
                    return
                }
                val currentUnit = currentGoal.units.getOrNull(progress.currentUnitOrder) ?: return
                val currentUnitStatus = TrainingProgressRules.getUnitStatus(
                    path = path,
                    progress = progress,
                    goalIndex = progress.currentGoalOrder,
                    unitIndex = progress.currentUnitOrder
                )
                if (currentUnitStatus == ContentStatus.CURRENT) {
                    _uiState.update {
                        it.copy(
                            nextStep = UnitResultNextStep.ReplayCurrentUnit(
                                unitNumber = progress.currentUnitOrder + 1,
                                unitTitle = currentUnit.title
                            )
                        )
                    }
                }
                return
            }
            if (isLastUnit) {
                val assessmentStatus = TrainingProgressRules.getGoalAssessmentStatus(
                    path = path,
                    progress = progress,
                    goalIndex = activity.goalIndex
                )
                if (assessmentStatus == ContentStatus.CURRENT) {
                    _uiState.update {
                        it.copy(
                            nextStep = UnitResultNextStep.GoalAssessmentOpened(
                                goalTitle = goal.title,
                                completedUnitCount = goal.units.size
                            )
                        )
                    }
                }
            } else {
                val nextUnitIndex = activity.unitIndex + 1
                val nextUnit = checkNotNull(goal.units.getOrNull(nextUnitIndex))
                val nextUnitStatus = TrainingProgressRules.getUnitStatus(
                    path = path,
                    progress = progress,
                    goalIndex = activity.goalIndex,
                    unitIndex = nextUnitIndex
                )
                if (nextUnitStatus == ContentStatus.CURRENT) {
                    _uiState.update {
                        it.copy(
                            nextStep = UnitResultNextStep.UnitOpened(
                                unitNumber = nextUnitIndex + 1,
                                unitTitle = nextUnit.title,
                                goalTitle = goal.title
                            )
                        )
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            if (isSaved) {
                _uiState.update { it.copy(progressReadError = true) }
            }
        }
    }

    private fun mapCompletion(completion: PracticeCompletion): UnitResultUiState {
        val evaluated = completion.outcome as? AssessmentOutcome.Evaluated
        return UnitResultUiState(
            presentation = TrainingResultMapper.toUnitPresentation(completion.attempt),
            isReplay = isReplay,
            insufficientReason = TrainingResultMapper.toInsufficientReason(completion),
            feedback = TrainingResultMapper.toFeedback(completion),
            requiredActions = TrainingResultMapper.toRequiredActions(completion),
            criteria = TrainingResultMapper.toCriteria(evaluated)
        )
    }

    private fun isExpiredDuringAwaiting(
        previousState: PracticeCompletionState?,
        currentState: PracticeCompletionState,
        wasExpired: Boolean,
        hasAcknowledgedExpired: Boolean
    ): Boolean {
        if (hasAcknowledgedExpired || (!wasExpired && previousState !is PracticeCompletionState.AwaitingGrading)) {
            return false
        }
        val completion =
            when (currentState) {
                is PracticeCompletionState.Saving -> currentState.completion
                is PracticeCompletionState.Saved -> currentState.completion
                else -> return false
            }
        return completion.outcome ==
            AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.AUDIO_UNAVAILABLE)
    }

    private fun shouldStartRetryCountdown(state: PracticeCompletionState.SaveFailed): Boolean =
        !state.isSaving && state.nextRetryAtEpochMillis != null && state.reason.canRetrySave()

    private fun getRetryCountdownSeconds(targetEpochMillis: Long, nowMillis: Long): Int? =
        ((targetEpochMillis - nowMillis + 999L) / 1000L).toInt().takeIf { it > 0 }
}
