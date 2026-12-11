package com.project.speakmate.ui.call

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.domain.model.CompletedPractice
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.TrainingActivity
import com.project.speakmate.domain.model.TranscriptMessage
import com.project.speakmate.domain.repository.CallRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.rules.CallTimingRules
import com.project.speakmate.domain.rules.CallTranscriptRules
import com.project.speakmate.ui.call.state.CallActivityUiState
import com.project.speakmate.ui.call.state.CallDictionaryStatus
import com.project.speakmate.ui.call.state.CallDictionaryUiState
import com.project.speakmate.ui.call.state.CallDialog
import com.project.speakmate.ui.call.state.CallPresentation
import com.project.speakmate.ui.call.state.CallSessionUiState
import com.project.speakmate.ui.call.state.CallUiState
import com.project.speakmate.ui.call.state.MicrophonePermissionUiState
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState
import com.project.speakmate.utils.AppConstant
import com.project.speakmate.utils.extension.defaultEmpty
import com.project.speakmate.utils.extension.defaultFalse
import com.project.speakmate.utils.extension.toDurationLabel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CallViewModel
@Inject
constructor(
    private val repository: CallRepository,
    private val dictionaryManager: CallDictionaryManager,
    private val completionRepository: PracticeCompletionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CallUiState())

    private val currentDictionary = { _uiState.value.dictionary }
    private val updateDictionary: ((CallDictionaryUiState?) -> CallDictionaryUiState?) -> Unit = { transform ->
        _uiState.update { it.copy(dictionary = transform(it.dictionary)) }
    }
    val uiState: StateFlow<CallUiState> = _uiState.asStateFlow()
    val audioLevel: StateFlow<Float> = repository.audioLevel

    private var currentContext: CallActivityContext? = null
    private var hasProcessedCurrentSession: Boolean = false

    val durationLabel: StateFlow<String> =
        combine(
            repository.sessionState,
            flow {
                while (true) {
                    emit(Unit)
                    delay(AppConstant.MILLIS_PER_SECOND.toLong())
                }
            }
        ) { session, _ ->
            formatDuration(session)
        }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(),
                initialValue = 0L.toDurationLabel()
            )

    init {
        viewModelScope.launch {
            repository.sessionState.collect { session ->
                if (CallUiMapper.shouldComplete(session) && !hasProcessedCurrentSession) {
                    hasProcessedCurrentSession = true
                    completePractice(session)
                }
                _uiState.update { CallUiMapper.applySession(state = it, session = session) }
            }
        }

        viewModelScope.launch {
            repository.sessionState
                .map { it.transcript }
                .distinctUntilChanged()
                .collect { transcript ->
                    val messages = transcript.map(::toMessageUiState)
                    _uiState.update { it.copy(messages = messages) }
                }
        }
    }

    override fun onCleared() {
        if (!_uiState.value.hasHandedOffCompletion)
            _uiState.value.completionAttemptId?.let(completionRepository::releaseCompletion)
        repository.close()
        super.onCleared()
    }

    fun setForeground(isForeground: Boolean, isMicrophoneSettingsOpen: Boolean = false) {
        repository.setForeground(isForeground = isForeground, isMicrophoneSettingsOpen = isMicrophoneSettingsOpen)
        if (!isForeground) dismissEndConfirmation()
    }

    fun consumeStartReady(): Boolean {
        val state = _uiState.value
        val canStart =
            state.presentation == CallPresentation.READY && state.finishedSession == null ||
                state.presentation == CallPresentation.FAILED && !state.hasCompletionError
        if (!state.isStartReady || !canStart || state.microphonePermission != null || state.isExiting) return false
        return _uiState.compareAndSet(state, state.copy(isStartReady = false))
    }

    fun bindActivity(context: CallActivityContext, shouldSavePractice: Boolean = true) {
        currentContext = context
        val activity = toActivityUiState(context, shouldSavePractice)
        _uiState.update { if (it.activity == activity) it else it.copy(activity = activity) }
    }

    fun startCall() {
        val context = currentContext ?: return
        if (_uiState.value.isExiting ||
            (_uiState.value.presentation != CallPresentation.READY &&
                _uiState.value.presentation != CallPresentation.FAILED))
            return
        dictionaryManager.reset()
        if (!_uiState.value.hasHandedOffCompletion)
            _uiState.value.completionAttemptId?.let(completionRepository::releaseCompletion)
        hasProcessedCurrentSession = false
        _uiState.update {
            it.copy(
                microphonePermission = null,
                isSettingsUnavailableNoticeReady = false,
                session = CallSessionUiState(),
                sessionPresentation = CallUiMapper.getPresentation(repository.sessionState.value),
                isStartReady = false,
                dictionary = null,
                messages = emptyList(),
                transcriptHintWord = null,
                isTranscriptVisible = false,
                hasCompletionError = false,
                activeDialog = null,
                isFinishedSessionReady = false,
                hasConsumedExit = false,
                hasHandedOffCompletion = false,
                finishedSession = null,
                completionAttemptId = null
            )
        }
        repository.startCall(context)
    }

    fun handoffCompletion(): Boolean {
        val state = _uiState.value
        if (state.hasHandedOffCompletion || state.completionAttemptId == null || state.isExiting) return false
        return _uiState.compareAndSet(state, state.copy(hasHandedOffCompletion = true))
    }

    fun consumeFinishedSession(): CallSessionState? {
        val state = _uiState.value
        val session = state.finishedSession ?: return null
        if (!state.isFinishedSessionReady || state.isExiting) return null
        return if (_uiState.compareAndSet(state, state.copy(isFinishedSessionReady = false))) session else null
    }

    fun consumeExit(): Boolean {
        val state = _uiState.value
        if (!state.isExitReady || state.hasConsumedExit) return false
        return _uiState.compareAndSet(state, state.copy(isExitReady = false, hasConsumedExit = true))
    }

    fun showTitle() {
        _uiState.update { it.copy(activeDialog = CallDialog.Title) }
    }

    fun hideTitle() {
        _uiState.update { if (it.activeDialog == CallDialog.Title) it.copy(activeDialog = null) else it }
    }

    fun dismissDialog() {
        _uiState.update { if (it.activeDialog != null) it.copy(activeDialog = null) else it }
    }

    fun retry() {
        val state = _uiState.value
        if (state.isExiting) return
        if (state.hasCompletionError) {
            retryCompletion()
        } else if (state.presentation == CallPresentation.FAILED) {
            _uiState.update { it.copy(isStartReady = true) }
        }
    }

    fun retryCompletion() {
        val session = _uiState.value.finishedSession ?: return
        if (!_uiState.value.hasCompletionError) return
        _uiState.update { it.copy(hasCompletionError = false) }
        completePractice(session)
    }

    fun openTranscript() {
        _uiState.update { it.copy(isTranscriptVisible = currentContext != null && it.isTranscriptAvailable) }
    }

    fun closeTranscript() {
        dictionaryManager.cancelLookup()
        _uiState.update { it.copy(isTranscriptVisible = false, dictionary = null, transcriptHintWord = null) }
    }

    fun showTranscriptWordHint(word: String) {
        _uiState.update {
            if (it.isTranscriptVisible) it.copy(transcriptHintWord = word) else it
        }
    }

    fun selectWord(messageId: String, selectionStart: Int, word: String) {
        val message = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        val session = repository.sessionState.value
        if (session.isFinalizing || session.state != CallState.ACTIVE && session.state != CallState.PAUSED) return
        if (!_uiState.value.isTranscriptAvailable ||
            !CallTranscriptRules.isValidSelection(message.text, selectionStart, word))
            return
        _uiState.update { it.copy(transcriptHintWord = null) }
        dictionaryManager.selectWord(
            scope = viewModelScope,
            message = message,
            selectionStart = selectionStart,
            word = word,
            updateDictionary = updateDictionary
        )
    }

    fun saveDictionaryWord() = dictionaryManager.saveWord(
        scope = viewModelScope,
        currentDictionary = currentDictionary,
        updateDictionary = updateDictionary
    )

    fun closeDictionary() = dictionaryManager.close(updateDictionary)

    fun retryLookup() {
        val currentDict = currentDictionary() ?: return
        if (currentDict.status != CallDictionaryStatus.ERROR) return
        selectWord(
            messageId = currentDict.messageId,
            selectionStart = currentDict.selectionStart,
            word = currentDict.word
        )
    }

    fun playDictionaryWord() = dictionaryManager.playWord(currentDictionary, updateDictionary)

    fun stopDictionaryWord() = dictionaryManager.stopWord()

    fun showMicrophonePermission(isDenied: Boolean) {
        _uiState.update { it.copy(microphonePermission = MicrophonePermissionUiState(isDenied = isDenied)) }
    }

    fun dismissMicrophonePermission() {
        _uiState.update { it.copy(microphonePermission = null) }
    }

    fun showMicrophoneRecheckFailed() {
        _uiState.update {
            it.copy(
                microphonePermission = MicrophonePermissionUiState(
                    isDenied = true,
                    hasRecheckFailed = true
                )
            )
        }
    }

    fun showSettingsUnavailableNotice() {
        _uiState.update {
            it.copy(
                isSettingsUnavailableNoticeReady = true,
                microphonePermission = it.microphonePermission?.copy(hasSettingsLaunchFailed = true)
            )
        }
    }

    fun consumeSettingsUnavailableNotice(): Boolean {
        val state = _uiState.value
        if (!state.isSettingsUnavailableNoticeReady) return false
        return _uiState.compareAndSet(state, state.copy(isSettingsUnavailableNoticeReady = false))
    }

    fun toggleMute() {
        repository.toggleMute()
    }

    fun requestEndCall() {
        if (_uiState.value.hasCompletionError) {
            exitCall()
            return
        }
        val session = repository.sessionState.value
        if (session.isFinalizing) return

        when (session.state) {
            CallState.READY -> {
                repository.endCall()
                exitCall()
            }
            CallState.FAILED -> exitCall()
            CallState.CALLING -> repository.endCall()
            CallState.ACTIVE,
            CallState.PAUSED -> {
                _uiState.update { it.copy(activeDialog = CallDialog.EndConfirmation) }
            }

            else -> Unit
        }
    }

    fun confirmEndCall() {
        dismissEndConfirmation()
        repository.endCall()
    }

    fun dismissEndConfirmation() {
        _uiState.update { if (it.activeDialog == CallDialog.EndConfirmation) it.copy(activeDialog = null) else it }
    }

    fun resumeCall() {
        repository.resumeCall()
    }

    fun exitCall() {
        if (_uiState.value.isExiting) return

        _uiState.update {
            it.copy(microphonePermission = null, isExiting = true, isExitReady = repository.sessionState.value.isClosed)
        }

        repository.close()
    }

    private fun completePractice(session: CallSessionState) {
        val context = currentContext ?: return
        if (!_uiState.value.activity.shouldSavePractice || context is CallActivityContext.Assessment) return
        val attemptId =
            try {
                completionRepository.completePractice(CompletedPractice(context, session))
            } catch (_: Exception) {
                null
            }
        if (attemptId == null) {
            if (session.outcome == CallOutcome.COMPLETED) _uiState.update { it.copy(hasCompletionError = true) }
            return
        }
        _uiState.update { it.copy(completionAttemptId = attemptId, hasCompletionError = false) }
    }

    private fun toActivityUiState(context: CallActivityContext, shouldSavePractice: Boolean): CallActivityUiState {
        val assessmentContext = context as? CallActivityContext.Assessment
        val trainingContext = context as? CallActivityContext.Training
        return CallActivityUiState(
            type = context.activityType,
            title = context.scenario.name,
            index =
                assessmentContext?.step
                    ?: (trainingContext?.activityScenario?.activity as? TrainingActivity.UnitActivity)
                        ?.unitIndex
                        ?.plus(1),
            goalNumber = trainingContext?.goalNumber,
            goalTitle = trainingContext?.goalTitle.defaultEmpty(),
            isReplay = trainingContext?.isReplay.defaultFalse(),
            level = assessmentContext?.targetLevel,
            role = assessmentContext?.role,
            shouldSavePractice = shouldSavePractice
        )
    }

    private fun toMessageUiState(message: TranscriptMessage): TranscriptMessageUiState =
        TranscriptMessageUiState(
            id = message.messageId,
            text = message.content,
            isUser = message.senderType == SenderType.USER,
            isInterrupted = message.isInterrupted,
            isPartial = !message.isFinal
        )

    private fun formatDuration(session: CallSessionState): String {
        val durationMillis =
            CallTimingRules.getDurationMillis(session, SystemClock.elapsedRealtime()) ?: return 0L.toDurationLabel()
        val seconds = durationMillis / AppConstant.MILLIS_PER_SECOND

        return seconds.toDurationLabel()
    }
}
