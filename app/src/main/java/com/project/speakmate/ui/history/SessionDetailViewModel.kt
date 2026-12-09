package com.project.speakmate.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.project.speakmate.app.AppRoute
import com.project.speakmate.domain.model.HistoryReadException
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TranscriptMessage
import com.project.speakmate.domain.model.durationInSeconds
import com.project.speakmate.domain.repository.AuthRepository
import com.project.speakmate.domain.repository.HistoryRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.repository.PracticeRepository
import com.project.speakmate.domain.repository.TrainingRepository
import com.project.speakmate.domain.rules.PracticeHistoryRules
import com.project.speakmate.ui.components.assessment.AssessmentCriteriaUiMapper
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiMapper
import com.project.speakmate.ui.history.state.SessionActionUiState
import com.project.speakmate.ui.history.state.SessionDetailPresentation
import com.project.speakmate.ui.history.state.SessionDetailUiState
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@HiltViewModel
class SessionDetailViewModel
@Inject
constructor(
    savedStateHandle: SavedStateHandle,
    private val historyRepository: HistoryRepository,
    private val practiceRepository: PracticeRepository,
    private val completionRepository: PracticeCompletionRepository,
    private val trainingRepository: TrainingRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    companion object {
        private const val CONTENT_TIMEOUT_MILLIS = 3_000L
    }

    private val route =
        try {
            savedStateHandle.toRoute<AppRoute.SessionDetail>()
        } catch (_: IllegalArgumentException) {
            AppRoute.SessionDetail(attemptId = "")
        }
    private val attemptId = route.attemptId
    private val _uiState = MutableStateFlow(SessionDetailUiState())
    val uiState: StateFlow<SessionDetailUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null
    private var messagesJob: Job? = null
    private var metadataJob: Job? = null
    private var currentUserId: String? = null
    private var revision = 0L
    private var wasTemporary = route.isPending
    private var wasSaveConfirmed = false
    private var wasDiscarded = false

    init {
        loadSessionDetail()
    }

    override fun onCleared() {
        completionRepository.releaseCompletion(attemptId)
        super.onCleared()
    }

    fun loadSessionDetail() {
        loadJob?.cancel()
        messagesJob?.cancel()
        metadataJob?.cancel()
        revision++
        loadJob =
            viewModelScope.launch {
                try {
                    require(attemptId.isNotBlank() && !attemptId.contains('/'))
                    authRepository.observeSignedInUserId().distinctUntilChanged().collectLatest { uid ->
                        if (uid != currentUserId) {
                            revision++
                            wasSaveConfirmed = false
                            wasDiscarded = false
                            messagesJob?.cancel()
                            metadataJob?.cancel()
                            _uiState.value = SessionDetailUiState()
                        }
                        currentUserId = uid
                        if (uid == null) {
                            _uiState.value =
                                SessionDetailUiState(
                                    presentation = SessionDetailPresentation.LOAD_ERROR,
                                    loadFailure = HistoryReadFailure.ACCESS_DENIED
                                )
                            return@collectLatest
                        }
                        completionRepository.observeCompletion(attemptId).collectLatest { state ->
                            check(authRepository.requireCurrentUserId() == uid)
                            revision++
                            messagesJob?.cancel()
                            metadataJob?.cancel()
                            when (state) {
                                is PracticeCompletionState.Saving ->
                                    showTemporary(
                                        completion = state.completion,
                                        uid = uid,
                                        status = PracticeCompletionStatus.SAVING
                                    )
                                is PracticeCompletionState.SaveFailed -> {
                                    showTemporary(
                                        completion = state.completion,
                                        uid = uid,
                                        status =
                                            if (state.isSaving) PracticeCompletionStatus.SAVING
                                            else PracticeCompletionStatus.SAVE_FAILED
                                    )
                                    _uiState.update {
                                        it.copy(
                                            saveFailure = state.reason,
                                            isCheckingSameAttempt = state.isSaving
                                        )
                                    }
                                }
                                is PracticeCompletionState.Saved -> {
                                    wasSaveConfirmed = true
                                    if (_uiState.value.isTemporary || _uiState.value.result == null)
                                        showTemporary(
                                            completion = state.completion,
                                            uid = uid,
                                            status = PracticeCompletionStatus.SAVING
                                        )
                                    _uiState.update {
                                        it.copy(
                                            isSaved = true,
                                            isSaveConfirmed = true,
                                            isCheckingSameAttempt = false
                                        )
                                    }
                                    loadPersisted(uid)
                                }
                                PracticeCompletionState.Unavailable -> {
                                    if (wasDiscarded) return@collectLatest
                                    if (_uiState.value.isTemporary) _uiState.value = SessionDetailUiState()
                                    loadPersisted(uid)
                                }
                                PracticeCompletionState.Grading,
                                PracticeCompletionState.RetryingGrading ->
                                    _uiState.update {
                                        if (it.result != null)
                                            it.copy(hasSavedRefreshError = false, isTranscriptLoading = false)
                                        else
                                            SessionDetailUiState(
                                                presentation = SessionDetailPresentation.LOADING,
                                                isTemporary = wasTemporary,
                                                pendingStatus = PracticeCompletionStatus.GRADING
                                            )
                                    }
                                is PracticeCompletionState.AwaitingGrading -> {
                                    wasTemporary = true
                                    _uiState.update {
                                        SessionDetailUiState(
                                            presentation = SessionDetailPresentation.COMPLETED,
                                            title = it.title,
                                            practiceType = it.practiceType,
                                            startedAtMillis = it.startedAtMillis,
                                            duration = it.duration,
                                            isTemporary = true,
                                            hasPendingContent = false,
                                            pendingStatus = PracticeCompletionStatus.AWAITING_GRADING
                                        )
                                    }
                                }
                            }
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    revision++
                    messagesJob?.cancel()
                    metadataJob?.cancel()
                    _uiState.update {
                        if (it.result != null &&
                            runCatching { authRepository.requireCurrentUserId() }.getOrNull() == currentUserId)
                            it.copy(hasSavedRefreshError = true, isTranscriptLoading = false)
                        else SessionDetailUiState(presentation = SessionDetailPresentation.LOAD_ERROR)
                    }
                }
            }
    }

    fun retry() {
        loadSessionDetail()
    }

    fun retryTranscript() {
        val uid = currentUserId ?: return
        if (!_uiState.value.isTemporary &&
            _uiState.value.result != null &&
            runCatching { authRepository.requireCurrentUserId() }.getOrNull() == uid)
            loadMessages(uid, revision)
    }

    fun retryGrading() {
        if (_uiState.value.pendingStatus == PracticeCompletionStatus.AWAITING_GRADING)
            completionRepository.retryGrading(attemptId)
    }

    fun saveUnassessed() {
        if (_uiState.value.pendingStatus == PracticeCompletionStatus.AWAITING_GRADING)
            completionRepository.saveUnassessed(attemptId)
    }

    fun retrySave() {
        if (_uiState.value.pendingStatus == PracticeCompletionStatus.SAVE_FAILED && _uiState.value.canRetrySave)
            completionRepository.retrySave(attemptId)
    }

    fun requestDiscard() {
        val status = _uiState.value.pendingStatus
        if (status == PracticeCompletionStatus.SAVE_FAILED || status == PracticeCompletionStatus.AWAITING_GRADING) {
            _uiState.update { it.copy(isDiscardConfirmationVisible = true) }
        }
    }

    fun cancelDiscard() {
        _uiState.update { it.copy(isDiscardConfirmationVisible = false) }
    }

    fun confirmDiscard() {
        val status = _uiState.value.pendingStatus
        if (status != PracticeCompletionStatus.SAVE_FAILED && status != PracticeCompletionStatus.AWAITING_GRADING) {
            return
        }
        wasDiscarded = true
        _uiState.update { it.copy(isDiscardConfirmationVisible = false, pendingNavigateBack = true) }
        completionRepository.discardCompletion(attemptId)
    }

    fun consumePendingNavigateBack(): Boolean {
        while (true) {
            val current = _uiState.value
            if (!current.pendingNavigateBack) return false
            if (_uiState.compareAndSet(current, current.copy(pendingNavigateBack = false))) {
                return true
            }
        }
    }

    private fun showTemporary(completion: PracticeCompletion, uid: String, status: PracticeCompletionStatus) {
        check(completion.attempt.attemptId == attemptId)
        wasTemporary = true
        messagesJob?.cancel()
        metadataJob?.cancel()
        revision++
        val actions =
            completion.training?.requiredActions.defaultEmpty()
                .associate { it.requiredActionId to it.description } + completion.attempt.requiredActionDescriptions
        val state = toDetailUiState(completion.attempt, actions)
        val resolvedTitle =
            completion.scenarioTitle
                .ifBlank { completion.training?.scenario?.name.defaultEmpty() }
                .ifBlank { _uiState.value.title }
        _uiState.value =
            state.copy(
                title = resolvedTitle,
                messages = toMessageUiState(completion.attempt.transcripts),
                isTemporary = true,
                isTranscriptTemporary = true,
                pendingStatus = status
            )
        resolveContent(attempt = completion.attempt, uid = uid, request = revision, knownActions = actions)
    }

    private suspend fun loadPersisted(uid: String) {
        try {
            val attempt = historyRepository.getPracticeAttempt(attemptId = attemptId, requireServer = true).getOrThrow()
            currentCoroutineContext().ensureActive()
            check(authRepository.requireCurrentUserId() == uid && attempt.attemptId == attemptId)
            revision++
            metadataJob?.cancel()
            val previous = _uiState.value
            val actions = previous.requiredActions.filter { it.text.isNotBlank() }
                .associate { it.id to it.text } + attempt.requiredActionDescriptions
            _uiState.value =
                toDetailUiState(attempt, actions)
                    .copy(
                        title = previous.title,
                        messages = previous.messages,
                        isSaved = true,
                        isSaveConfirmed = wasSaveConfirmed,
                        isTranscriptLoading = true,
                        isTranscriptTemporary = previous.isTemporary || previous.isTranscriptTemporary
                    )
            resolveContent(attempt = attempt, uid = uid, request = revision, knownActions = actions)
            loadMessages(uid, revision)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            currentCoroutineContext().ensureActive()
            val currentUid =
                try {
                    authRepository.requireCurrentUserId()
                } catch (_: IllegalStateException) {
                    null
                }
            if (currentUid != uid) return
            val reason = (failure as? HistoryReadException)?.reason
            if (reason == HistoryReadFailure.NOT_FOUND && wasTemporary) {
                messagesJob?.cancel()
                metadataJob?.cancel()
                revision++
                _uiState.value =
                    SessionDetailUiState(
                        presentation = SessionDetailPresentation.PENDING_UNAVAILABLE,
                        loadFailure = reason
                    )
            } else if (reason == HistoryReadFailure.NOT_FOUND || reason == HistoryReadFailure.ACCESS_DENIED) {
                messagesJob?.cancel()
                metadataJob?.cancel()
                revision++
                _uiState.value =
                    SessionDetailUiState(presentation = SessionDetailPresentation.LOAD_ERROR, loadFailure = reason)
            } else if (_uiState.value.result != null)
                _uiState.update { it.copy(hasSavedRefreshError = true, isTranscriptLoading = false) }
            else
                _uiState.update {
                    SessionDetailUiState(presentation = SessionDetailPresentation.LOAD_ERROR, loadFailure = reason)
                }
        }
    }

    private fun loadMessages(uid: String, request: Long) {
        messagesJob?.cancel()
        _uiState.update { it.copy(isTranscriptLoading = true) }
        messagesJob =
            viewModelScope.launch {
                try {
                    val messages =
                        historyRepository.getSessionMessages(attemptId = attemptId, requireServer = true).getOrThrow()
                    ensureActive()
                    if (request != revision || authRepository.requireCurrentUserId() != uid) return@launch
                    _uiState.update {
                        it.copy(
                            presentation = SessionDetailPresentation.COMPLETED,
                            messages = toMessageUiState(messages),
                            isTranscriptLoading = false,
                            isTranscriptTemporary = false,
                            transcriptFailure = null
                        )
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    if (request == revision && runCatching { authRepository.requireCurrentUserId() }.getOrNull() == uid)
                        _uiState.update {
                            it.copy(
                                presentation = SessionDetailPresentation.TRANSCRIPT_ERROR,
                                isTranscriptLoading = false,
                                transcriptFailure = (failure as? HistoryReadException)?.reason
                            )
                        }
                }
            }
    }

    private fun resolveContent(
        attempt: PracticeAttempt,
        uid: String,
        request: Long,
        knownActions: Map<String, String>
    ) {
        metadataJob?.cancel()
        metadataJob =
            viewModelScope.launch {
                val title =
                    try {
                        withTimeoutOrNull(CONTENT_TIMEOUT_MILLIS) {
                            practiceRepository.getScenario(attempt.scenarioId).getOrThrow().name
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                ensureActive()
                if (request != revision || runCatching { authRepository.requireCurrentUserId() }.getOrNull() != uid)
                    return@launch
                if (!title.isNullOrBlank()) _uiState.update { it.copy(title = title) }
                if (knownActions.keys.containsAll(attempt.requiredActionResults.keys)) return@launch
                val paths =
                    SpeakingLevel.entries
                        .filter { it != SpeakingLevel.NOT_ASSESSED }
                        .map { level ->
                            try {
                                withTimeoutOrNull(CONTENT_TIMEOUT_MILLIS) {
                                    trainingRepository.getTrainingPath(level).getOrThrow()
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                null
                            }
                        }
                ensureActive()
                if (paths.any { it == null } ||
                    request != revision ||
                    runCatching { authRepository.requireCurrentUserId() }.getOrNull() != uid)
                    return@launch
                val descriptions =
                    PracticeHistoryRules.getActionDescriptions(
                        scenarioId = attempt.scenarioId,
                        practiceType = attempt.practiceType,
                        paths = paths.filterNotNull()
                    ) + knownActions
                _uiState.update {
                    it.copy(
                        requiredActions =
                            it.requiredActions.map { action ->
                                action.copy(text = descriptions[action.id].defaultEmpty())
                            }
                    )
                }
            }
    }

    private fun toDetailUiState(attempt: PracticeAttempt, actions: Map<String, String>): SessionDetailUiState {
        return SessionDetailUiState(
            presentation = SessionDetailPresentation.COMPLETED,
            practiceType = attempt.practiceType,
            startedAtMillis = attempt.startedAt.time,
            duration = attempt.durationInSeconds.toDurationLabel(),
            result = HistoryResultMapper.toPresentation(attempt.result, attempt.practiceType),
            isAssessed = attempt.result != null,
            feedbackSummary = attempt.feedbackSummary.takeIf { attempt.result != null },
            requiredActions =
                attempt.requiredActionResults.map { (id, passed) ->
                    SessionActionUiState(id = id, text = actions[id].defaultEmpty(), isCompleted = passed)
                },
            criteria = AssessmentCriteriaUiMapper.toCriteria(attempt.criteriaResult)
        )
    }

    private fun toMessageUiState(messages: List<TranscriptMessage>) = TranscriptMessageUiMapper.toMessages(messages)
}
