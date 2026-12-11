package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.training.state.UnitResultNextStep
import com.project.speakmate.ui.training.state.UnitResultPresentation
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

@OptIn(ExperimentalCoroutinesApi::class)
class UnitResultMetadataViewModelTest {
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
    private val users = FakeUserRepository(UnitResultTestFixtures.user())

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun gradingImmediatelyUsesReplayFlagWithoutWaitingForProgress() = runTest {
        val state = createViewModel().uiState.value
        assertEquals(UnitResultPresentation.PROCESSING, state.presentation)
        assertTrue(state.isReplay)
        assertFalse(state.isSaved)
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun retryGradingClearsThePreviousResult() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel(arguments = UnitResultTestFixtures.arguments())
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            viewModel.uiState.value.nextStep
        )
        completion.state.value = PracticeCompletionState.AwaitingGrading(
            reason = InsufficientEvidenceReason.EVALUATION_FAILED,
            expiresAtMillis = 0
        )
        runCurrent()
        viewModel.retryGrading()
        runCurrent()
        val state = viewModel.uiState.value
        assertEquals(UnitResultPresentation.PROCESSING, state.presentation)
        assertTrue(state.criteria.isEmpty())
        assertNull(state.nextStep)
    }

    @Test
    fun retryObservationRetainsTheReplayFlag() = runTest {
        val viewModel = createViewModel()
        viewModel.retry()
        runCurrent()
        assertTrue(viewModel.uiState.value.isReplay)
    }

    @Test
    fun signingOutMarksUnavailableUntilTheUserSignsInAgain() = runTest {
        val userId = auth.requireCurrentUserId()
        val viewModel = createViewModel()
        auth.signedInUserId.value = null
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        auth.signedInUserId.value = userId
        runCurrent()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
    }

    @Test
    fun completedUnitCountWaitsForTheServerToConfirmTheOpenAssessment() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        users.getUserGate = profileGate
        val graded = UnitResultTestFixtures.completion()
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel(arguments = UnitResultTestFixtures.arguments())
        assertNull(viewModel.uiState.value.nextStep)
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
        profileGate.complete(Unit)
        runCurrent()
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            viewModel.uiState.value.nextStep
        )
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun replayDoesNotClaimThatItCompletedTheGoalUnits() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val state = createViewModel().uiState.value
        assertEquals(
            UnitResultNextStep.ReplayCurrentGoalAssessment(training.path.goals[0].title),
            state.nextStep
        )
    }

    private fun createViewModel(
        arguments: SavedStateHandle = UnitResultTestFixtures.arguments(isReplay = true)
    ) = UnitResultViewModel(
        savedStateHandle = arguments,
        completionRepository = completion,
        trainingRepository = training,
        authRepository = auth,
        userRepository = users
    ).also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
