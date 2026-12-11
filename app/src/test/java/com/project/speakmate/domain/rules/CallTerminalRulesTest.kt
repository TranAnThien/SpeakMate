package com.project.speakmate.domain.rules

import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.domain.model.CallInterruption
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.TranscriptMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallTerminalRulesTest {
    @Test
    fun outcomeIsFailedWhenAnyFailureExists() {
        assertEquals(
            CallOutcome.FAILED,
            CallTerminalRules.getOutcome(
                failure = CallFailure.NETWORK,
                isUserEnd = true,
                startedAtMillis = 100L,
                hasUserSpeech = true
            )
        )
    }

    @Test
    fun outcomeIsCompletedOnlyForUserEndedStartedCallWithUserSpeech() {
        assertEquals(
            CallOutcome.COMPLETED,
            CallTerminalRules.getOutcome(
                failure = null,
                isUserEnd = true,
                startedAtMillis = 100L,
                hasUserSpeech = true
            )
        )
        assertEquals(
            CallOutcome.CANCELLED,
            CallTerminalRules.getOutcome(
                failure = null,
                isUserEnd = false,
                startedAtMillis = 100L,
                hasUserSpeech = true
            )
        )
        assertEquals(
            CallOutcome.CANCELLED,
            CallTerminalRules.getOutcome(
                failure = null,
                isUserEnd = true,
                startedAtMillis = null,
                hasUserSpeech = true
            )
        )
        assertEquals(
            CallOutcome.CANCELLED,
            CallTerminalRules.getOutcome(
                failure = null,
                isUserEnd = true,
                startedAtMillis = 100L,
                hasUserSpeech = false
            )
        )
    }

    @Test
    fun terminalStatePreservesDurableFieldsAndResetsActiveFields() {
        val transcript = listOf(
            TranscriptMessage("m1", SenderType.USER, "Hello", 0, isFinal = true, isInterrupted = false)
        )
        val previous =
            CallSessionState(
                state = CallState.PAUSED,
                isMuted = true,
                isPlaying = true,
                isProcessing = true,
                isResuming = true,
                startedAtMillis = 1_000L,
                pausedAtMillis = 5_000L,
                totalPausedMillis = 2_000L,
                isUserSpeaking = true,
                isAiInterrupted = true,
                transcript = transcript,
                interruption = CallInterruption.NETWORK,
                isFinalizing = true,
                pronunciation = PronunciationState.PLAYING,
                hasReachedAssessmentAudioLimit = true,
                startedAtEpochMillis = 90_000L,
                pronunciationText = "hello",
                hasMicrophoneRecoveryFailed = true,
                hasMicrophoneRecoveryExpired = true,
                hasNetworkRecoveredWhilePaused = true,
                hasReachedTranscriptLimit = true
            )
        val terminal =
            CallTerminalRules.toTerminalState(
                previous = previous,
                failure = null,
                outcome = CallOutcome.COMPLETED,
                endedAtMillis = 8_000L,
                hasUserSpeech = true,
                hasInterimOnlySpeech = false,
                assessmentAudioId = "audio-1",
                assessmentAudioDurationMillis = 4_000L,
                isClosed = true
            )
        assertEquals(CallState.ENDED, terminal.state)
        assertNull(terminal.failure)
        assertEquals(CallOutcome.COMPLETED, terminal.outcome)
        assertEquals(1_000L, terminal.startedAtMillis)
        assertEquals(90_000L, terminal.startedAtEpochMillis)
        assertEquals(8_000L, terminal.endedAtMillis)
        assertEquals(5_000L, terminal.totalPausedMillis)
        assertEquals("audio-1", terminal.assessmentAudioId)
        assertEquals(4_000L, terminal.assessmentAudioDurationMillis)
        assertEquals(transcript, terminal.transcript)
        assertTrue(terminal.isClosed)
        assertTrue(terminal.hasUserSpeech)
        assertFalse(terminal.hasInterimOnlySpeech)
        assertTrue(terminal.hasReachedAssessmentAudioLimit)
        assertTrue(terminal.hasMicrophoneRecoveryFailed)
        assertTrue(terminal.hasMicrophoneRecoveryExpired)
        assertTrue(terminal.hasReachedTranscriptLimit)
        assertFalse(terminal.isMuted)
        assertFalse(terminal.isPlaying)
        assertFalse(terminal.isProcessing)
        assertFalse(terminal.isResuming)
        assertNull(terminal.pausedAtMillis)
        assertFalse(terminal.isUserSpeaking)
        assertFalse(terminal.isAiInterrupted)
        assertNull(terminal.interruption)
        assertFalse(terminal.isFinalizing)
        assertEquals(PronunciationState.IDLE, terminal.pronunciation)
        assertEquals("", terminal.pronunciationText)
        assertFalse(terminal.hasNetworkRecoveredWhilePaused)
    }

    @Test
    fun nonCompletedOutcomeOmitsAudioEvidenceAndSetsFailedStateOnFailure() {
        val terminal =
            CallTerminalRules.toTerminalState(
                previous = CallSessionState(startedAtMillis = 100L),
                failure = CallFailure.AUDIO,
                outcome = CallOutcome.FAILED,
                endedAtMillis = 500L,
                hasUserSpeech = false,
                hasInterimOnlySpeech = true,
                assessmentAudioId = "audio-1",
                assessmentAudioDurationMillis = 400L,
                isClosed = false
            )
        assertEquals(CallState.FAILED, terminal.state)
        assertEquals(CallFailure.AUDIO, terminal.failure)
        assertEquals(CallOutcome.FAILED, terminal.outcome)
        assertNull(terminal.assessmentAudioId)
        assertNull(terminal.assessmentAudioDurationMillis)
        assertTrue(terminal.hasInterimOnlySpeech)
    }
}
