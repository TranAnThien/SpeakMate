package com.project.speakmate.ui.training

import androidx.lifecycle.ViewModelStore
import com.project.speakmate.data.session.PracticeCompletionTestFixtures
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.training.state.UnitResultPresentation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnitResultReplayViewModelTest {
    private companion object {
        const val CURRENT_UNIT_INDEX = 1
        const val CURRENT_UNIT_NUMBER = CURRENT_UNIT_INDEX + 1
    }

    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val store = ViewModelStore()
    private val completion = FakePracticeCompletionRepository()
    private val training = FakeUnitResultTrainingRepository()
    private val auth = FakeAuthRepository()
    private val progress = TrainingProgress(
        currentGoalOrder = 0,
        currentUnitOrder = CURRENT_UNIT_INDEX,
        stage = TrainingStage.UNIT
    )
    private val users = FakeUserRepository(UnitResultTestFixtures.user(progress))
    private val graded = UnitResultTestFixtures.completion(unitIndex = 0)

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun savedReplayNamesTheCurrentUnitFromServerProgressWithoutOpeningOrSavingAnything() = runTest {
        val userServerRequests = mutableListOf<Boolean>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                users.getUser(userId = userId, requireServer = requireServer).also {
                    userServerRequests += requireServer
                }
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel(userRepository = repository).uiState.value
        assertTrue(state.isReplay)
        assertTrue(state.isSaved)
        assertEquals(CURRENT_UNIT_NUMBER, state.currentUnitNumber)
        assertEquals(training.path.goals[0].units[CURRENT_UNIT_INDEX].title, state.currentUnitTitle)
        assertTrue(state.openedUnitTitle.isEmpty())
        assertTrue(state.openedGoalAssessmentTitle.isEmpty())
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(listOf(true), userServerRequests)
        assertEquals(0, users.saveCalls)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun replayDoesNotReadOrNameTheCurrentUnitUntilTheSaveIsConfirmed() = runTest {
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        assertTrue(training.serverRequests.isEmpty())
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertEquals(CURRENT_UNIT_NUMBER, viewModel.uiState.value.currentUnitNumber)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun savedReplayWaitsForTheServerProfileBeforeNamingTheCurrentUnit() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                profileGate.await().let { users.getUser(userId = userId, requireServer = requireServer) }
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel(userRepository = repository)
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(0, viewModel.uiState.value.currentUnitNumber)
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        profileGate.complete(Unit)
        runCurrent()
        assertEquals(CURRENT_UNIT_NUMBER, viewModel.uiState.value.currentUnitNumber)
    }

    @Test
    fun replayProgressReadFailureKeepsTheSavedResultAndRetryDoesNotSaveAgain() = runTest {
        training.failure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        training.failure = null
        viewModel.retry()
        runCurrent()
        assertEquals(CURRENT_UNIT_NUMBER, viewModel.uiState.value.currentUnitNumber)
        assertEquals(listOf(true, true), training.serverRequests)
        assertTrue(completion.retriedIds.isEmpty())
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun replayDoesNotNameAUnitWhenProgressIsAtAnAssessmentOrThePathIsComplete() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        for (stage in listOf(TrainingStage.GOAL_ASSESSMENT, TrainingStage.PATH_COMPLETED)) {
            users.setUser(UnitResultTestFixtures.user(progress.copy(stage = stage)))
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertEquals(0, state.currentUnitNumber)
            assertTrue(state.currentUnitTitle.isEmpty())
            assertTrue(state.openedGoalAssessmentTitle.isEmpty())
        }
    }

    @Test
    fun missingOrInvalidProgressKeepsTheSavedReplayWithoutNamingAnActivity() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        for (invalidProgress in listOf(
            null,
            progress.copy(currentGoalOrder = training.path.goals.size),
            progress.copy(currentUnitOrder = -1),
            progress.copy(currentUnitOrder = training.path.goals[0].units.size)
        )) {
            users.setUser(UnitResultTestFixtures.user().copy(trainingProgress = invalidProgress))
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertFalse(state.isUnavailable)
            assertEquals(0, state.currentUnitNumber)
            assertTrue(state.currentUnitTitle.isEmpty())
        }
    }

    @Test
    fun aReplayFlagForTheCurrentActivityDoesNotClaimAnotherUnitIsBeingStudied() = runTest {
        users.setUser(UnitResultTestFixtures.user(progress.copy(currentUnitOrder = 0)))
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertEquals(0, state.currentUnitNumber)
        assertTrue(state.currentUnitTitle.isEmpty())
    }

    @Test
    fun replayUsesTheActualCurrentUnitInsteadOfAssumingItIsTheNextUnit() = runTest {
        users.setUser(UnitResultTestFixtures.user(progress.copy(
            currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX
        )))
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertEquals(UnitResultTestFixtures.LAST_UNIT_INDEX + 1, state.currentUnitNumber)
        assertEquals(training.path.goals[0].units.last().title, state.currentUnitTitle)
    }

    @Test
    fun mismatchedPathOrUserLevelDoesNotNameTheCurrentUnit() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        training.path = UnitResultTestFixtures.path.copy(targetLevel = SpeakingLevel.B2)
        assertTrue(createViewModel().uiState.value.currentUnitTitle.isEmpty())
        training.path = UnitResultTestFixtures.path
        users.setUser(UnitResultTestFixtures.user(progress).copy(level = SpeakingLevel.B2))
        assertTrue(createViewModel().uiState.value.currentUnitTitle.isEmpty())
    }

    @Test
    fun nonPassingReplayResultsDoNotReadOrNameTheCurrentUnit() = runTest {
        for (outcome in listOf(
            PracticeCompletionTestFixtures.evaluated(
                criteria = SpeakingCriteriaResult(
                    rangeMet = true,
                    accuracyMet = true,
                    fluencyMet = true,
                    interactionMet = false,
                    coherenceMet = false
                )
            ),
            PracticeCompletionTestFixtures.evaluated(isActionCompleted = false),
            AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.EVALUATION_FAILED)
        )) {
            completion.state.value = PracticeCompletionState.Saved(
                UnitResultTestFixtures.completion(unitIndex = 0, outcome = outcome)
            )
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertTrue(state.currentUnitTitle.isEmpty())
        }
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun aNewCompletionStateClearsTheCurrentUnitDetails() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertEquals(CURRENT_UNIT_NUMBER, viewModel.uiState.value.currentUnitNumber)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertEquals(0, viewModel.uiState.value.currentUnitNumber)
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        assertTrue(viewModel.uiState.value.isReplay)
    }

    @Test
    fun aNewCompletionStateCancelsTheOldReplayProgressRead() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertEquals(1, training.activeRequests)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun signingOutCancelsTheReplayProgressReadAndHidesThePreviousResult() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        auth.signedInUserId.value = null
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.currentUnitTitle.isEmpty())
    }

    @Test
    fun cancellationDoesNotTurnTheSavedReplayIntoAnUnavailableResult() = runTest {
        training.failure = CancellationException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isUnavailable)
        assertTrue(state.currentUnitTitle.isEmpty())
    }

    @Test
    fun leavingTheResultCancelsTheReplayReadAndReleasesTheCompletion() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(graded)
        createViewModel()
        store.clear()
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertEquals(listOf(UnitResultTestFixtures.ATTEMPT_ID), completion.releasedIds)
    }

    private fun createViewModel(userRepository: UserRepository = users) = UnitResultViewModel(
        savedStateHandle = UnitResultTestFixtures.arguments(unitIndex = 0, isReplay = true),
        completionRepository = completion,
        trainingRepository = training,
        authRepository = auth,
        userRepository = userRepository
    ).also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
