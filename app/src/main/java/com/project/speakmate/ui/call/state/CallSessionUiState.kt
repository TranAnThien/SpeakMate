package com.project.speakmate.ui.call.state

import androidx.compose.runtime.Immutable
import com.project.speakmate.domain.model.CallFailure

@Immutable
data class CallSessionUiState(
    val hasUserSpeech: Boolean = false,
    val hasInterimOnlySpeech: Boolean = false,
    val hasReachedTranscriptLimit: Boolean = false,
    val isMuted: Boolean = false,
    val isResuming: Boolean = false,
    val hasCallStarted: Boolean = false,
    val hasNetworkRecoveredWhilePaused: Boolean = false,
    val hasMicrophoneRecoveryFailed: Boolean = false,
    val hasMicrophoneRecoveryExpired: Boolean = false,
    val failure: CallFailure? = null
)
