package com.project.speakmate.data.session

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechEvidenceTrackerTest {
    private val tracker = SpeechEvidenceTracker()

    @Test
    fun hasNoEvidenceBeforeAnySignal() {
        assertFalse(tracker.hasUserSpeech)
        assertFalse(tracker.isUserSpeaking)
    }

    @Test
    fun shortNoiseIsNotSpeech() {
        tracker.startSpeech(0L)
        tracker.endSpeech(300L)

        assertFalse(tracker.hasUserSpeech)
    }

    @Test
    fun speechSegmentsAccumulateToThreshold() {
        tracker.startSpeech(0L)
        tracker.endSpeech(300L)
        tracker.startSpeech(1_000L)
        tracker.endSpeech(1_300L)

        assertTrue(tracker.hasUserSpeech)
    }

    @Test
    fun repeatedStartKeepsFirstStart() {
        tracker.startSpeech(0L)
        tracker.startSpeech(500L)
        tracker.endSpeech(700L)

        assertTrue(tracker.hasUserSpeech)
        assertFalse(tracker.isUserSpeaking)
    }

    @Test
    fun endWithoutStartIsIgnored() {
        tracker.endSpeech(5_000L)

        assertFalse(tracker.hasUserSpeech)
    }

    @Test
    fun blankTranscriptIsNotEvidence() {
        tracker.recordUserTranscript(text = " \n ", isFinished = false)

        assertFalse(tracker.hasUserSpeech)
    }

    @Test
    fun userTranscriptIsEvidence() {
        tracker.recordUserTranscript(text = "Hi", isFinished = false)

        assertTrue(tracker.hasUserSpeech)
    }

    @Test
    fun interimTranscriptKeepsExistingEvidenceWithoutFinalSpeech() {
        tracker.recordUserTranscript(text = "A large", isFinished = false)

        assertTrue(tracker.hasUserSpeech)
        assertTrue(tracker.hasInterimOnlySpeech)
        assertFalse(tracker.hasFinalUserSpeech)
    }

    @Test
    fun finalTranscriptClearsInterimOnlySpeech() {
        tracker.recordUserTranscript(text = "A large", isFinished = false)
        tracker.recordUserTranscript(text = "A large latte", isFinished = true)

        assertTrue(tracker.hasFinalUserSpeech)
        assertFalse(tracker.hasInterimOnlySpeech)
    }

    @Test
    fun emptyFinalMarkerConfirmsPreviousInterimSpeech() {
        tracker.recordUserTranscript(text = "Hello", isFinished = false)
        tracker.recordUserTranscript(text = "", isFinished = true)

        assertTrue(tracker.hasFinalUserSpeech)
        assertFalse(tracker.hasInterimOnlySpeech)
    }

    @Test
    fun emptyFinalMarkerWithoutTranscriptDoesNotCreateSpeech() {
        tracker.recordUserTranscript(text = " ", isFinished = true)

        assertFalse(tracker.hasUserSpeech)
        assertFalse(tracker.hasFinalUserSpeech)
        assertFalse(tracker.hasInterimOnlySpeech)
    }

    @Test
    fun laterInterimTranscriptDoesNotEraseConfirmedSpeech() {
        tracker.recordUserTranscript(text = "Hello", isFinished = true)
        tracker.recordUserTranscript(text = "Another", isFinished = false)

        assertTrue(tracker.hasFinalUserSpeech)
        assertFalse(tracker.hasInterimOnlySpeech)
    }

    @Test
    fun audioAndModelEvidenceDoNotConfirmInterimText() {
        tracker.startSpeech(0L)
        tracker.endSpeech(1_000L)
        tracker.recordUserTranscript(text = "Hello", isFinished = false)
        tracker.recordModelTurn()

        assertTrue(tracker.hasUserSpeech)
        assertTrue(tracker.hasInterimOnlySpeech)
        assertFalse(tracker.hasFinalUserSpeech)
    }

    @Test
    fun modelTurnWithoutSpeechActivityIsNotEvidence() {
        tracker.recordModelTurn()

        assertFalse(tracker.hasUserSpeech)
    }

    @Test
    fun modelTurnAfterSpeechActivityIsEvidence() {
        tracker.startSpeech(0L)
        tracker.endSpeech(100L)
        tracker.recordModelTurn()

        assertTrue(tracker.hasUserSpeech)
    }
}
