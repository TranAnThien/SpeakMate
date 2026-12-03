package com.project.speakmate.domain.model

data class CallSessionState(
    val state: CallState = CallState.READY,
    val isMuted: Boolean = false,
    val isPlaying: Boolean = false,
    val isProcessing: Boolean = false,
    val isResuming: Boolean = false,
    val startedAtMillis: Long? = null,
    val pausedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
    val failure: CallFailure? = null,
    val totalPausedMillis: Long = 0L,
    val isClosed: Boolean = false,
    val isUserSpeaking: Boolean = false,
    val isAiInterrupted: Boolean = false,
    val hasUserSpeech: Boolean = false,
    val hasInterimOnlySpeech: Boolean = false,
    val outcome: CallOutcome? = null,
    val transcript: List<TranscriptMessage> = emptyList(),
    val interruption: CallInterruption? = null,
    val isFinalizing: Boolean = false,
    val pronunciation: PronunciationState = PronunciationState.IDLE,
    val assessmentAudioId: String? = null,
    val assessmentAudioDurationMillis: Long? = null,
    val hasReachedAssessmentAudioLimit: Boolean = false,
    val startedAtEpochMillis: Long? = null,
    val pronunciationText: String = "",
    val hasMicrophoneRecoveryFailed: Boolean = false,
    val hasMicrophoneRecoveryExpired: Boolean = false,
    val hasNetworkRecoveredWhilePaused: Boolean = false,
    val hasReachedTranscriptLimit: Boolean = false
) {
    val endedAtEpochMillis: Long?
        get() {
            val startedAt = startedAtMillis ?: return null
            val endedAt = endedAtMillis ?: return null
            val startedAtEpoch = startedAtEpochMillis ?: return null
            return startedAtEpoch + (endedAt - startedAt).coerceAtLeast(0L)
        }
}
