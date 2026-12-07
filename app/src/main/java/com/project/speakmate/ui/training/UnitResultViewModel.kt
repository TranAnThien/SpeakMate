package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.ContentStatus
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.repository.TrainingRepository
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.domain.rules.TrainingProgressRules
import com.project.speakmate.ui.training.state.UnitResultActionUiState
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.ui.training.state.UnitResultUiState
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
    private val _uiState = MutableStateFlow(UnitResultUiState())
    val uiState: StateFlow<UnitResultUiState> = _uiState.asStateFlow()
    private var observationJob: Job? = null
    private var countdownJob: Job? = null
    private var expiryJob: Job? = null
    private var hasAcknowledgedExpired = false
    private var lastCompletionState: PracticeCompletionState? = null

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
        val initialState = UnitResultUiState(
            isReplay = route?.isReplay.defaultFalse(),
            title = route?.scenarioTitle.defaultEmpty(),
            scenarioDescription = route?.scenarioDescription.defaultEmpty()
        )
        _uiState.update { initialState }
        observationJob = viewModelScope.launch {
            try {
                if (attemptId.isBlank() || route?.unitId.isNullOrBlank()) {
                    _uiState.update { initialState.copy(isUnavailable = true) }
                    return@launch
                }
                authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { userId ->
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
                            !hasAcknowledgedExpired &&
                                (wasExpired || previousState is PracticeCompletionState.AwaitingGrading) &&
                                (state is PracticeCompletionState.Saving || state is PracticeCompletionState.Saved) &&
                                (state as? PracticeCompletionState.Saving)?.completion?.outcome ==
                                    AssessmentOutcome.InsufficientEvidence(
                                        com.project.speakmate.domain.model.InsufficientEvidenceReason.AUDIO_UNAVAILABLE
                                    ) ||
                                (!hasAcknowledgedExpired &&
                                    (wasExpired || previousState is PracticeCompletionState.AwaitingGrading) &&
                                    (state as? PracticeCompletionState.Saved)?.completion?.outcome ==
                                        AssessmentOutcome.InsufficientEvidence(
                                            com.project.speakmate.domain.model.InsufficientEvidenceReason.AUDIO_UNAVAILABLE
                                        ))
                        _uiState.update {
                            when (state) {
                                PracticeCompletionState.Grading -> initialState
                                PracticeCompletionState.RetryingGrading ->
                                    initialState.copy(isRetryingGrading = true)
                                is PracticeCompletionState.AwaitingGrading -> {
                                    val remainingMillis = state.expiresAtMillis - System.currentTimeMillis()
                                    if (remainingMillis <= 0L && !hasAcknowledgedExpired) {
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
                        if (state is PracticeCompletionState.AwaitingGrading && !hasAcknowledgedExpired) {
                            val remainingMillis = state.expiresAtMillis - System.currentTimeMillis()
                            if (remainingMillis > 0L) {
                                expiryJob = viewModelScope.launch {
                                    delay(remainingMillis)
                                    if (!hasAcknowledgedExpired) {
                                        _uiState.update {
                                            it.copy(isAwaitingGrading = false, isEvidenceExpired = true)
                                        }
                                    }
                                }
                            }
                        }
                        if (state is PracticeCompletionState.SaveFailed &&
                            !state.isSaving &&
                            state.nextRetryAtEpochMillis != null &&
                            com.project.speakmate.domain.rules.PracticeSaveRetryRules.canRetry(state.reason)
                        ) {
                            val targetMillis = state.nextRetryAtEpochMillis
                            countdownJob = viewModelScope.launch {
                                while (true) {
                                    val remaining = ((targetMillis - System.currentTimeMillis() + 999L) / 1000L).toInt()
                                    if (remaining <= 0) {
                                        _uiState.update { it.copy(retryCountdownSeconds = null) }
                                        break
                                    }
                                    _uiState.update { it.copy(retryCountdownSeconds = remaining) }
                                    delay(1_000L)
                                }
                            }
                        }
                        when (state) {
                            is PracticeCompletionState.Saving -> readProgress(
                                completion = state.completion,
                                userId = userId,
                                isSaved = false
                            )
                            is PracticeCompletionState.Saved -> readProgress(
                                completion = state.completion,
                                userId = userId,
                                isSaved = true
                            )
                            is PracticeCompletionState.SaveFailed -> readProgress(
                                completion = state.completion,
                                userId = userId,
                                isSaved = false
                            )
                            else -> Unit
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
        val isReplay = route?.isReplay.defaultFalse()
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
                    _uiState.update { it.copy(currentGoalAssessmentTitle = currentGoal.title) }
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
                            currentUnitNumber = progress.currentUnitOrder + 1,
                            currentUnitTitle = currentUnit.title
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
                        it.copy(openedGoalAssessmentTitle = goal.title, completedUnitCount = goal.units.size)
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
                            openedUnitNumber = nextUnitIndex + 1,
                            openedUnitTitle = nextUnit.title,
                            openedUnitGoalTitle = goal.title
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
        val attempt = completion.attempt
        val activity = completion.training?.activity as? TrainingActivity.UnitActivity
        val evaluated = completion.outcome as? AssessmentOutcome.Evaluated
        val presentation =
            when (attempt.result) {
                AssessmentResult.PASS -> UnitResultPresentation.PASS
                AssessmentResult.PARTIAL -> UnitResultPresentation.PARTIAL
                AssessmentResult.FAIL ->
                    if (attempt.requiredActionResults.containsValue(false)) UnitResultPresentation.FAIL_REQUIRED_ACTION
                    else UnitResultPresentation.FAIL_CRITERIA
                null -> UnitResultPresentation.INSUFFICIENT_EVIDENCE
            }
        return UnitResultUiState(
            presentation = presentation,
            isReplay = route?.isReplay.defaultFalse(),
            unitNumber = if (activity == null) 0 else activity.unitIndex + 1,
            insufficientReason = (completion.outcome as? AssessmentOutcome.InsufficientEvidence)?.reason,
            title = completion.training?.scenario?.name.defaultEmpty().ifBlank { route?.scenarioTitle.defaultEmpty() },
            scenarioDescription = completion.training?.scenario?.description.defaultEmpty()
                .ifBlank { route?.scenarioDescription.defaultEmpty() },
            feedback = if (evaluated != null) attempt.feedbackSummary.defaultEmpty() else "",
            requiredActions =
                completion.training?.requiredActions.defaultEmpty().map { action ->
                    UnitResultActionUiState(
                        id = action.requiredActionId,
                        text = action.description,
                        evaluation =
                            TrainingResultMapper.evaluation(attempt.requiredActionResults[action.requiredActionId])
                    )
                },
            criteria = TrainingResultMapper.toCriteria(evaluated)
        )
    }
}
