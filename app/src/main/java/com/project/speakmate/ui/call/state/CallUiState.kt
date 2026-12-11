package com.project.speakmate.ui.call.state

import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.ui.components.transcript.TranscriptMessageUiState

data class CallUiState(
    val sessionPresentation: CallPresentation = CallPresentation.READY,
    val session: CallSessionUiState = CallSessionUiState(),
    val isStartReady: Boolean = true,
    val activeDialog: CallDialog? = null,
    val isTranscriptVisible: Boolean = false,
    val messages: List<TranscriptMessageUiState> = emptyList(),
    val transcriptHintWord: String? = null,
    val dictionary: CallDictionaryUiState? = null,
    val microphonePermission: MicrophonePermissionUiState? = null,
    val isSettingsUnavailableNoticeReady: Boolean = false,
    val isExiting: Boolean = false,
    val isExitReady: Boolean = false,
    val finishedSession: CallSessionState? = null,
    val completionAttemptId: String? = null,
    val hasCompletionError: Boolean = false,
    val activity: CallActivityUiState = CallActivityUiState(),
    val isFinishedSessionReady: Boolean = false,
    val hasConsumedExit: Boolean = false,
    val hasHandedOffCompletion: Boolean = false
) {
    val presentation: CallPresentation
        get() = if (hasCompletionError) CallPresentation.FAILED else sessionPresentation

    val isTranscriptAvailable: Boolean
        get() = activity.type.isTranscriptAvailable
}
