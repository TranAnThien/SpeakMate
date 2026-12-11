package com.project.speakmate.ui.history

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.HistoryReadException
import com.project.speakmate.domain.model.HistoryReadFailure
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletion
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeCompletionStatus
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.PracticeType
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.SenderType
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.TranscriptMessage
import com.project.speakmate.domain.repository.HistoryRepository
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.domain.repository.ScenarioRepository
import com.project.speakmate.domain.repository.TrainingRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType.FLUENCY
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType.RANGE
import com.project.speakmate.ui.history.state.HistoryResultPresentation.COMPLETED
import com.project.speakmate.ui.history.state.HistoryResultPresentation.NOT_EVALUATED
import com.project.speakmate.ui.history.state.SessionDetailPresentation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionDetailViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val sampleAttempt =
        PracticeAttempt(
            attemptId = "attempt_123",
            scenarioId = "ordering_coffee",
            practiceType = PracticeType.TRAINING_UNIT,
            startedAt = Date(1700000000000L),
            endedAt = Date(1700000060000L),
            result = AssessmentResult.PASS,
            criteriaResult = null,
            requiredActionResults = mapOf("order_drink" to true),
            transcripts =
                listOf(
                    TranscriptMessage(
                        messageId = "m2",
                        senderType = SenderType.USER,
                        content = "An iced latte please",
                        orderIndex = 1,
                        isFinal = true,
                        isInterrupted = false
                    ),
                    TranscriptMessage(
                        messageId = "m1",
                        senderType = SenderType.AI,
                        content = "Hello! What can I get you?",
                        orderIndex = 0,
                        isFinal = true,
                        isInterrupted = false
                    )
                ),
            feedbackSummary = "Tốt"
        )

    @Test
    fun loadSessionDetailWithNullCriteriaResultProducesEmptyCriteriaList() = runTest {
        val historyRepository = mockk<HistoryRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { historyRepository.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt)
        coEvery { historyRepository.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenarioRepository.getScenario(any()) } returns null

        val savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123"))
        val viewModel =
            createViewModel(arguments = savedStateHandle, history = historyRepository, scenario = scenarioRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SessionDetailPresentation.COMPLETED, state.presentation)
        assertEquals("", state.title)
        assertTrue(state.criteria.isEmpty())
        assertEquals(1, state.requiredActions.size)
        assertEquals(2, state.messages.size)
        assertEquals("m1", state.messages[0].id)
        assertEquals(SenderType.AI, state.messages[0].sender)
        assertEquals("m2", state.messages[1].id)
        assertEquals(SenderType.USER, state.messages[1].sender)
    }

    @Test
    fun loadSessionDetailWithScenarioTitleResolvesToScenarioName() = runTest {
        val historyRepository = mockk<HistoryRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        val scenario =
            Scenario(
                scenarioId = "ordering_coffee",
                name = "Hỏi đường người địa phương",
                description = "Description",
                promptTemplate = "Prompt"
            )
        coEvery { historyRepository.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt)
        coEvery { historyRepository.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenarioRepository.getScenario("ordering_coffee") } returns scenario

        val savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123"))
        val viewModel =
            createViewModel(arguments = savedStateHandle, history = historyRepository, scenario = scenarioRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Hỏi đường người địa phương", state.title)
    }

    @Test
    fun loadSessionDetailWithCriteriaResultMapsAllFiveCriteria() = runTest {
        val attemptWithCriteria =
            sampleAttempt.copy(
                criteriaResult =
                    SpeakingCriteriaResult(
                        rangeMet = true,
                        accuracyMet = true,
                        fluencyMet = false,
                        interactionMet = true,
                        coherenceMet = true
                    )
            )
        val historyRepository = mockk<HistoryRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { historyRepository.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(attemptWithCriteria)
        coEvery { historyRepository.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenarioRepository.getScenario(any()) } returns null

        val savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123"))
        val viewModel =
            createViewModel(arguments = savedStateHandle, history = historyRepository, scenario = scenarioRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SessionDetailPresentation.COMPLETED, state.presentation)
        assertEquals(5, state.criteria.size)
        assertTrue(state.criteria.first { it.criterion == RANGE }.isPassed)
        org.junit.Assert.assertFalse(state.criteria.first { it.criterion == FLUENCY }.isPassed)
    }

    @Test
    fun loadSessionDetailFailureSetsLoadErrorPresentation() = runTest {
        val historyRepository = mockk<HistoryRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { historyRepository.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.failure(RuntimeException("Not found"))
        coEvery { historyRepository.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenarioRepository.getScenario(any()) } returns null

        val savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123"))
        val viewModel =
            createViewModel(arguments = savedStateHandle, history = historyRepository, scenario = scenarioRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SessionDetailPresentation.LOAD_ERROR, state.presentation)
    }

    @Test
    fun detailHasAResultAndMarksOnlyInterruptedAiMessages() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val attempt =
            sampleAttempt.copy(
                result = null,
                transcripts = sampleAttempt.transcripts.map { it.copy(isInterrupted = true) }
            )
        coEvery { history.getPracticeAttempt(attemptId = any()) } returns Result.success(attempt)
        coEvery { history.getSessionMessages(attemptId = any()) } returns
            Result.success(attempt.transcripts)
        coEvery { scenario.getScenario(any()) } returns null
        val viewModel =
            createViewModel(
                arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
                history = history,
                scenario = scenario
            )
        advanceUntilIdle()
        assertEquals(NOT_EVALUATED, viewModel.uiState.value.result)
        assertTrue(viewModel.uiState.value.messages[0].isInterrupted)
        assertEquals(false, viewModel.uiState.value.messages[1].isInterrupted)
        assertNull(viewModel.uiState.value.feedbackSummary)
        assertEquals(false, viewModel.uiState.value.isAssessed)
    }

    @Test
    fun loadSessionDetailUsesActionDescriptionWhenAvailable() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val actionId = sampleAttempt.requiredActionResults.keys.single()
        val description = sampleAttempt.transcripts.first().content
        val attempt = sampleAttempt.copy(requiredActionDescriptions = mapOf(actionId to description))
        coEvery { history.getPracticeAttempt(attemptId = any()) } returns Result.success(attempt)
        coEvery { history.getSessionMessages(attemptId = any()) } returns
            Result.success(attempt.transcripts)
        coEvery { scenario.getScenario(any()) } returns null

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to sampleAttempt.attemptId)),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        val action = viewModel.uiState.value.requiredActions.single()
        assertEquals(description, action.text)
        assertEquals(actionId, action.id)
    }

    @Test
    fun missingAttemptArgumentIsALoadErrorInsteadOfACrash() = runTest {
        val viewModel = createViewModel(arguments = SavedStateHandle(), history = mockk(), scenario = mockk())
        advanceUntilIdle()
        assertEquals(SessionDetailPresentation.LOAD_ERROR, viewModel.uiState.value.presentation)
    }

    @Test
    fun pendingSessionUnavailableTransitionsToPendingUnavailablePresentation() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.failure(HistoryReadException(HistoryReadFailure.NOT_FOUND))

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123", "isPending" to true)),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.PENDING_UNAVAILABLE, viewModel.uiState.value.presentation)
        assertEquals(HistoryReadFailure.NOT_FOUND, viewModel.uiState.value.loadFailure)
    }

    @Test
    fun temporarySessionBecomingUnavailableWithoutPersistedCopyShowsPendingUnavailable() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val completionState = MutableStateFlow<PracticeCompletionState>(
            PracticeCompletionState.Saving(PracticeCompletion(attempt = sampleAttempt))
        )
        every { completion.observeCompletion("attempt_123") } returns completionState
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.failure(HistoryReadException(HistoryReadFailure.NOT_FOUND))

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isTemporary)

        completionState.value = PracticeCompletionState.Unavailable
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.PENDING_UNAVAILABLE, viewModel.uiState.value.presentation)
    }

    @Test
    fun nonPendingNotFoundSetsLoadErrorWithNotFoundFailure() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.failure(HistoryReadException(HistoryReadFailure.NOT_FOUND))

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.LOAD_ERROR, viewModel.uiState.value.presentation)
        assertEquals(HistoryReadFailure.NOT_FOUND, viewModel.uiState.value.loadFailure)
    }

    @Test
    fun accessDeniedSetsLoadErrorWithAccessDeniedFailure() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.failure(HistoryReadException(HistoryReadFailure.ACCESS_DENIED))

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.LOAD_ERROR, viewModel.uiState.value.presentation)
        assertEquals(HistoryReadFailure.ACCESS_DENIED, viewModel.uiState.value.loadFailure)
    }

    @Test
    fun transcriptFailureSetsTranscriptErrorAndRetryReloadsMessages() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt)
        coEvery { history.getSessionMessages(attemptId = "attempt_123") } returnsMany listOf(
            Result.failure(HistoryReadException(HistoryReadFailure.NETWORK)),
            Result.success(sampleAttempt.transcripts)
        )
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.TRANSCRIPT_ERROR, viewModel.uiState.value.presentation)
        assertEquals(HistoryReadFailure.NETWORK, viewModel.uiState.value.transcriptFailure)

        viewModel.retryTranscript()
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.COMPLETED, viewModel.uiState.value.presentation)
        assertNull(viewModel.uiState.value.transcriptFailure)
        assertEquals(2, viewModel.uiState.value.messages.size)
    }

    @Test
    fun freePracticeAttemptPreservesPracticeTypeAndCompletedPresentation() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val freeAttempt = sampleAttempt.copy(
            practiceType = PracticeType.FREE_PRACTICE,
            result = null,
            requiredActionResults = emptyMap(),
            feedbackSummary = null
        )
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(freeAttempt)
        coEvery { history.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertEquals(PracticeType.FREE_PRACTICE, viewModel.uiState.value.practiceType)
        assertEquals(COMPLETED, viewModel.uiState.value.result)
        assertEquals(false, viewModel.uiState.value.isAssessed)
    }

    @Test
    fun awaitingGradingActionsDelegateToCompletionRepository() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        every { completion.observeCompletion("attempt_123") } returns flowOf(
            PracticeCompletionState.AwaitingGrading(
                reason = InsufficientEvidenceReason.EVALUATION_FAILED,
                expiresAtMillis = 999999L
            )
        )

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.COMPLETED, viewModel.uiState.value.presentation)
        assertEquals(PracticeCompletionStatus.AWAITING_GRADING, viewModel.uiState.value.pendingStatus)
        assertTrue(viewModel.uiState.value.isTemporary)

        viewModel.retryGrading()
        viewModel.saveUnassessed()

        verify(exactly = 1) { completion.retryGrading("attempt_123") }
        verify(exactly = 1) { completion.saveUnassessed("attempt_123") }
    }

    @Test
    fun saveFailedRetryableShowsAwaitingConfirmationAndRetrySaveCallsRepository() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        every { completion.observeCompletion("attempt_123") } returns flowOf(
            PracticeCompletionState.SaveFailed(
                completion = PracticeCompletion(attempt = sampleAttempt),
                isSaving = false,
                reason = PracticeSaveFailure.NETWORK
            )
        )
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(PracticeCompletionStatus.SAVE_FAILED, state.pendingStatus)
        assertEquals(PracticeSaveFailure.NETWORK, state.saveFailure)
        assertTrue(state.canRetrySave)
        assertFalse(state.isCheckingSameAttempt)
        assertTrue(state.isTemporary)

        viewModel.retrySave()
        verify(exactly = 1) { completion.retrySave("attempt_123") }
    }

    @Test
    fun checkingSameAttemptSetsFlagAndSavedConfirmsAfterPersistedLoad() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val completionState = MutableStateFlow<PracticeCompletionState>(
            PracticeCompletionState.SaveFailed(
                completion = PracticeCompletion(attempt = sampleAttempt),
                isSaving = true,
                reason = PracticeSaveFailure.NETWORK
            )
        )
        every { completion.observeCompletion("attempt_123") } returns completionState
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt)
        coEvery { history.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        val checking = viewModel.uiState.value
        assertEquals(PracticeCompletionStatus.SAVING, checking.pendingStatus)
        assertTrue(checking.isCheckingSameAttempt)
        assertFalse(checking.isSaveConfirmed)

        completionState.value = PracticeCompletionState.Saved(PracticeCompletion(attempt = sampleAttempt))
        advanceUntilIdle()

        val confirmed = viewModel.uiState.value
        assertEquals(SessionDetailPresentation.COMPLETED, confirmed.presentation)
        assertTrue(confirmed.isSaved)
        assertTrue(confirmed.isSaveConfirmed)
        assertFalse(confirmed.isCheckingSameAttempt)
        assertFalse(confirmed.isTemporary)
    }

    @Test
    fun writePermissionDeniedDisablesRetryAndDiscardFlowNavigatesBack() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val completionState = MutableStateFlow<PracticeCompletionState>(
            PracticeCompletionState.SaveFailed(
                completion = PracticeCompletion(attempt = sampleAttempt),
                isSaving = false,
                reason = PracticeSaveFailure.ACCESS_DENIED
            )
        )
        every { completion.observeCompletion("attempt_123") } returns completionState
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        val denied = viewModel.uiState.value
        assertEquals(PracticeCompletionStatus.SAVE_FAILED, denied.pendingStatus)
        assertEquals(PracticeSaveFailure.ACCESS_DENIED, denied.saveFailure)
        assertFalse(denied.canRetrySave)

        viewModel.retrySave()
        verify(exactly = 0) { completion.retrySave(any()) }

        viewModel.requestDiscard()
        assertTrue(viewModel.uiState.value.isDiscardConfirmationVisible)
        viewModel.cancelDiscard()
        assertFalse(viewModel.uiState.value.isDiscardConfirmationVisible)

        viewModel.requestDiscard()
        viewModel.confirmDiscard()
        assertFalse(viewModel.uiState.value.isDiscardConfirmationVisible)
        assertTrue(viewModel.uiState.value.pendingNavigateBack)
        verify(exactly = 1) { completion.discardCompletion("attempt_123") }

        completionState.value = PracticeCompletionState.Unavailable
        advanceUntilIdle()
        assertEquals(SessionDetailPresentation.COMPLETED, viewModel.uiState.value.presentation)
        assertTrue(viewModel.consumePendingNavigateBack())
        assertFalse(viewModel.consumePendingNavigateBack())
    }

    @Test
    fun normalPersistedSessionDoesNotSetSaveConfirmedFlag() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        coEvery { history.getPracticeAttempt(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt)
        coEvery { history.getSessionMessages(attemptId = "attempt_123") } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = createViewModel(
            arguments = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            history = history,
            scenario = scenario
        )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isSaveConfirmed)
        assertFalse(viewModel.uiState.value.isTemporary)
    }

    @Test
    fun freePracticeTemporaryCompletionUsesScenarioTitleWhenScenarioLookupFails() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val freeAttempt = sampleAttempt.copy(
            practiceType = PracticeType.FREE_PRACTICE,
            result = null,
            requiredActionResults = emptyMap(),
            feedbackSummary = null
        )
        every { completion.observeCompletion("attempt_123") } returns flowOf(
            PracticeCompletionState.Saving(
                PracticeCompletion(attempt = freeAttempt, training = null, outcome = null, scenarioTitle = "Văn phòng")
            )
        )
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Offline")

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Văn phòng", state.title)
        assertEquals(PracticeType.FREE_PRACTICE, state.practiceType)
        assertTrue(state.isTemporary)
        assertEquals(PracticeCompletionStatus.SAVING, state.pendingStatus)
    }

    @Test
    fun discardDialogClosesWhenPendingTransitionsToSaving() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val completionState = MutableStateFlow<PracticeCompletionState>(
            PracticeCompletionState.SaveFailed(
                completion = PracticeCompletion(attempt = sampleAttempt),
                isSaving = false,
                reason = PracticeSaveFailure.NETWORK
            )
        )
        every { completion.observeCompletion("attempt_123") } returns completionState
        coEvery { scenario.getScenario(any()) } throws RuntimeException("Not found")

        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf("attemptId" to "attempt_123")),
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk(relaxed = true),
            authRepository = FakeAuthRepository()
        )
        advanceUntilIdle()

        viewModel.requestDiscard()
        assertTrue(viewModel.uiState.value.isDiscardConfirmationVisible)

        completionState.value = PracticeCompletionState.SaveFailed(
            completion = PracticeCompletion(attempt = sampleAttempt),
            isSaving = true,
            reason = PracticeSaveFailure.NETWORK
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isDiscardConfirmationVisible)
        assertTrue(viewModel.uiState.value.isCheckingSameAttempt)
    }

    private fun createViewModel(
        arguments: SavedStateHandle,
        history: HistoryRepository,
        scenario: ScenarioRepository
    ): SessionDetailViewModel {
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        every { completion.observeCompletion(any()) } returns flowOf(PracticeCompletionState.Unavailable)
        return SessionDetailViewModel(
            savedStateHandle = arguments,
            historyRepository = history,
            scenarioRepository = scenario,
            completionRepository = completion,
            trainingRepository = mockk<TrainingRepository>(relaxed = true),
            authRepository = FakeAuthRepository()
        )
    }

    @Test
    fun ownershipMismatchDoesNotTerminateAuthObserver() = runTest {
        val history = mockk<HistoryRepository>()
        val scenario = mockk<ScenarioRepository>()
        val completion = mockk<PracticeCompletionRepository>(relaxed = true)
        val completionFlow = MutableStateFlow<PracticeCompletionState>(PracticeCompletionState.Grading)
        val auth = FakeAuthRepository("user-1")
        var currentUidOverride: String? = "other-user"
        val mismatchedAuth =
            object : com.project.speakmate.domain.repository.AuthRepository by auth {
                override fun getCurrentUserId(): String? = currentUidOverride

                override fun requireCurrentUserId(): String = checkNotNull(currentUidOverride)
            }
        every { completion.observeCompletion(any()) } returns completionFlow
        coEvery { history.getPracticeAttempt(attemptId = any()) } returns
            Result.success(sampleAttempt)
        coEvery { history.getSessionMessages(attemptId = any()) } returns
            Result.success(sampleAttempt.transcripts)
        coEvery { scenario.getScenario(any()) } returns null

        val viewModel =
            SessionDetailViewModel(
                savedStateHandle = SavedStateHandle(mapOf("attemptId" to sampleAttempt.attemptId)),
                historyRepository = history,
                scenarioRepository = scenario,
                completionRepository = completion,
                trainingRepository = mockk<TrainingRepository>(relaxed = true),
                authRepository = mismatchedAuth
            )
        advanceUntilIdle()

        currentUidOverride = "user-2"
        completionFlow.value = PracticeCompletionState.Unavailable
        auth.signedInUserId.value = "user-2"
        advanceUntilIdle()

        assertEquals(SessionDetailPresentation.COMPLETED, viewModel.uiState.value.presentation)
    }
}
