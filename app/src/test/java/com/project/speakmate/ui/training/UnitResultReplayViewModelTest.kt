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
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.training.state.UnitResultNextStep
import com.project.speakmate.ui.training.state.UnitResultPresentation
import com.project.speakmate.ui.training.state.UnitResultUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(Parameterized::class)
class UnitResultReplayViewModelTest(private val stage: TrainingStage) {
    companion object {
        private const val CURRENT_UNIT_INDEX = 1
        private const val CURRENT_UNIT_NUMBER = CURRENT_UNIT_INDEX + 1

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun stages(): List<Array<Any>> = listOf(arrayOf(TrainingStage.UNIT), arrayOf(TrainingStage.GOAL_ASSESSMENT))
    }

    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val store = ViewModelStore()
    private val completion = FakePracticeCompletionRepository()
    private val training =
        FakeTrainingRepository(
            path = UnitResultTestFixtures.path,
            imageResult = Result.failure(IllegalStateException())
        )
    private val auth = FakeAuthRepository()
    private val progress =
        if (stage == TrainingStage.UNIT) {
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = CURRENT_UNIT_INDEX, stage = TrainingStage.UNIT)
        } else {
            TrainingProgress(
                currentGoalOrder = 0,
                currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX,
                stage = TrainingStage.GOAL_ASSESSMENT
            )
        }
    private val users = FakeUserRepository(UnitResultTestFixtures.user(progress))
    private val graded = UnitResultTestFixtures.completion(unitIndex = 0)

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun savedReplayNamesTheCurrentActivityFromServerProgressWithoutOpeningOrSavingAnything() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertTrue(state.isReplay)
        assertTrue(state.isSaved)
        assertExpectedCurrentActivity(state)
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(listOf(true), users.getUserServerRequests)
        assertEquals(0, users.saveCalls)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun replayDoesNotReadOrNameTheCurrentActivityUntilTheSaveIsConfirmed() = runTest {
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel()
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        assertTrue(training.serverRequests.isEmpty())
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun savedReplayWaitsForTheServerProfileBeforeNamingTheCurrentActivity() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        users.getUserGate = profileGate
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
        profileGate.complete(Unit)
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
    }

    @Test
    fun replayProgressReadFailureKeepsTheSavedResultAndRetryDoesNotSaveAgain() = runTest {
        training.failure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        training.failure = null
        viewModel.retry()
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        assertEquals(listOf(true, true), training.serverRequests)
        assertTrue(completion.retriedIds.isEmpty())
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun failedProfileReadKeepsTheSavedResultAndRetryDoesNotSaveAgain() = runTest {
        users.getUserFailure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        users.getUserFailure = null
        viewModel.retry()
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        assertEquals(listOf(true, true), training.serverRequests)
        assertEquals(0, users.saveCalls)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun otherStagesDoNotClaimThisReplayActivity() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val otherStages =
            if (stage == TrainingStage.UNIT) listOf(TrainingStage.GOAL_ASSESSMENT, TrainingStage.PATH_COMPLETED)
            else listOf(TrainingStage.UNIT, TrainingStage.PATH_COMPLETED)
        for (otherStage in otherStages) {
            users.setUser(UnitResultTestFixtures.user(progress.copy(stage = otherStage)))
            val state = createViewModel().uiState.value
            assertTrue(state.isSaved)
            assertTrue(currentTitle(state).isEmpty())
            assertFalse(state.nextStep is UnitResultNextStep.GoalAssessmentOpened)
            if (stage == TrainingStage.UNIT) assertFalse(state.nextStep is UnitResultNextStep.ReplayCurrentUnit)
            if (stage == TrainingStage.GOAL_ASSESSMENT && otherStage == TrainingStage.UNIT) {
                assertEquals(
                    UnitResultNextStep.ReplayCurrentUnit(
                        unitNumber = UnitResultTestFixtures.LAST_UNIT_INDEX + 1,
                        unitTitle = training.path.goals[0].units.last().title
                    ),
                    state.nextStep
                )
            }
        }
    }

    @Test
    fun missingOrInvalidProgressKeepsTheSavedReplayWithoutNamingAnActivity() = runTest {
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
            assertNull(state.nextStep)
        }
    }

    @Test
    fun replayUsesTheActualCurrentActivityInsteadOfAssumingTheReplayedOne() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        if (stage == TrainingStage.UNIT) {
            users.setUser(UnitResultTestFixtures.user(progress.copy(currentUnitOrder = 0)))
            val sameUnitState = createViewModel().uiState.value
            assertTrue(sameUnitState.isSaved)
            assertNull(sameUnitState.nextStep)

            users.setUser(
                UnitResultTestFixtures.user(progress.copy(currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX))
            )
            val laterUnitState = createViewModel().uiState.value
            assertEquals(
                UnitResultNextStep.ReplayCurrentUnit(
                    unitNumber = UnitResultTestFixtures.LAST_UNIT_INDEX + 1,
                    unitTitle = training.path.goals[0].units.last().title
                ),
                laterUnitState.nextStep
            )
        } else {
            users.setUser(UnitResultTestFixtures.user(progress.copy(currentGoalOrder = 1, currentUnitOrder = 0)))
            val state = createViewModel().uiState.value
            assertEquals(
                UnitResultNextStep.ReplayCurrentGoalAssessment(training.path.goals[1].title),
                state.nextStep
            )
        }
    }

    @Test
    fun mismatchedPathOrUserLevelDoesNotNameTheCurrentActivity() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        training.path = UnitResultTestFixtures.path.copy(targetLevel = SpeakingLevel.B2)
        assertTrue(currentTitle(createViewModel().uiState.value).isEmpty())
        training.path = UnitResultTestFixtures.path
        users.setUser(UnitResultTestFixtures.user(progress).copy(level = SpeakingLevel.B2))
        assertTrue(currentTitle(createViewModel().uiState.value).isEmpty())
    }

    @Test
    fun nonPassingReplayResultsDoNotReadOrNameTheCurrentActivity() = runTest {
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
            assertTrue(currentTitle(state).isEmpty())
        }
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun aNewCompletionStateClearsTheCurrentActivityDetails() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertNull(viewModel.uiState.value.nextStep)
        assertTrue(viewModel.uiState.value.isReplay)

        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.saveFailed)
    }

    @Test
    fun retryClearsThePreviousActivityUntilProgressIsReadAgain() = runTest {
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        assertExpectedCurrentActivity(viewModel.uiState.value)
        training.pathGate = CompletableDeferred()
        viewModel.retry()
        runCurrent()
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        training.pathGate?.complete(Unit)
        runCurrent()
        assertExpectedCurrentActivity(viewModel.uiState.value)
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
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun aNewCompletionStateCancelsThePendingProfileRead() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        users.getUserGate = profileGate
        completion.state.value = PracticeCompletionState.Saved(graded)
        val viewModel = createViewModel()
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        profileGate.complete(Unit)
        runCurrent()
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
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
        assertTrue(currentTitle(viewModel.uiState.value).isEmpty())
    }

    @Test
    fun cancellationDoesNotTurnTheSavedReplayIntoAnUnavailableResult() = runTest {
        training.failure = CancellationException()
        completion.state.value = PracticeCompletionState.Saved(graded)
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isUnavailable)
        assertTrue(currentTitle(state).isEmpty())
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

    private fun currentTitle(state: UnitResultUiState): String =
        if (stage == TrainingStage.UNIT) {
            (state.nextStep as? UnitResultNextStep.ReplayCurrentUnit)?.unitTitle.orEmpty()
        } else {
            (state.nextStep as? UnitResultNextStep.ReplayCurrentGoalAssessment)?.goalTitle.orEmpty()
        }

    private fun assertExpectedCurrentActivity(state: UnitResultUiState) {
        if (stage == TrainingStage.UNIT) {
            assertEquals(
                UnitResultNextStep.ReplayCurrentUnit(
                    unitNumber = CURRENT_UNIT_NUMBER,
                    unitTitle = training.path.goals[0].units[CURRENT_UNIT_INDEX].title
                ),
                state.nextStep
            )
        } else {
            assertEquals(
                UnitResultNextStep.ReplayCurrentGoalAssessment(training.path.goals[0].title),
                state.nextStep
            )
        }
    }

    private fun createViewModel() =
        UnitResultViewModel(
            savedStateHandle = UnitResultTestFixtures.arguments(unitIndex = 0, isReplay = true),
            completionRepository = completion,
            trainingRepository = training,
            authRepository = auth,
            userRepository = users
        )
            .also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
