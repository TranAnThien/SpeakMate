package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.HistoryReadException
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.domain.model.durationInSeconds
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.HistoryRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiMapper
import com.project.speakmate.ui.practice.state.PracticeSummaryPresentation
import com.project.speakmate.ui.practice.state.PracticeSummaryUiState
import com.project.speakmate.utils.extension.defaultEmpty
import com.project.speakmate.utils.extension.toDurationLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class PracticeSummaryViewModel
@Inject
constructor(
    savedStateHandle: SavedStateHandle,
    private val completionRepository: PracticeCompletionRepository,
    private val historyRepository: HistoryRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val route =
        try {
            savedStateHandle.toRoute<AppRoute.PracticeSummary>()
        } catch (_: Exception) {
            null
        }
    private val attemptId = route?.attemptId.defaultEmpty()
    private val isRouteValid = attemptId.isNotBlank() && '/' !in attemptId
    private val _uiState = MutableStateFlow(PracticeSummaryUiState(scenarioTitle = route?.scenarioTitle.defaultEmpty()))
    val uiState: StateFlow<PracticeSummaryUiState> = _uiState.asStateFlow()
    private var observationJob: Job? = null

    init {
        observeResult()
    }

    override fun onCleared() {
        if (isRouteValid) completionRepository.releaseCompletion(attemptId)
        super.onCleared()
    }

    fun retry() {
        if (!_uiState.value.canReload) return
        _uiState.update {
            PracticeSummaryUiState(
                presentation = PracticeSummaryPresentation.RESTORING,
                scenarioTitle = route?.scenarioTitle.defaultEmpty()
            )
        }
        observeResult()
    }

    fun retrySave() {
        if (_uiState.value.presentation == PracticeSummaryPresentation.SAVE_FAILED && _uiState.value.canRetrySave)
            completionRepository.retrySave(attemptId)
    }

    fun getSavedAttemptId(): String? =
        attemptId.takeIf { isRouteValid && _uiState.value.presentation == PracticeSummaryPresentation.SAVED }

    fun openTranscript(): String? {
        val savedAttemptId = getSavedAttemptId()
        if (savedAttemptId == null) showTranscript()
        return savedAttemptId
    }

    fun showTranscript() {
        _uiState.update { it.copy(isTranscriptVisible = it.messages.isNotEmpty()) }
    }

    fun hideTranscript() {
        _uiState.update { it.copy(isTranscriptVisible = false) }
    }

    private fun observeResult() {
        observationJob?.cancel()
        if (!isRouteValid) {
            showLoadFailure(HistoryReadFailure.INVALID_DATA)
            return
        }
        observationJob =
            viewModelScope.launch {
                try {
                    val userId = authRepository.requireCurrentUserId()
                    completionRepository.observeCompletion(attemptId).distinctUntilChanged().collect { state ->
                        if (authRepository.requireCurrentUserId() != userId) return@collect
                        when (state) {
                            is PracticeCompletionState.Saving ->
                                showAttempt(state.completion.attempt, PracticeSummaryPresentation.SAVING)
                            is PracticeCompletionState.Saved ->
                                showAttempt(state.completion.attempt, PracticeSummaryPresentation.SAVED)
                            is PracticeCompletionState.SaveFailed -> {
                                showAttempt(
                                    state.completion.attempt,
                                    if (state.isSaving) PracticeSummaryPresentation.SAVING
                                    else PracticeSummaryPresentation.SAVE_FAILED
                                )
                                _uiState.update { it.copy(saveFailure = state.reason) }
                            }
                            PracticeCompletionState.Unavailable -> {
                                _uiState.update {
                                    PracticeSummaryUiState(
                                        presentation = PracticeSummaryPresentation.RESTORING,
                                        scenarioTitle = route?.scenarioTitle.defaultEmpty()
                                    )
                                }
                                val saved =
                                    historyRepository
                                        .getSessionDetail(attemptId = attemptId)
                                        .getOrThrow()
                                currentCoroutineContext().ensureActive()
                                check(authRepository.requireCurrentUserId() == userId)
                                showAttempt(saved, PracticeSummaryPresentation.SAVED)
                            }
                            else -> _uiState.update { it.copy(presentation = PracticeSummaryPresentation.FINALIZING) }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    showLoadFailure(
                        when (failure) {
                            is HistoryReadException -> failure.reason
                            else -> HistoryReadFailure.UNKNOWN
                        }
                    )
                }
            }
    }

    private fun showLoadFailure(reason: HistoryReadFailure) {
        _uiState.update {
            PracticeSummaryUiState(
                presentation = PracticeSummaryPresentation.UNAVAILABLE,
                scenarioTitle =
                    if (reason == HistoryReadFailure.ACCESS_DENIED) ""
                    else route?.scenarioTitle.defaultEmpty(),
                loadFailure = reason
            )
        }
    }

    private fun showAttempt(attempt: PracticeAttempt, presentation: PracticeSummaryPresentation) {
        check(attempt.attemptId == attemptId && attempt.practiceType == PracticeType.FREE_PRACTICE)
        _uiState.update {
            it.copy(
                presentation = presentation,
                scenarioTitle = route?.scenarioTitle.defaultEmpty(),
                sessionDescription = attempt.durationInSeconds.toDurationLabel(),
                messages = TranscriptMessageUiMapper.toMessages(attempt.transcripts),
                saveFailure = null,
                loadFailure = null
            )
        }
    }
}
