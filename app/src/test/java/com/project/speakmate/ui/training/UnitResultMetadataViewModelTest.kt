package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.project.speakmate.data.session.PracticeCompletionTestFixtures
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.repository.UserRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.training.state.UnitResultPresentation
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
class UnitResultMetadataViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()
    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    private val store = ViewModelStore()
    private val completion = FakePracticeCompletionRepository()
    private val training = FakeUnitResultTrainingRepository()
    private val auth = FakeAuthRepository()
    private val users = FakeUserRepository(UnitResultTestFixtures.user())
    private val scenario = PracticeCompletionTestFixtures.scenario

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun gradingImmediatelyUsesTheCallMetadataWithoutWaitingForProgress() = runTest {
        val state = createViewModel().uiState.value
        assertEquals(UnitResultPresentation.PROCESSING, state.presentation)
        assertEquals(scenario.name, state.title)
        assertEquals(scenario.description, state.scenarioDescription)
        assertTrue(state.isReplay)
        assertFalse(state.isSaved)
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun routesWithoutMetadataKeepTheExistingGradingFallback() = runTest {
        val state = createViewModel(arguments = UnitResultTestFixtures.arguments()).uiState.value
        assertEquals(UnitResultPresentation.PROCESSING, state.presentation)
        assertTrue(state.title.isEmpty())
        assertTrue(state.scenarioDescription.isEmpty())
        assertFalse(state.isUnavailable)
    }

    @Test
    fun completionMetadataTakesPrecedenceOverNavigationMetadata() = runTest {
        val graded = UnitResultTestFixtures.completion()
        val arguments = UnitResultTestFixtures.arguments(
            scenarioTitle = training.path.goals[0].title,
            scenarioDescription = training.path.goals[0].canDoDescription
        )
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel(arguments = arguments)
        assertEquals(scenario.name, viewModel.uiState.value.title)
        assertEquals(scenario.description, viewModel.uiState.value.scenarioDescription)
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertEquals(scenario.name, viewModel.uiState.value.title)
        assertEquals(scenario.description, viewModel.uiState.value.scenarioDescription)
    }

    @Test
    fun missingCompletionMetadataFallsBackToTheCallMetadata() = runTest {
        completion.state.value = PracticeCompletionState.Saved(
            UnitResultTestFixtures.completion().copy(training = null)
        )
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertEquals(scenario.name, state.title)
        assertEquals(scenario.description, state.scenarioDescription)
        assertEquals(0, state.completedUnitCount)
    }

    @Test
    fun retryGradingRestoresTheCallMetadataAndClearsThePreviousResult() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel(arguments = UnitResultTestFixtures.arguments(
            scenarioTitle = scenario.name,
            scenarioDescription = scenario.description
        ))
        assertTrue(viewModel.uiState.value.completedUnitCount > 0)
        completion.state.value = PracticeCompletionState.AwaitingGrading(
            reason = InsufficientEvidenceReason.EVALUATION_FAILED,
            expiresAtMillis = 0
        )
        runCurrent()
        viewModel.retryGrading()
        runCurrent()
        val state = viewModel.uiState.value
        assertEquals(UnitResultPresentation.PROCESSING, state.presentation)
        assertEquals(scenario.name, state.title)
        assertEquals(scenario.description, state.scenarioDescription)
        assertTrue(state.criteria.isEmpty())
        assertEquals(0, state.completedUnitCount)
        assertTrue(state.openedGoalAssessmentTitle.isEmpty())
    }

    @Test
    fun retryObservationRetainsTheGradingMetadata() = runTest {
        val viewModel = createViewModel()
        viewModel.retry()
        runCurrent()
        assertEquals(scenario.name, viewModel.uiState.value.title)
        assertEquals(scenario.description, viewModel.uiState.value.scenarioDescription)
        assertTrue(viewModel.uiState.value.isReplay)
    }

    @Test
    fun signingOutClearsTheCallMetadataUntilTheUserSignsInAgain() = runTest {
        val userId = auth.requireCurrentUserId()
        val viewModel = createViewModel()
        auth.signedInUserId.value = null
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.title.isEmpty())
        assertTrue(viewModel.uiState.value.scenarioDescription.isEmpty())
        auth.signedInUserId.value = userId
        runCurrent()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertEquals(scenario.name, viewModel.uiState.value.title)
    }

    @Test
    fun completedUnitCountWaitsForTheServerToConfirmTheOpenAssessment() = runTest {
        val profileGate = CompletableDeferred<Unit>()
        val repository = object : UserRepository by users {
            override suspend fun getUser(userId: String, requireServer: Boolean) =
                profileGate.await().let { users.getUser(userId = userId, requireServer = requireServer) }
        }
        val graded = UnitResultTestFixtures.completion()
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel(
            arguments = UnitResultTestFixtures.arguments(),
            userRepository = repository
        )
        assertEquals(0, viewModel.uiState.value.completedUnitCount)
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(0, viewModel.uiState.value.completedUnitCount)
        profileGate.complete(Unit)
        runCurrent()
        assertEquals(training.path.goals[0].units.size, viewModel.uiState.value.completedUnitCount)
        assertEquals(training.path.goals[0].title, viewModel.uiState.value.openedGoalAssessmentTitle)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun replayDoesNotClaimThatItCompletedTheGoalUnits() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val state = createViewModel().uiState.value
        assertEquals(0, state.completedUnitCount)
        assertTrue(state.openedGoalAssessmentTitle.isEmpty())
        assertEquals(training.path.goals[0].title, state.currentGoalAssessmentTitle)
    }

    private fun createViewModel(
        arguments: SavedStateHandle = UnitResultTestFixtures.arguments(
            isReplay = true,
            scenarioTitle = scenario.name,
            scenarioDescription = scenario.description
        ),
        userRepository: UserRepository = users
    ) = UnitResultViewModel(
        savedStateHandle = arguments,
        completionRepository = completion,
        trainingRepository = training,
        authRepository = auth,
        userRepository = userRepository
    ).also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
