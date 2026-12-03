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
class UnitResultReplayAssessmentViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val store = ViewModelStore()
    private val completion = FakePracticeCompletionRepository()
    private val training = FakeUnitResultTrainingRepository()
    private val auth = FakeAuthRepository()
    private val progress = TrainingProgress(
        currentGoalOrder = 0,
        currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX,
        stage = TrainingStage.GOAL_ASSESSMENT
    )
    private val users = FakeUserRepository(UnitResultTestFixtures.user(progress))
    private val graded = UnitResultTestFixtures.completion(unitIndex = 0)

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun savedReplayNamesTheCurrentAssessmentFromServerWithoutOpeningOrSavingAnything() = runTest {
        val profileServerRequests = mutableListOf<Boolean>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                users.getUser(userId = userId, requireServer = requireServer).also {
                    profileServerRequests += requireServer
                }
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel(userRepository = repository).uiState.value
        assertTrue(state.isReplay)
        assertTrue(state.isSaved)
        assertEquals(training.path.goals[0].title, state.currentGoalAssessmentTitle)
        assertTrue(state.currentUnitTitle.isEmpty())
        assertEquals(0, state.currentUnitNumber)
        assertTrue(state.openedUnitTitle.isEmpty())
        assertTrue(state.openedGoalAssessmentTitle.isEmpty())
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(listOf(true), profileServerRequests)
        assertEquals(0, users.saveCalls)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun replayDoesNotReadOrNameTheAssessmentUntilTheSaveIsConfirmed() = runTest {
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        assertTrue(training.serverRequests.isEmpty())
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun savedReplayWaitsForTheServerProfileBeforeNamingTheAssessment() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                profileGate.await().let { users.getUser(userId = userId, requireServer = requireServer) }
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel(userRepository = repository)
        assertTrue(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        profileGate.complete(Unit)
        runCurrent()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
    }

    @Test
    fun failedProfileReadKeepsTheSavedResultAndRetryDoesNotSaveAgain() = runTest {
        var shouldFailRead = true
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                if (shouldFailRead) Result.failure(IllegalStateException())
                else users.getUser(userId = userId, requireServer = requireServer)
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel(userRepository = repository)
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        shouldFailRead = false
        viewModel.retry()
        runCurrent()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
        assertEquals(listOf(true, true), training.serverRequests)
        assertEquals(0, users.saveCalls)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun replayNamesTheActualCurrentGoalInsteadOfTheReplayedGoal() = runTest {
        users.setUser(UnitResultTestFixtures.user(progress.copy(currentGoalOrder = 1, currentUnitOrder = 0)))
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertEquals(training.path.goals[1].title, state.currentGoalAssessmentTitle)
        assertTrue(state.currentUnitTitle.isEmpty())
        assertTrue(state.openedGoalAssessmentTitle.isEmpty())
    }

    @Test
    fun aCurrentUnitOrCompletedPathDoesNotClaimAnAssessmentIsOpen() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        for (stage in listOf(TrainingStage.UNIT, TrainingStage.PATH_COMPLETED)) {
            users.setUser(UnitResultTestFixtures.user(progress.copy(stage = stage)))
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertTrue(state.currentGoalAssessmentTitle.isEmpty())
            if (stage == TrainingStage.UNIT) {
                assertEquals(training.path.goals[0].units.last().title, state.currentUnitTitle)
            }
        }
    }

    @Test
    fun missingOrInvalidProgressCannotNameAnOpenAssessment() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        for (invalidProgress in listOf(
            null,
            progress.copy(currentGoalOrder = training.path.goals.size),
            progress.copy(currentGoalOrder = -1),
            progress.copy(currentUnitOrder = -1),
            progress.copy(currentUnitOrder = training.path.goals[0].units.size)
        )) {
            users.setUser(UnitResultTestFixtures.user().copy(trainingProgress = invalidProgress))
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertFalse(state.isUnavailable)
            assertTrue(state.currentGoalAssessmentTitle.isEmpty())
        }
    }

    @Test
    fun mismatchedPathOrUserLevelDoesNotNameAnOpenAssessment() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        training.path = UnitResultTestFixtures.path.copy(targetLevel = SpeakingLevel.B2)
        assertTrue(createViewModel().uiState.value.currentGoalAssessmentTitle.isEmpty())
        training.path = UnitResultTestFixtures.path
        users.setUser(UnitResultTestFixtures.user(progress).copy(level = SpeakingLevel.B2))
        assertTrue(createViewModel().uiState.value.currentGoalAssessmentTitle.isEmpty())
    }

    @Test
    fun nonPassingReplayResultsDoNotReadOrNameTheAssessment() = runTest {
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
            assertTrue(state.currentGoalAssessmentTitle.isEmpty())
        }
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun aNewCompletionStateClearsThePreviouslyOpenAssessment() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.saveFailed)
    }

    @Test
    fun retryClearsThePreviousAssessmentUntilProgressIsReadAgain() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
        training.pathGate = CompletableDeferred()
        viewModel.retry()
        runCurrent()
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
    }

    @Test
    fun aNewCompletionStateCancelsThePendingAssessmentProfileRead() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                profileGate.await().let { users.getUser(userId = userId, requireServer = requireServer) }
        }
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel(userRepository = repository)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        profileGate.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
    }

    @Test
    fun signingOutClearsTheOpenAssessmentAndCancelsItsPendingRead() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.currentGoalAssessmentTitle)
        training.pathGate = CompletableDeferred()
        viewModel.retry()
        runCurrent()
        auth.signedInUserId.value = null
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertTrue(viewModel.uiState.value.currentGoalAssessmentTitle.isEmpty())
        assertTrue(viewModel.uiState.value.isUnavailable)
    }

    @Test
    fun cancellationDoesNotTurnTheSavedReplayIntoAnUnavailableResult() = runTest {
        training.failure = CancellationException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isUnavailable)
        assertTrue(state.currentGoalAssessmentTitle.isEmpty())
    }

    private fun createViewModel(userRepository: UserRepository = users) = UnitResultViewModel(
        savedStateHandle = UnitResultTestFixtures.arguments(unitIndex = 0, isReplay = true),
        completionRepository = completion,
        trainingRepository = training,
        authRepository = auth,
        userRepository = userRepository
    ).also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
