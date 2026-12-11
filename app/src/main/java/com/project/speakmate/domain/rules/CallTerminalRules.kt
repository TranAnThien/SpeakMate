package com.project.speakmate.domain.rules

import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.utils.extension.default

object CallTerminalRules {
    fun getOutcome(
        failure: CallFailure?,
        isUserEnd: Boolean,
        startedAtMillis: Long?,
        hasUserSpeech: Boolean
    ): CallOutcome =
        when {
            failure != null -> CallOutcome.FAILED
            isUserEnd && startedAtMillis != null && hasUserSpeech -> CallOutcome.COMPLETED
            else -> CallOutcome.CANCELLED
        }

    fun toTerminalState(
        previous: CallSessionState,
        failure: CallFailure?,
        outcome: CallOutcome,
        endedAtMillis: Long,
        hasUserSpeech: Boolean,
        hasInterimOnlySpeech: Boolean,
        assessmentAudioId: String?,
        assessmentAudioDurationMillis: Long?,
        isClosed: Boolean
    ): CallSessionState =
        CallSessionState(
            state = if (failure == null) CallState.ENDED else CallState.FAILED,
            startedAtMillis = previous.startedAtMillis,
            endedAtMillis = endedAtMillis,
            failure = failure,
            totalPausedMillis =
                previous.totalPausedMillis +
                    previous.pausedAtMillis
                        ?.let { pausedAt -> endedAtMillis - pausedAt }
                        .default(fallback = 0L)
                        .coerceAtLeast(0L),
            isClosed = isClosed,
            hasUserSpeech = hasUserSpeech,
            hasInterimOnlySpeech = hasInterimOnlySpeech,
            outcome = outcome,
            transcript = previous.transcript,
            assessmentAudioId = assessmentAudioId.takeIf { outcome == CallOutcome.COMPLETED },
            assessmentAudioDurationMillis = assessmentAudioDurationMillis.takeIf { outcome == CallOutcome.COMPLETED },
            hasReachedAssessmentAudioLimit = previous.hasReachedAssessmentAudioLimit,
            startedAtEpochMillis = previous.startedAtEpochMillis,
            hasMicrophoneRecoveryFailed = previous.hasMicrophoneRecoveryFailed,
            hasMicrophoneRecoveryExpired = previous.hasMicrophoneRecoveryExpired,
            hasReachedTranscriptLimit = previous.hasReachedTranscriptLimit
        )
}
