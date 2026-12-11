package com.project.speakmate.ui.history

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.PracticeAttempt
import com.project.speakmate.domain.model.PracticeCompletionState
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
import com.project.speakmate.ui.history.state.HistoryResultPresentation.NOT_EVALUATED
import com.project.speakmate.ui.history.state.SessionDetailPresentation
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.util.Date
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
}
