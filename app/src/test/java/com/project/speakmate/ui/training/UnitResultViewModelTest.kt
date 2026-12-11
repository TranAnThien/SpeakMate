package com.project.speakmate.ui.training

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.project.speakmate.data.session.PracticeCompletionTestFixtures
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.PracticeCompletionState
import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.repository.PracticeCompletionRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.training.state.UnitResultNextStep
import com.project.speakmate.ui.training.state.UnitResultPresentation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceTimeBy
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
class UnitResultViewModelTest {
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
    fun savedLastUnitPassReadsServerProgressAndShowsTheConfiguredGoalAssessmentTitle() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val state = createViewModel().uiState.value
        assertTrue(state.isSaved)
        assertTrue(state.isLastUnit)
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            state.nextStep
        )
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun savingCanIdentifyTheLastUnitWithoutClaimingThatTheGoalAssessmentIsOpen() = runTest {
        val graded = UnitResultTestFixtures.completion()
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaving)
        assertTrue(viewModel.uiState.value.isLastUnit)
        assertFalse(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertEquals(listOf(false, true), training.serverRequests)
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            viewModel.uiState.value.nextStep
        )
    }

    @Test
    fun savedResultWaitsForConfirmedProgressBeforeNamingTheOpenedAssessment() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            viewModel.uiState.value.nextStep
        )
    }

    @Test
    fun anEarlierUnitDoesNotClaimToOpenTheGoalAssessment() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val state = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0)).uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isLastUnit)
        assertNull(state.nextStep)
    }

    @Test
    fun unconfirmedProgressDoesNotUnlockTheGoalAssessmentInTheResultCopy() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(
                currentGoalOrder = 0,
                currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX,
                stage = TrainingStage.UNIT
            )
        ))
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        assertNull(createViewModel().uiState.value.nextStep)
    }

    @Test
    fun replayDoesNotClaimThatAnAssessmentHasJustOpened() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val state = createViewModel(UnitResultTestFixtures.arguments(isReplay = true)).uiState.value
        assertTrue(state.isReplay)
        assertTrue(state.isSaved)
        assertFalse(state.nextStep is UnitResultNextStep.GoalAssessmentOpened)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun insufficientEvidenceDoesNotReadOrClaimNewProgress() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(
            outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.EVALUATION_FAILED)
        ))
        val state = createViewModel().uiState.value
        assertEquals(UnitResultPresentation.INSUFFICIENT_EVIDENCE, state.presentation)
        assertNull(state.nextStep)
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun progressReadFailureKeepsTheSavedResultAndCanBeRetriedWithoutSavingAgain() = runTest {
        training.failure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertNull(viewModel.uiState.value.nextStep)
        training.failure = null
        viewModel.retry()
        runCurrent()
        assertEquals(
            UnitResultNextStep.GoalAssessmentOpened(
                goalTitle = training.path.goals[0].title,
                completedUnitCount = training.path.goals[0].units.size
            ),
            viewModel.uiState.value.nextStep
        )
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun networkSaveFailureRetriesTheSameAttemptOnceWhileSaving() = runTest {
        val graded = UnitResultTestFixtures.completion()
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.canRetrySave)
        viewModel.retrySave()
        viewModel.retrySave()
        assertEquals(listOf(UnitResultTestFixtures.ATTEMPT_ID), completion.retriedIds)
        assertTrue(viewModel.uiState.value.isSaving)
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertFalse(viewModel.uiState.value.saveFailed)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun permanentSaveFailuresCannotStartAnotherSave() = runTest {
        val viewModel = createViewModel()
        for (reason in listOf(
            PracticeSaveFailure.ACCESS_DENIED,
            PracticeSaveFailure.CONFLICT,
            PracticeSaveFailure.INVALID_COMPLETION
        )) {
            completion.state.value = PracticeCompletionState.SaveFailed(
                completion = UnitResultTestFixtures.completion(),
                reason = reason
            )
            runCurrent()
            assertFalse(viewModel.uiState.value.canRetrySave)
            viewModel.retrySave()
        }
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun retryRecoversAnObservationFailureAndReplacesThePreviousCollector() = runTest {
        var shouldFail = true
        var activeObservers = 0
        val repository = object : PracticeCompletionRepository by completion {
            override fun observeCompletion(attemptId: String) = flow {
                activeObservers++
                try {
                    if (shouldFail) throw IllegalStateException()
                    emitAll(completion.observeCompletion(attemptId))
                } finally {
                    activeObservers--
                }
            }
        }
        val viewModel = createViewModel(repository = repository)
        assertTrue(viewModel.uiState.value.isUnavailable)
        shouldFail = false
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        viewModel.retry()
        runCurrent()
        viewModel.retry()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertEquals(1, activeObservers)
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun aNewCompletionStateCancelsTheOldProgressReadAndClearsItsCopy() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertEquals(1, training.activeRequests)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertFalse(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
    }

    @Test
    fun signingOutCancelsProgressReadsAndHidesThePreviousResult() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        auth.signedInUserId.value = null
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertFalse(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
    }

    @Test
    fun cancellationIsNotConvertedToAnUnavailableResult() = runTest {
        training.failure = CancellationException()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
    }

    @Test
    fun invalidArgumentsShowUnavailableWithoutStartingProgressWork() = runTest {
        assertTrue(createViewModel(arguments = SavedStateHandle()).uiState.value.isUnavailable)
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun leavingTheResultReleasesTheCompletionAndCancelsProgressReads() = runTest {
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        createViewModel()
        store.clear()
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertEquals(listOf(UnitResultTestFixtures.ATTEMPT_ID), completion.releasedIds)
    }

    @Test
    fun replayGradingKeepsItsContextWhenClearingThePreviousResult() = runTest {
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(isReplay = true))
        assertTrue(viewModel.uiState.value.isReplay)
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        assertTrue(viewModel.uiState.value.isReplay)
        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.criteria.isEmpty())
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun retryingReplayGradingKeepsItsContextForThePendingAndProcessingScreens() = runTest {
        completion.state.value = PracticeCompletionState.AwaitingGrading(
            reason = InsufficientEvidenceReason.EVALUATION_FAILED,
            expiresAtMillis = Long.MAX_VALUE
        )
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(isReplay = true))
        assertTrue(viewModel.uiState.value.isReplay)
        assertTrue(viewModel.uiState.value.isAwaitingGrading)
        viewModel.retryGrading()
        runCurrent()
        assertEquals(listOf(UnitResultTestFixtures.ATTEMPT_ID), completion.retriedGradingIds)
        assertTrue(viewModel.uiState.value.isReplay)
        assertFalse(viewModel.uiState.value.isAwaitingGrading)
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun replayUnavailableStateKeepsItsContextAcrossRetryAndSignInChanges() = runTest {
        completion.state.value = PracticeCompletionState.Unavailable
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(isReplay = true))
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        viewModel.retry()
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        auth.signedInUserId.value = null
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        completion.state.value = PracticeCompletionState.Grading
        auth.signedInUserId.value = PracticeCompletionTestFixtures.USER_ID
        runCurrent()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
    }

    @Test
    fun recoveringReplayObservationFailureKeepsTheGradingContextWithoutSavingAgain() = runTest {
        var shouldFail = true
        val repository = object : PracticeCompletionRepository by completion {
            override fun observeCompletion(attemptId: String) = flow {
                if (shouldFail) throw IllegalStateException()
                emitAll(completion.observeCompletion(attemptId))
            }
        }
        val viewModel = createViewModel(
            arguments = UnitResultTestFixtures.arguments(isReplay = true),
            repository = repository
        )
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        shouldFail = false
        viewModel.retry()
        runCurrent()
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertTrue(viewModel.uiState.value.isReplay)
        assertEquals(UnitResultPresentation.PROCESSING, viewModel.uiState.value.presentation)
        assertTrue(completion.retriedIds.isEmpty())
        assertTrue(training.serverRequests.isEmpty())
    }

    @Test
    fun savedEarlierUnitNamesTheNextUnitAndItsGoalFromConfirmedProgress() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val state = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0)).uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isLastUnit)
        assertEquals(
            UnitResultNextStep.UnitOpened(
                unitNumber = 2,
                unitTitle = training.path.goals[0].units[1].title,
                goalTitle = training.path.goals[0].title
            ),
            state.nextStep
        )
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun savingAndSaveFailureDoNotClaimTheNextUnitIsOpenBeforeSaveConfirmation() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        val graded = UnitResultTestFixtures.completion(unitIndex = 0)
        completion.state.value = PracticeCompletionState.Saving(graded)
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0))
        assertNull(viewModel.uiState.value.nextStep)
        completion.state.value = PracticeCompletionState.SaveFailed(graded, reason = PracticeSaveFailure.NETWORK)
        runCurrent()
        assertNull(viewModel.uiState.value.nextStep)
        completion.state.value = PracticeCompletionState.Saved(graded)
        runCurrent()
        assertEquals(
            UnitResultNextStep.UnitOpened(
                unitNumber = 2,
                unitTitle = training.path.goals[0].units[1].title,
                goalTitle = training.path.goals[0].title
            ),
            viewModel.uiState.value.nextStep
        )
        assertEquals(listOf(false, false, true), training.serverRequests)
    }

    @Test
    fun savedEarlierUnitWaitsForTheServerReadBeforeNamingTheNextUnit() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0))
        assertTrue(viewModel.uiState.value.isSaved)
        assertNull(viewModel.uiState.value.nextStep)
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(
            UnitResultNextStep.UnitOpened(
                unitNumber = 2,
                unitTitle = training.path.goals[0].units[1].title,
                goalTitle = training.path.goals[0].title
            ),
            viewModel.uiState.value.nextStep
        )
    }

    @Test
    fun lockedOrAlreadyCompletedNextUnitsAreNotPresentedAsNewlyOpened() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        for (progress in listOf(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 0, stage = TrainingStage.UNIT),
            TrainingProgress(
                currentGoalOrder = 0,
                currentUnitOrder = UnitResultTestFixtures.LAST_UNIT_INDEX,
                stage = TrainingStage.UNIT
            )
        )) {
            users.setUser(UnitResultTestFixtures.user(progress))
            val state = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0)).uiState.value
            assertTrue(state.isSaved)
            assertNull(state.nextStep)
        }
    }

    @Test
    fun missingProgressDoesNotClaimTheNextUnitHasOpened() = runTest {
        users.setUser(UnitResultTestFixtures.user().copy(trainingProgress = null))
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val state = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0)).uiState.value
        assertTrue(state.isSaved)
        assertFalse(state.isUnavailable)
        assertNull(state.nextStep)
    }

    @Test
    fun replayOfAnEarlierUnitDoesNotClaimToOpenTheCurrentUnit() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val state = createViewModel(
            UnitResultTestFixtures.arguments(unitIndex = 0, isReplay = true)
        ).uiState.value
        assertTrue(state.isReplay)
        assertTrue(state.isSaved)
        assertFalse(state.nextStep is UnitResultNextStep.UnitOpened)
        assertEquals(listOf(true), training.serverRequests)
    }

    @Test
    fun nextUnitProgressReadFailureCanBeRetriedWithoutSavingTheAttemptAgain() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        training.failure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0))
        assertTrue(viewModel.uiState.value.isSaved)
        assertFalse(viewModel.uiState.value.isUnavailable)
        assertNull(viewModel.uiState.value.nextStep)
        training.failure = null
        viewModel.retry()
        runCurrent()
        assertEquals(
            UnitResultNextStep.UnitOpened(
                unitNumber = 2,
                unitTitle = training.path.goals[0].units[1].title,
                goalTitle = training.path.goals[0].title
            ),
            viewModel.uiState.value.nextStep
        )
        assertTrue(completion.retriedIds.isEmpty())
    }

    @Test
    fun aNewCompletionStateClearsTheOpenedUnitDetails() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0))
        assertEquals(
            UnitResultNextStep.UnitOpened(
                unitNumber = 2,
                unitTitle = training.path.goals[0].units[1].title,
                goalTitle = training.path.goals[0].title
            ),
            viewModel.uiState.value.nextStep
        )
        completion.state.value = PracticeCompletionState.Grading
        runCurrent()
        assertNull(viewModel.uiState.value.nextStep)
    }

    @Test
    fun signingOutCancelsTheNextUnitReadWithoutPublishingItsDetails() = runTest {
        users.setUser(UnitResultTestFixtures.user(
            TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 1, stage = TrainingStage.UNIT)
        ))
        training.pathGate = CompletableDeferred()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion(unitIndex = 0))
        val viewModel = createViewModel(UnitResultTestFixtures.arguments(unitIndex = 0))
        auth.signedInUserId.value = null
        runCurrent()
        training.pathGate?.complete(Unit)
        runCurrent()
        assertEquals(0, training.activeRequests)
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertNull(viewModel.uiState.value.nextStep)
    }

    @Test
    fun retryingGradingSetsRetryingFlagUntilOutcomeArrives() = runTest {
        completion.state.value = PracticeCompletionState.RetryingGrading
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isRetryingGrading)
        assertFalse(viewModel.uiState.value.isAwaitingGrading)
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        runCurrent()
        assertFalse(viewModel.uiState.value.isRetryingGrading)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun expiredAwaitingGradingShowsEvidenceExpiredUntilAcknowledged() = runTest {
        completion.state.value = PracticeCompletionState.AwaitingGrading(
            reason = InsufficientEvidenceReason.EVALUATION_FAILED,
            expiresAtMillis = System.currentTimeMillis() - 1_000L
        )
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.isEvidenceExpired)
        viewModel.acknowledgeExpired()
        runCurrent()
        assertFalse(viewModel.uiState.value.isEvidenceExpired)
    }

    @Test
    fun saveFailedWithNextRetryTimestampPublishesCountdownSeconds() = runTest {
        val graded = UnitResultTestFixtures.completion()
        completion.state.value = PracticeCompletionState.SaveFailed(
            completion = graded,
            reason = PracticeSaveFailure.NETWORK,
            nextRetryAtEpochMillis = System.currentTimeMillis() + 5_000L
        )
        val viewModel = createViewModel()
        val countdown = viewModel.uiState.value.retryCountdownSeconds
        assertTrue(countdown != null && countdown in 1..5)
    }

    @Test
    fun progressReadFailureSetsProgressReadErrorAndRetryClearsIt() = runTest {
        training.failure = IllegalStateException()
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertTrue(viewModel.uiState.value.progressReadError)
        training.failure = null
        viewModel.retry()
        runCurrent()
        assertFalse(viewModel.uiState.value.progressReadError)
    }

    @Test
    fun showAndHideDetailToggleDetailVisibility() = runTest {
        completion.state.value = PracticeCompletionState.Saved(UnitResultTestFixtures.completion())
        val viewModel = createViewModel()
        assertFalse(viewModel.uiState.value.isDetailVisible)
        viewModel.showDetail()
        assertTrue(viewModel.uiState.value.isDetailVisible)
        viewModel.hideDetail()
        assertFalse(viewModel.uiState.value.isDetailVisible)
    }

    @Test
    fun signingOutCancelsPendingExpiryAndCountdownJobs() = runTest {
        completion.state.value = PracticeCompletionState.AwaitingGrading(
            reason = InsufficientEvidenceReason.EVALUATION_FAILED,
            expiresAtMillis = System.currentTimeMillis() + 5_000L
        )
        val viewModel = createViewModel()
        auth.signedInUserId.value = null
        runCurrent()
        advanceTimeBy(10_000L)
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertFalse(viewModel.uiState.value.isEvidenceExpired)
        assertNull(viewModel.uiState.value.retryCountdownSeconds)

        auth.signedInUserId.value = "user-2"
        completion.state.value = PracticeCompletionState.SaveFailed(
            completion = UnitResultTestFixtures.completion(),
            reason = PracticeSaveFailure.NETWORK,
            nextRetryAtEpochMillis = System.currentTimeMillis() + 5_000L
        )
        runCurrent()
        auth.signedInUserId.value = null
        runCurrent()
        advanceTimeBy(10_000L)
        runCurrent()
        assertTrue(viewModel.uiState.value.isUnavailable)
        assertNull(viewModel.uiState.value.retryCountdownSeconds)
    }

    private fun createViewModel(
        arguments: SavedStateHandle = UnitResultTestFixtures.arguments(),
        repository: PracticeCompletionRepository = completion
    ) = UnitResultViewModel(
        savedStateHandle = arguments,
        completionRepository = repository,
        trainingRepository = training,
        authRepository = auth,
        userRepository = users
    ).also { store.put(UnitResultTestFixtures.VIEW_MODEL_KEY, it) }
}
