package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.project.speakmate.domain.model.HistoryReadException
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.TranscriptMessage
import com.project.speakmate.domain.repository.HistoryRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.practice.state.PracticeSummaryPresentation
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeSummaryViewModelTest {
    companion object {
        private const val ATTEMPT_ID = "attempt-1"
        private const val ATTEMPT_ID_KEY = "attemptId"
        private const val SCENARIO_TITLE_KEY = "scenarioTitle"
        private const val SCENARIO_ID = "coffee"
        private const val SCENARIO_TITLE = "Coffee practice"
        private const val MESSAGE_ID = "message-1"
        private const val MESSAGE_CONTENT = "A coffee please"
        private const val INVALID_ATTEMPT_ID = "invalid/attempt"
        private const val OTHER_ATTEMPT_ID = "attempt-2"
    }

    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val store = ViewModelStore()
    private val history = mockk<HistoryRepository>()
    private val completion = mockk<PracticeCompletionRepository>(relaxed = true)
    private val auth = FakeAuthRepository()
    private val completionState = MutableStateFlow<PracticeCompletionState>(PracticeCompletionState.Unavailable)

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun restoringWaitsForTheServerBeforeExposingTheSavedTranscript() = runTest {
        val gate = CompletableDeferred<PracticeAttempt>()
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } coAnswers {
            Result.success(gate.await())
        }
        val viewModel = createViewModel()
        assertEquals(PracticeSummaryPresentation.RESTORING, viewModel.uiState.value.presentation)
        assertNull(viewModel.openTranscript())
        assertTrue(viewModel.uiState.value.messages.isEmpty())
        gate.complete(attempt())
        runCurrent()
        assertEquals(PracticeSummaryPresentation.SAVED, viewModel.uiState.value.presentation)
        assertEquals(ATTEMPT_ID, viewModel.openTranscript())
        assertEquals(SCENARIO_TITLE, viewModel.uiState.value.scenarioTitle)
        assertEquals(MESSAGE_CONTENT, viewModel.uiState.value.messages.single().text)
        coVerify(exactly = 1) { history.getSessionDetail(attemptId = ATTEMPT_ID) }
    }

    @Test
    fun networkFailureKeepsReloadAvailable() = runTest {
        assertLoadFailure(reason = HistoryReadFailure.NETWORK, canReload = true)
    }

    @Test
    fun missingSessionDisablesReload() = runTest {
        assertLoadFailure(reason = HistoryReadFailure.NOT_FOUND, canReload = false)
    }

    @Test
    fun deniedReadDisablesReload() = runTest {
        assertLoadFailure(reason = HistoryReadFailure.ACCESS_DENIED, canReload = false)
    }

    @Test
    fun invalidSessionDataDisablesReload() = runTest {
        assertLoadFailure(reason = HistoryReadFailure.INVALID_DATA, canReload = false)
    }

    @Test
    fun unknownFailureKeepsTheApprovedGenericReloadFallback() = runTest {
        assertLoadFailure(reason = HistoryReadFailure.UNKNOWN, canReload = true)
    }

    @Test
    fun unexpectedFailureUsesTheGenericFallback() = runTest {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } throws
            IllegalStateException()
        val state = createViewModel().uiState.value
        assertEquals(PracticeSummaryPresentation.UNAVAILABLE, state.presentation)
        assertEquals(HistoryReadFailure.UNKNOWN, state.loadFailure)
        assertTrue(state.canReload)
    }

    @Test
    fun invalidRouteNeverReadsOrRetriesTheSession() = runTest {
        for (attemptId in listOf("", " ", INVALID_ATTEMPT_ID)) {
            val viewModel = createViewModel(attemptId)
            assertEquals(HistoryReadFailure.INVALID_DATA, viewModel.uiState.value.loadFailure)
            assertFalse(viewModel.uiState.value.canReload)
            viewModel.retry()
        }
        coVerify(exactly = 0) { history.getSessionDetail(any()) }
        verify(exactly = 0) { completion.observeCompletion(any()) }
    }

    @Test
    fun missingRouteArgumentsShowInvalidSessionWithoutRepositoryAccess() = runTest {
        val viewModel = createViewModel(arguments = SavedStateHandle())
        assertEquals(HistoryReadFailure.INVALID_DATA, viewModel.uiState.value.loadFailure)
        assertFalse(viewModel.uiState.value.canReload)
        coVerify(exactly = 0) { history.getSessionDetail(any()) }
    }

    @Test
    fun retryClearsTheFailureAndIgnoresRepeatedTapsWhileLoading() = runTest {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
            Result.failure(HistoryReadException(HistoryReadFailure.NETWORK))
        val viewModel = createViewModel()
        val gate = CompletableDeferred<PracticeAttempt>()
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } coAnswers {
            Result.success(gate.await())
        }
        viewModel.retry()
        viewModel.retry()
        assertEquals(PracticeSummaryPresentation.RESTORING, viewModel.uiState.value.presentation)
        assertNull(viewModel.uiState.value.loadFailure)
        gate.complete(attempt())
        runCurrent()
        assertEquals(PracticeSummaryPresentation.SAVED, viewModel.uiState.value.presentation)
        assertNull(viewModel.uiState.value.loadFailure)
        assertFalse(viewModel.uiState.value.canReload)
        coVerify(exactly = 2) { history.getSessionDetail(attemptId = ATTEMPT_ID) }
        verify(exactly = 0) { completion.retrySave(any()) }
    }

    @Test
    fun permanentFailureCannotStartAnotherRead() = runTest {
        for (reason in listOf(
            HistoryReadFailure.NOT_FOUND,
            HistoryReadFailure.ACCESS_DENIED,
            HistoryReadFailure.INVALID_DATA
        )) {
            coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
                Result.failure(HistoryReadException(reason))
            createViewModel().retry()
        }
        coVerify(exactly = 3) { history.getSessionDetail(attemptId = ATTEMPT_ID) }
    }

    @Test
    fun deniedRestorationClearsTemporaryTranscriptAndSessionDetails() = runTest {
        completionState.value = PracticeCompletionState.Saving(PracticeCompletion(attempt()))
        val viewModel = createViewModel()
        assertNull(viewModel.openTranscript())
        assertTrue(viewModel.uiState.value.isTranscriptVisible)
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
            Result.failure(HistoryReadException(HistoryReadFailure.ACCESS_DENIED))
        completionState.value = PracticeCompletionState.Unavailable
        runCurrent()
        val state = viewModel.uiState.value
        assertEquals(HistoryReadFailure.ACCESS_DENIED, state.loadFailure)
        assertTrue(state.messages.isEmpty())
        assertTrue(state.scenarioTitle.isEmpty())
        assertTrue(state.sessionDescription.isEmpty())
        assertFalse(state.isTranscriptVisible)
        assertNull(viewModel.openTranscript())
        assertFalse(viewModel.uiState.value.isTranscriptVisible)
    }

    @Test
    fun cancellationIsNotConvertedIntoARecoveryError() = runTest {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } throws
            CancellationException()
        val state = createViewModel().uiState.value
        assertEquals(PracticeSummaryPresentation.RESTORING, state.presentation)
        assertNull(state.loadFailure)
        assertFalse(state.canReload)
    }

    @Test
    fun clearingTheViewModelCancelsRestorationAndReleasesTheCompletion() = runTest {
        val gate = CompletableDeferred<PracticeAttempt>()
        var isCancelled = false
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } coAnswers {
            try {
                Result.success(gate.await())
            } catch (cancelled: CancellationException) {
                isCancelled = true
                throw cancelled
            }
        }
        val viewModel = createViewModel()
        store.clear()
        runCurrent()
        assertTrue(isCancelled)
        assertNull(viewModel.uiState.value.loadFailure)
        verify(exactly = 1) { completion.releaseCompletion(ATTEMPT_ID) }
    }

    @Test
    fun restoredAttemptWithADifferentIdentityIsNotExposedAsSaved() = runTest {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
            Result.success(attempt().copy(attemptId = OTHER_ATTEMPT_ID))
        val viewModel = createViewModel()
        assertEquals(PracticeSummaryPresentation.UNAVAILABLE, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.messages.isEmpty())
        assertNull(viewModel.openTranscript())
    }

    @Test
    fun retryAndLoadFailurePreserveScenarioTitle() = runTest {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
            Result.failure(HistoryReadException(HistoryReadFailure.NETWORK))
        val viewModel = createViewModel()
        assertEquals(PracticeSummaryPresentation.UNAVAILABLE, viewModel.uiState.value.presentation)
        assertEquals(SCENARIO_TITLE, viewModel.uiState.value.scenarioTitle)

        val gate = CompletableDeferred<PracticeAttempt>()
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } coAnswers {
            Result.success(gate.await())
        }
        viewModel.retry()
        assertEquals(PracticeSummaryPresentation.RESTORING, viewModel.uiState.value.presentation)
        assertEquals(SCENARIO_TITLE, viewModel.uiState.value.scenarioTitle)
        gate.complete(attempt())
        runCurrent()
        assertEquals(SCENARIO_TITLE, viewModel.uiState.value.scenarioTitle)
    }

    private fun assertLoadFailure(reason: HistoryReadFailure, canReload: Boolean) {
        coEvery { history.getSessionDetail(attemptId = ATTEMPT_ID) } returns
            Result.failure(HistoryReadException(reason))
        val state = createViewModel().uiState.value
        assertEquals(PracticeSummaryPresentation.UNAVAILABLE, state.presentation)
        assertEquals(reason, state.loadFailure)
        assertEquals(canReload, state.canReload)
        assertTrue(state.messages.isEmpty())
        assertFalse(state.isTranscriptVisible)
    }

    private fun createViewModel(
        attemptId: String = ATTEMPT_ID,
        arguments: SavedStateHandle = SavedStateHandle(
            mapOf(ATTEMPT_ID_KEY to attemptId, SCENARIO_TITLE_KEY to SCENARIO_TITLE)
        )
    ): PracticeSummaryViewModel {
        every { completion.observeCompletion(any()) } returns completionState
        return PracticeSummaryViewModel(
            savedStateHandle = arguments,
            completionRepository = completion,
            historyRepository = history,
            authRepository = auth
        ).also { store.put(attemptId, it) }
    }

    private fun attempt(): PracticeAttempt = PracticeAttempt(
        attemptId = ATTEMPT_ID,
        scenarioId = SCENARIO_ID,
        practiceType = PracticeType.FREE_PRACTICE,
        startedAt = Date(0),
        endedAt = Date(0),
        result = null,
        criteriaResult = null,
        requiredActionResults = emptyMap(),
        transcripts = listOf(
            TranscriptMessage(
                messageId = MESSAGE_ID,
                senderType = SenderType.USER,
                content = MESSAGE_CONTENT,
                orderIndex = 0,
                isFinal = true,
                isInterrupted = false
            )
        ),
        feedbackSummary = null
    )
}
