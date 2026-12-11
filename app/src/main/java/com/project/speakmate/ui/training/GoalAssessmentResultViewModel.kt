package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.repository.TrainingRepository
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.domain.rules.TrainingProgressRules
import com.project.speakmate.ui.training.state.GoalAssessmentPresentation
import com.project.speakmate.ui.training.state.GoalAssessmentResultUiState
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
class GoalAssessmentResultViewModel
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
            savedStateHandle.toRoute<AppRoute.GoalAssessmentResult>()
        } catch (_: IllegalArgumentException) {
            null
        }
    private val attemptId = route?.attemptId.defaultEmpty()
    private val goalId = route?.goalId.defaultEmpty()
    private val isReplay = route?.isReplay.defaultFalse()
    private val _uiState = MutableStateFlow(GoalAssessmentResultUiState())
    val uiState: StateFlow<GoalAssessmentResultUiState> = _uiState.asStateFlow()
    private var observationJob: Job? = null
    private var expiryJob: Job? = null

    init {
        observeResult()
    }

    override fun onCleared() {
        completionRepository.releaseCompletion(attemptId)
        super.onCleared()
    }

    fun retryGrading() {
        completionRepository.retryGrading(attemptId)
    }

    fun saveUnassessed() {
        completionRepository.saveUnassessed(attemptId)
    }

    fun retrySave() {
        val state = _uiState.value
        if (!state.isSaveFailed || state.isSaving || !state.canRetrySave) return
        _uiState.update { it.copy(isSaving = true) }
        completionRepository.retrySave(attemptId)
    }

    fun retry() {
        observeResult()
    }

    private fun observeResult() {
        observationJob?.cancel()
        expiryJob?.cancel()
        observationJob =
            viewModelScope.launch {
                try {
                    authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { uid ->
                        expiryJob?.cancel()
                        if (uid == null) {
                            _uiState.update { GoalAssessmentResultUiState(isUnavailable = true) }
                            return@collectLatest
                        }
                        completionRepository.observeCompletion(attemptId).collectLatest { state ->
                            expiryJob?.cancel()
                            when (state) {
                                PracticeCompletionState.Grading,
                                PracticeCompletionState.RetryingGrading ->
                                    _uiState.update { GoalAssessmentResultUiState() }
                                is PracticeCompletionState.AwaitingGrading -> {
                                    val remainingMillis =
                                        TrainingResultMapper.getRemainingExpiryMillis(state, System.currentTimeMillis())
                                    if (remainingMillis <= 0L) {
                                        handleExpiredEvidence()
                                    } else {
                                        _uiState.update {
                                            GoalAssessmentResultUiState(
                                                isReplay = isReplay,
                                                isAwaitingGrading = true,
                                                insufficientReason = state.reason
                                            )
                                        }
                                        expiryJob =
                                            this@launch.launch {
                                                delay(remainingMillis)
                                                handleExpiredEvidence()
                                            }
                                    }
                                }
                                is PracticeCompletionState.Saving ->
                                    _uiState.update { mapCompletion(state.completion).copy(isSaving = true) }
                                PracticeCompletionState.Unavailable ->
                                    _uiState.update { GoalAssessmentResultUiState(isUnavailable = true) }
                                is PracticeCompletionState.SaveFailed ->
                                    _uiState.update {
                                        mapCompletion(state.completion)
                                            .copy(
                                                isSaveFailed = true,
                                                isSaving = state.isSaving,
                                                saveFailure = state.reason
                                            )
                                    }
                                is PracticeCompletionState.Saved -> {
                                    val completion = state.completion
                                    val result = mapCompletion(completion).copy(isSaved = true)
                                    val needsProgress = completion.attempt.result == AssessmentResult.PASS && !isReplay
                                    _uiState.update {
                                        if (needsProgress) result.copy(isReadingProgress = true) else result
                                    }
                                    if (needsProgress) readNextStep(completion = completion, uid = uid, result = result)
                                }
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _uiState.update { GoalAssessmentResultUiState(hasLoadError = true) }
                }
            }
    }

    private fun handleExpiredEvidence() {
        _uiState.update {
            GoalAssessmentResultUiState(
                presentation = GoalAssessmentPresentation.INSUFFICIENT_EVIDENCE,
                isReplay = isReplay,
                insufficientReason = InsufficientEvidenceReason.AUDIO_UNAVAILABLE
            )
        }
        completionRepository.saveUnassessed(attemptId)
    }

    private suspend fun readNextStep(
        completion: PracticeCompletion,
        uid: String,
        result: GoalAssessmentResultUiState
    ) {
        try {
            val training = checkNotNull(completion.training)
            val path =
                trainingRepository
                    .getTrainingPath(level = training.targetLevel, requireServer = true)
                    .getOrThrow()
            currentCoroutineContext().ensureActive()
            check(authRepository.requireCurrentUserId() == uid && path.targetLevel == training.targetLevel)
            val activity = checkNotNull(training.activity as? TrainingActivity.GoalAssessmentActivity)
            check(path.goals.getOrNull(activity.goalIndex)?.goalId == goalId)
            val user = checkNotNull(userRepository.getUser(userId = uid, requireServer = true).getOrThrow())
            currentCoroutineContext().ensureActive()
            check(authRepository.requireCurrentUserId() == uid)
            val progress = checkNotNull(user.trainingProgress)
            if (user.level == training.targetLevel) {
                check(TrainingProgressRules.validate(path, progress) == null)
                _uiState.update { result }
                when {
                    progress.stage == TrainingStage.PATH_COMPLETED &&
                        activity.goalIndex == path.goals.lastIndex ->
                        _uiState.update {
                            result.copy(
                                presentation = GoalAssessmentPresentation.PATH_COMPLETED,
                                goalCount = path.goals.size
                            )
                        }
                    progress.currentGoalOrder > activity.goalIndex ->
                        _uiState.update {
                            result.copy(
                                presentation = GoalAssessmentPresentation.NEXT_GOAL,
                                nextGoalId = path.goals.getOrNull(activity.goalIndex + 1)?.goalId,
                                nextGoalTitle = path.goals.getOrNull(activity.goalIndex + 1)?.title.defaultEmpty()
                            )
                        }
                }
            } else {
                _uiState.update { result }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            val isSameUser = authRepository.getCurrentUserId() == uid
            _uiState.update {
                if (isSameUser) result.copy(hasLoadError = true)
                else GoalAssessmentResultUiState(isUnavailable = true)
            }
        }
    }

    private fun mapCompletion(completion: PracticeCompletion): GoalAssessmentResultUiState {
        check(completion.training?.activity is TrainingActivity.GoalAssessmentActivity)
        val evaluated = completion.outcome as? AssessmentOutcome.Evaluated
        return GoalAssessmentResultUiState(
            presentation = TrainingResultMapper.toGoalPresentation(completion.attempt),
            isReplay = isReplay,
            level = checkNotNull(completion.training).targetLevel,
            feedback = TrainingResultMapper.toFeedback(completion),
            insufficientReason = TrainingResultMapper.toInsufficientReason(completion),
            resultActions = TrainingResultMapper.toRequiredActions(completion),
            criteria = TrainingResultMapper.toCriteria(evaluated)
        )
    }
}
