package com.project.speakmate.ui.placement

import androidx.lifecycle.ViewModelStore
import com.project.speakmate.data.repository.AssessmentGradingRepositoryImpl
import com.project.speakmate.data.session.AssessmentGradingManager
import com.project.speakmate.domain.model.AssessmentGradingState
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.repository.AssessmentGradingRepository
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.domain.model.InsufficientEvidenceReason
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.domain.model.ReassessmentTransition
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.rules.PlacementTestFixtures
import com.project.speakmate.domain.rules.PracticeCompletionRules
import com.project.speakmate.domain.rules.ReassessmentTestFixtures
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeSpeakingAssessmentRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.TrainingTestFixtures
import com.project.speakmate.ui.placement.state.ReassessmentNavigation
import com.project.speakmate.ui.placement.state.ReassessmentDialog
import com.project.speakmate.ui.placement.state.ReassessmentPhase
import com.project.speakmate.domain.model.PracticeRecoveryReason
import com.project.speakmate.utils.AppConstant
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.util.Date
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReassessmentViewModelTest {
    companion object {
        private const val NOW_MILLIS = 20_000L
        private const val AUDIO_ID = "reassessment-audio"
        private const val VIEW_MODEL_KEY = "reassessment"
    }

    private val testDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(testDispatcher)
    private val store = ViewModelStore()
    private val auth = FakeAuthRepository(ReassessmentTestFixtures.getUser(SpeakingLevel.A2).userId)
    private val users = FakeUserRepository(ReassessmentTestFixtures.getUser(SpeakingLevel.A2))
    private val tasks = FakeAssessmentTaskRepository()
    private val scenarios = FakeScenarioRepository()
    private val assessments = FakeSpeakingAssessmentRepository(PlacementTestFixtures.getOutcome(AssessmentResult.PASS))
    private val training =
        FakeTrainingRepository(
            path = TrainingTestFixtures.getProgressPath(),
            imageResult = Result.success(""),
            copyRequestedLevel = true
        )
    private val clock = mockk<Clock>()

    @Before
    fun setupClock() {
        every { clock.millis() } answers { NOW_MILLIS + testDispatcher.scheduler.currentTime }
    }

    @After
    fun clearViewModel() {
        store.clear()
    }

    @Test
    fun eligibleLevelsOpenIntroductionAndB2NeverStarts() = runTest {
        for (level in SpeakingLevel.entries) {
            users.setUser(ReassessmentTestFixtures.getUser(level))
            val viewModel = createViewModel()
            runCurrent()
            if (level in listOf(SpeakingLevel.A1, SpeakingLevel.A2, SpeakingLevel.B1)) {
                assertEquals(ReassessmentPhase.INTRODUCTION, viewModel.uiState.value.phase)
                viewModel.start()
                runCurrent()
                assertEquals(level, viewModel.uiState.value.assessment?.currentTask?.targetLevel)
            } else {
                assertTrue(viewModel.uiState.value.result is ReassessmentTransition.NotEligible)
                viewModel.start()
                runCurrent()
                assertNull(viewModel.uiState.value.scenario)
            }
            store.clear()
            runCurrent()
        }
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun incompletePathCannotStartReassessment() = runTest {
        for (stage in listOf(TrainingStage.UNIT, TrainingStage.GOAL_ASSESSMENT)) {
            users.setUser(ReassessmentTestFixtures.getUser(SpeakingLevel.A2, TrainingProgress(0, 0, stage)))
            val viewModel = createViewModel()
            runCurrent()
            assertEquals(ReassessmentTransition.NotEligible(ReassessmentTransition.EligibilityReason.PATH_NOT_COMPLETED), viewModel.uiState.value.result)
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun invalidProgressCannotStartEvenWhenItsStageSaysCompleted() = runTest {
        users.setUser(ReassessmentTestFixtures.getUser(SpeakingLevel.A2, TrainingProgress(-1, 0, TrainingStage.PATH_COMPLETED)))
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(ReassessmentPhase.ERROR, viewModel.uiState.value.phase)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun promotionWritesOnlyTheFinalConfirmationCriteriaAndInitializesTheNewPath() = runTest {
        val viewModel = start(this)
        assertEquals(ReassessmentStep.CURRENT_CONFIRMATION, viewModel.uiState.value.assessment?.step)
        passAndContinue(viewModel, this)
        assertEquals(0, users.saveCalls)
        val probeScenario = viewModel.uiState.value.scenario?.scenarioId
        assertEquals(SpeakingLevel.B1, viewModel.uiState.value.assessment?.currentTask?.targetLevel)
        passAndContinue(viewModel, this)
        assertEquals(0, users.saveCalls)
        assertEquals(ReassessmentStep.NEXT_CONFIRMATION, viewModel.uiState.value.assessment?.step)
        assertNotEquals(probeScenario, viewModel.uiState.value.scenario?.scenarioId)
        val finalCriteria = assessments.outcome as AssessmentOutcome.Evaluated
        assessments.outcome = finalCriteria.copy(criteria = finalCriteria.criteria.copy(rangeMet = false))
        viewModel.submitCallResult(session())
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(1, users.saveCalls)
        assertEquals(SpeakingLevel.B1, users.savedLevel)
        assertEquals((assessments.outcome as AssessmentOutcome.Evaluated).criteria, users.savedCriteria)
        assertEquals(NOW_MILLIS, users.savedAtMillis)
        assertEquals(TrainingProgress(0, 0, TrainingStage.UNIT), users.savedProgress)
        assertEquals(true, users.savedIsPromotion)
        assertEquals(listOf(SpeakingLevel.A2, SpeakingLevel.B1, SpeakingLevel.B1), assessments.evidence.map { it.targetLevel })
        assertTrue(assessments.evidence.all { it.requiredActions.isEmpty() })
        assertEquals(listOf(AUDIO_ID, AUDIO_ID, AUDIO_ID), assessments.clearedAudioIds)
    }

    @Test
    fun eachEligibleLevelPromotesOnlyToItsImmediateSuccessor() = runTest {
        for (level in listOf(SpeakingLevel.A1, SpeakingLevel.A2, SpeakingLevel.B1)) {
            users.setUser(ReassessmentTestFixtures.getUser(level))
            val viewModel = complete(this)
            assertTrue(viewModel.uiState.value.isSaved)
            assertEquals(level.getNextLevel(), users.savedLevel)
            store.clear()
            runCurrent()
        }
    }

    @Test
    fun partialOrFailAtAnyStepEndsWithoutWritingOrLoweringTheLevel() = runTest {
        for (step in ReassessmentStep.entries) {
            for (result in listOf(AssessmentResult.PARTIAL, AssessmentResult.FAIL)) {
                assessments.outcome = PlacementTestFixtures.getOutcome(AssessmentResult.PASS)
                val viewModel = start(this)
                repeat(step.ordinal) { passAndContinue(viewModel, this) }
                assessments.outcome = PlacementTestFixtures.getOutcome(result)
                viewModel.submitCallResult(session())
                runCurrent()
                assertEquals(ReassessmentTransition.NotPromoted(step, result), viewModel.uiState.value.result)
                assertEquals(SpeakingLevel.A2, viewModel.uiState.value.currentLevel)
                assertEquals(0, users.saveCalls)
                viewModel.retryTask()
                runCurrent()
                assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
                store.clear()
                runCurrent()
            }
        }
    }

    @Test
    fun noSpeechAndOtherNullOutcomesShareTwoRetriesOnTheSameTask() = runTest {
        val viewModel = start(this)
        val task = viewModel.uiState.value.assessment?.currentTask
        for (attempt in 0..2) {
            assessments.outcome = AssessmentOutcome.InsufficientEvidence(if (attempt == 1) InsufficientEvidenceReason
                .EVALUATION_FAILED else InsufficientEvidenceReason.NO_USER_SPEECH)
            viewModel.submitCallResult(session().copy(hasUserSpeech = false, outcome = CallOutcome.CANCELLED))
            runCurrent()
            if (attempt < 2) {
                assertTrue(viewModel.uiState.value.result is ReassessmentTransition.RetryTask)
                viewModel.retryTask()
                runCurrent()
                assertEquals(task, viewModel.uiState.value.assessment?.currentTask)
            } else {
                assertEquals(ReassessmentTransition.Stopped(ReassessmentTransition.StopReason.TECHNICAL_RETRY_LIMIT), viewModel.uiState.value.result)
                viewModel.retryTask()
                runCurrent()
                assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
            }
        }
        assertEquals(3, assessments.evaluations)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun aValidTaskResetsTheRetryBudgetForTheNextStep() = runTest {
        val viewModel = start(this)
        assessments.outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.NO_USER_SPEECH)
        repeat(2) {
            viewModel.submitCallResult(session())
            runCurrent()
            viewModel.retryTask()
            runCurrent()
        }
        assessments.outcome = PlacementTestFixtures.getOutcome(AssessmentResult.PASS)
        passAndContinue(viewModel, this)
        assertEquals(0, viewModel.uiState.value.assessment?.technicalRetryCount)
        assessments.outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.NO_USER_SPEECH)
        viewModel.submitCallResult(session())
        runCurrent()
        assertTrue(viewModel.uiState.value.result is ReassessmentTransition.RetryTask)
        assertEquals(1, viewModel.uiState.value.assessment?.technicalRetryCount)
    }

    @Test
    fun failedSaveRetriesTheSameConclusionWithoutRegrading() = runTest {
        users.saveFailure = IllegalStateException()
        val viewModel = complete(this)
        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.isSaveFailed)
        val result = viewModel.uiState.value.result
        users.saveFailure = null
        users.saveGate = CompletableDeferred()
        viewModel.retrySave()
        viewModel.retrySave()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaving)
        assertEquals(2, users.saveCalls)
        users.saveGate?.complete(Unit)
        runCurrent()
        assertEquals(result, viewModel.uiState.value.result)
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(NOW_MILLIS, users.savedAtMillis)
        assertEquals(3, assessments.evaluations)
    }

    @Test
    fun retryAfterLostAcknowledgementKeepsTheSameTimestampAndAcceptsItsOwnSavedReceipt() = runTest {
        users.saveFailure = IllegalStateException()
        val viewModel = complete(this)
        val result = viewModel.uiState.value.result as ReassessmentTransition.Promoted
        users.setUser(ReassessmentTestFixtures.getUser(result.newLevel, TrainingProgress(0, 1, TrainingStage.UNIT)).copy(
            lastAssessedAt = Date(result.lastAssessedAtMillis), latestAssessmentCriteria = result.latestAssessmentCriteria
        ))
        users.saveFailure = null
        viewModel.retrySave()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(2, users.saveCalls)
        assertEquals(result.lastAssessedAtMillis, users.savedAtMillis)
        assertEquals(3, assessments.evaluations)
    }

    @Test
    fun changedProfileCannotBeOverwrittenByAnOldUnsavedConclusion() = runTest {
        users.saveFailure = IllegalStateException()
        val viewModel = complete(this)
        users.setUser(ReassessmentTestFixtures.getUser(SpeakingLevel.B2))
        users.saveFailure = null
        viewModel.retrySave()
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaveFailed)
        assertFalse(viewModel.uiState.value.isSaved)
        assertEquals(1, users.saveCalls)
    }

    @Test
    fun missingDifferentConfirmationScenarioStopsWithoutPromotion() = runTest {
        tasks.tasks = tasks.tasks.filter { it.targetLevel != SpeakingLevel.B1 } + listOf(ReassessmentTestFixtures.getTask(SpeakingLevel.B1))
        val viewModel = start(this)
        passAndContinue(viewModel, this)
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(ReassessmentTransition.Stopped(ReassessmentTransition.StopReason.NO_TASK_AVAILABLE), viewModel.uiState.value.result)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun duplicateCallCompletionCannotGradeOrAdvanceTwice() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(1, assessments.evaluations)
        assessments.gate?.complete(Unit)
        runCurrent()
        assertEquals(ReassessmentStep.NEXT_PROBE, viewModel.uiState.value.assessment?.step)
    }

    @Test
    fun retryIsOfferedAfterAudioCleanupSoTheFirstTapCanStartTheTask() = runTest {
        val viewModel = start(this)
        assessments.outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.NO_USER_SPEECH)
        assessments.clearGate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(ReassessmentPhase.GRADING, viewModel.uiState.value.phase)
        assessments.clearGate?.complete(Unit)
        runCurrent()
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        viewModel.retryTask()
        runCurrent()
        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
    }

    @Test
    fun exitingDuringGradingCancelsTheAttemptAndClearsTemporaryAudio() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()
        viewModel.exit()
        runCurrent()
        assertEquals(ReassessmentDialog.DiscardRecording, viewModel.uiState.value.activeDialog)
        assertEquals(ReassessmentPhase.GRADING, viewModel.uiState.value.phase)
        assertEquals(emptyList<String>(), assessments.clearedAudioIds)
        viewModel.discardAssessment()
        runCurrent()
        assertEquals(ReassessmentPhase.CLOSED, viewModel.uiState.value.phase)
        assertEquals(listOf(AUDIO_ID), assessments.clearedAudioIds)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun signingOutCancelsGradingAndHidesThePreviousTask() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()
        auth.signedInUserId.value = null
        runCurrent()
        assessments.gate?.complete(Unit)
        runCurrent()
        assertNull(viewModel.uiState.value.assessment)
        assertEquals(listOf(AUDIO_ID), assessments.clearedAudioIds)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun assessmentExceptionsBecomeRetryableNullInsteadOfStickingInGrading() = runTest {
        val viewModel = start(this)
        assessments.failure = IllegalStateException()
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.result is ReassessmentTransition.RetryTask)
        assertEquals(emptyList<String>(), assessments.clearedAudioIds)
        assertEquals(InsufficientEvidenceReason.EVALUATION_FAILED, viewModel.uiState.value.pendingGradingReason)
    }

    @Test
    fun scenarioFailureCanRetryTheSameTaskWithoutRestartingTheFlow() = runTest {
        val viewModel = createViewModel()
        runCurrent()
        scenarios.failure = IllegalStateException()
        viewModel.start()
        runCurrent()
        assertEquals(ReassessmentPhase.ERROR, viewModel.uiState.value.phase)
        val task = viewModel.uiState.value.assessment?.currentTask
        scenarios.failure = null
        viewModel.retryLoad()
        runCurrent()
        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
        assertEquals(task, viewModel.uiState.value.assessment?.currentTask)
    }

    @Test
    fun reenteringAfterExitStartsAtCurrentLevelConfirmation() = runTest {
        val first = start(this)
        passAndContinue(first, this)
        first.exit()
        store.clear()
        runCurrent()
        val second = start(this)
        assertEquals(ReassessmentStep.CURRENT_CONFIRMATION, second.uiState.value.assessment?.step)
        assertEquals(0, users.saveCalls)
    }

    @Test
    fun exitSetsPendingNavigationSurvivingStopAndBackRemainsActive() = runTest {
        val viewModel = start(this)

        viewModel.exit()
        runCurrent()

        assertEquals(ReassessmentPhase.CLOSED, viewModel.uiState.value.phase)
        assertEquals(ReassessmentNavigation.RETURN_TO_PATH, viewModel.uiState.value.pendingNavigation)

        viewModel.exit()
        assertEquals(ReassessmentNavigation.RETURN_TO_PATH, viewModel.consumePendingNavigation())
        assertNull(viewModel.uiState.value.pendingNavigation)
        assertNull(viewModel.consumePendingNavigation())

        viewModel.exit()
        assertEquals(ReassessmentNavigation.RETURN_TO_PATH, viewModel.consumePendingNavigation())
    }

    @Test
    fun openProfileAndPromotedExitSetMatchingPendingNavigation() = runTest {
        val promoted = complete(this)
        promoted.exit()
        assertEquals(ReassessmentNavigation.OPEN_PROMOTED_PATH, promoted.consumePendingNavigation())
        assertNull(promoted.consumePendingNavigation())

        promoted.openProfile()
        assertEquals(ReassessmentNavigation.OPEN_PROFILE, promoted.consumePendingNavigation())
        assertNull(promoted.consumePendingNavigation())
    }

    @Test
    fun gradingUsesTheCurrentTaskOwnerAndAudioRetentionDeadline() = runTest {
        val viewModel = start(this)
        val task = requireNotNull(viewModel.uiState.value.assessment?.currentTask)
        val call = session()
        viewModel.submitCallResult(call)
        runCurrent()
        val evidence = assessments.evidence.single()
        assertEquals(task.targetLevel, evidence.targetLevel)
        assertEquals(task.communicativeGoal, evidence.communicativeGoal)
        assertEquals(auth.requireCurrentUserId(), evidence.userId)
        assertEquals(NOW_MILLIS + AppConstant.ASSESSMENT_RETENTION_MILLIS, evidence.expiresAtMillis)
        assertEquals(call.outcome, evidence.callOutcome)
        assertEquals(call.assessmentAudioId, evidence.assessmentAudioId)
        assertEquals(call.assessmentAudioDurationMillis, evidence.audioDurationMillis)
        assertEquals(call.transcript, evidence.transcript)
        assertTrue(evidence.requiredActions.isEmpty())
    }

    @Test
    fun backWhileGradingWaitsForConfirmationAndCanKeepGrading() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()

        viewModel.exit()
        assertEquals(ReassessmentPhase.GRADING, viewModel.uiState.value.phase)
        assertEquals(ReassessmentDialog.DiscardRecording, viewModel.uiState.value.activeDialog)
        assertNull(viewModel.uiState.value.pendingNavigation)

        viewModel.dismissDialog()
        assertNull(viewModel.uiState.value.activeDialog)
        assessments.gate?.complete(Unit)
        runCurrent()
        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
        assertEquals(1, assessments.evaluations)
    }

    @Test
    fun confirmedDiscardCancelsGradingAndRejectsItsLateResult() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()
        viewModel.exit()
        viewModel.discardAssessment()
        runCurrent()

        assertEquals(ReassessmentPhase.CLOSED, viewModel.uiState.value.phase)
        assertEquals(ReassessmentNavigation.RETURN_TO_PATH, viewModel.consumePendingNavigation())
        assertNull(viewModel.uiState.value.activeDialog)
        assessments.gate?.complete(Unit)
        runCurrent()
        assertEquals(ReassessmentPhase.CLOSED, viewModel.uiState.value.phase)
        assertEquals(0, users.saveCalls)
        assertTrue(assessments.clearedAudioIds.contains(AUDIO_ID))
    }

    @Test
    fun pendingGradingAlsoRequiresDiscardConfirmation() = runTest {
        val viewModel = start(this)
        assessments.outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.EVALUATION_FAILED)
        viewModel.submitCallResult(session())
        runCurrent()

        viewModel.exit()
        assertEquals(ReassessmentDialog.DiscardRecording, viewModel.uiState.value.activeDialog)
        assertEquals(InsufficientEvidenceReason.EVALUATION_FAILED, viewModel.uiState.value.pendingGradingReason)
        viewModel.dismissDialog()
        assessments.outcome = PlacementTestFixtures.getOutcome(AssessmentResult.PASS)
        viewModel.retryGrading()
        runCurrent()
        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
        assertNull(viewModel.uiState.value.activeDialog)
    }

    @Test
    fun gradingCompletionDismissesAnOpenDiscardDialog() = runTest {
        val viewModel = start(this)
        assessments.gate = CompletableDeferred()
        viewModel.submitCallResult(session())
        runCurrent()
        viewModel.exit()
        assessments.gate?.complete(Unit)
        runCurrent()

        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
        assertNull(viewModel.uiState.value.activeDialog)
        viewModel.discardAssessment()
        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
    }

    @Test
    fun saveFailureCanStayAndRetryBeforeConfirmingDiscard() = runTest {
        users.saveFailure = IllegalStateException()
        val viewModel = complete(this)
        val result = viewModel.uiState.value.result
        viewModel.exit()
        assertEquals(ReassessmentDialog.DiscardResult, viewModel.uiState.value.activeDialog)
        assertNull(viewModel.uiState.value.pendingNavigation)

        viewModel.dismissDialog()
        viewModel.retrySave()
        runCurrent()
        assertEquals(result, viewModel.uiState.value.result)
        assertEquals(2, users.saveCalls)
        viewModel.exit()
        viewModel.discardAssessment()
        runCurrent()
        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS)
        runCurrent()
        assertEquals(ReassessmentPhase.CLOSED, viewModel.uiState.value.phase)
        assertEquals(ReassessmentNavigation.RETURN_TO_PATH, viewModel.consumePendingNavigation())
        assertNull(viewModel.uiState.value.recoveryProblem)
        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun backWhileSavingCannotDiscardAnUnconfirmedWrite() = runTest {
        users.saveGate = CompletableDeferred()
        val viewModel = complete(this)
        viewModel.exit()
        viewModel.openProfile()
        assertTrue(viewModel.uiState.value.isSaving)
        assertNull(viewModel.uiState.value.activeDialog)
        assertNull(viewModel.uiState.value.pendingNavigation)

        users.saveGate?.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        viewModel.openProfile()
        assertEquals(ReassessmentNavigation.OPEN_PROFILE, viewModel.consumePendingNavigation())
    }

    @Test
    fun saveRetriesDoNotExtendTheDeadlineFromTheAssessmentStart() = runTest {
        users.saveFailure = IllegalStateException()
        val viewModel = start(this)
        passAndContinue(viewModel, this)
        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS / 2)
        passAndContinue(viewModel, this)
        viewModel.submitCallResult(session())
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaveFailed)

        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS / 2 - 1L)
        viewModel.retrySave()
        runCurrent()
        assertEquals(2, users.saveCalls)
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        viewModel.exit()
        advanceTimeBy(1L)
        runCurrent()

        assertEquals(ReassessmentPhase.ERROR, viewModel.uiState.value.phase)
        assertEquals(PracticeRecoveryReason.ASSESSMENT_EXPIRED, viewModel.uiState.value.recoveryProblem)
        assertNull(viewModel.uiState.value.activeDialog)
        assertNull(viewModel.uiState.value.result)
        viewModel.retrySave()
        assertEquals(2, users.saveCalls)
        viewModel.retryLoad()
        runCurrent()
        assertEquals(ReassessmentPhase.INTRODUCTION, viewModel.uiState.value.phase)
        viewModel.start()
        runCurrent()
        assertEquals(ReassessmentStep.CURRENT_CONFIRMATION, viewModel.uiState.value.assessment?.step)
    }

    @Test
    fun expiryCancelsASaveInFlightAndDoesNotPublishLateSuccess() = runTest {
        users.saveGate = CompletableDeferred()
        val viewModel = complete(this)
        assertTrue(viewModel.uiState.value.isSaving)
        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS)
        runCurrent()

        assertEquals(PracticeRecoveryReason.ASSESSMENT_EXPIRED, viewModel.uiState.value.recoveryProblem)
        assertFalse(viewModel.uiState.value.isSaving)
        assertFalse(viewModel.uiState.value.isSaved)
        users.saveGate?.complete(Unit)
        runCurrent()
        assertFalse(viewModel.uiState.value.isSaved)
        assertNull(users.savedLevel)
    }

    @Test
    fun confirmedSaveCancelsTheResultExpiryTimer() = runTest {
        val viewModel = complete(this)
        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        assertNull(viewModel.uiState.value.recoveryProblem)
    }

    @Test
    fun completedSaveAfterClockCrossesExpiryStillPublishesSavedResult() = runTest {
        users.saveGate = CompletableDeferred()
        val viewModel = complete(this)
        assertTrue(viewModel.uiState.value.isSaving)
        every { clock.millis() } returns NOW_MILLIS + AppConstant.ASSESSMENT_RETENTION_MILLIS + 1L
        users.saveGate?.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        assertNull(viewModel.uiState.value.recoveryProblem)
        assertEquals(SpeakingLevel.B1, users.savedLevel)
    }

    @Test
    fun newStepsAndRecordingRetriesClearThePreviousAudioLimit() = runTest {
        val viewModel = start(this)
        repeat(2) {
            viewModel.submitCallResult(session().copy(hasReachedAssessmentAudioLimit = true))
            runCurrent()
            assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
            assertFalse(viewModel.uiState.value.hasReachedAudioLimit)
            viewModel.continueAssessment()
            runCurrent()
            assertFalse(viewModel.uiState.value.hasReachedAudioLimit)
        }
        assessments.outcome = AssessmentOutcome.InsufficientEvidence(InsufficientEvidenceReason.NO_USER_SPEECH)
        viewModel.submitCallResult(session().copy(hasReachedAssessmentAudioLimit = true))
        runCurrent()
        assertTrue(viewModel.uiState.value.hasReachedAudioLimit)
        viewModel.retryTask()
        runCurrent()
        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
        assertFalse(viewModel.uiState.value.hasReachedAudioLimit)
    }

    @Test
    fun gradingExpiryDoesNotAffectIntroductionWithoutActiveAssessment() = runTest {
        val gradingState = MutableStateFlow(AssessmentGradingState())
        val gradingRepository = mockk<AssessmentGradingRepository>(relaxed = true)
        every { gradingRepository.gradingState } returns gradingState
        val viewModel =
            ReassessmentViewModel(
                authRepository = auth,
                userRepository = users,
                taskRepository = tasks,
                scenarioRepository = scenarios,
                assessmentRepository = gradingRepository,
                trainingRepository = training,
                clock = clock
            ).also { store.put(VIEW_MODEL_KEY, it) }
        runCurrent()
        assertEquals(ReassessmentPhase.INTRODUCTION, viewModel.uiState.value.phase)

        gradingState.value = AssessmentGradingState(isExpired = true)
        runCurrent()

        assertEquals(ReassessmentPhase.INTRODUCTION, viewModel.uiState.value.phase)
        assertNull(viewModel.uiState.value.recoveryProblem)
    }

    @Test
    fun startingReassessmentReadsProfileEligibilityAndTasksOnce() = runTest {
        val viewModel = createViewModel()
        runCurrent()
        users.getUserServerRequests.clear()
        training.serverRequests.clear()
        tasks.getAssessmentTasksCalls = 0

        viewModel.start()
        runCurrent()

        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
        assertEquals(listOf(true), users.getUserServerRequests)
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(1, tasks.getAssessmentTasksCalls)
    }

    @Test
    fun continuingToNextStepReloadsProfileEligibilityAndTasks() = runTest {
        val viewModel = start(this)
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
        users.getUserServerRequests.clear()
        training.serverRequests.clear()
        tasks.getAssessmentTasksCalls = 0

        viewModel.continueAssessment()
        runCurrent()

        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
        assertEquals(listOf(true), users.getUserServerRequests)
        assertEquals(listOf(true), training.serverRequests)
        assertEquals(1, tasks.getAssessmentTasksCalls)
    }

    @Test
    fun resultStillExpiresWhenClearingGradingThrows() = runTest {
        users.saveFailure = IllegalStateException()
        val gradingState = MutableStateFlow(AssessmentGradingState())
        val gradingRepository = mockk<AssessmentGradingRepository>()
        var shouldFailClear = false
        every { gradingRepository.gradingState } returns gradingState
        coEvery {
            gradingRepository.gradeCallResult(any(), any(), any(), any())
        } returns PlacementTestFixtures.getOutcome(AssessmentResult.PASS)
        every { gradingRepository.clear() } answers {
            if (shouldFailClear) throw IllegalStateException("clear failed")
        }
        val viewModel =
            ReassessmentViewModel(
                authRepository = auth,
                userRepository = users,
                taskRepository = tasks,
                scenarioRepository = scenarios,
                assessmentRepository = gradingRepository,
                trainingRepository = training,
                clock = clock
            ).also { store.put(VIEW_MODEL_KEY, it) }
        runCurrent()
        viewModel.start()
        runCurrent()
        repeat(2) { passAndContinue(viewModel, this) }
        viewModel.submitCallResult(session())
        runCurrent()
        assertEquals(ReassessmentPhase.RESULT, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.isSaveFailed)

        shouldFailClear = true
        advanceTimeBy(AppConstant.ASSESSMENT_RETENTION_MILLIS)
        runCurrent()

        assertEquals(ReassessmentPhase.ERROR, viewModel.uiState.value.phase)
        assertEquals(PracticeRecoveryReason.ASSESSMENT_EXPIRED, viewModel.uiState.value.recoveryProblem)
        assertNull(viewModel.uiState.value.result)
        shouldFailClear = false
    }

    private fun createViewModel() = ReassessmentViewModel(
        authRepository = auth,
        userRepository = users,
        taskRepository = tasks,
        scenarioRepository = scenarios,
        assessmentRepository = AssessmentGradingRepositoryImpl(
            AssessmentGradingManager(
                applicationScope = CoroutineScope(Dispatchers.Main),
                assessmentRepository = assessments,
                authRepository = auth,
                clock = clock
            )
        ),
        trainingRepository = training,
        clock = clock
    ).also {
        store.put(VIEW_MODEL_KEY, it)
    }

    private fun start(scope: TestScope): ReassessmentViewModel {
        val viewModel = createViewModel()
        scope.runCurrent()
        viewModel.start()
        scope.runCurrent()
        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
        return viewModel
    }

    private fun passAndContinue(viewModel: ReassessmentViewModel, scope: TestScope) {
        viewModel.submitCallResult(session())
        scope.runCurrent()
        assertEquals(ReassessmentPhase.NEXT_TASK, viewModel.uiState.value.phase)
        viewModel.continueAssessment()
        scope.runCurrent()
        assertEquals(ReassessmentPhase.CALLING, viewModel.uiState.value.phase)
    }

    private fun complete(scope: TestScope): ReassessmentViewModel {
        val viewModel = start(scope)
        repeat(2) { passAndContinue(viewModel, scope) }
        viewModel.submitCallResult(session())
        scope.runCurrent()
        return viewModel
    }

    private fun session() = CallSessionState(
        state = CallState.ENDED, outcome = CallOutcome.COMPLETED, hasUserSpeech = true,
        assessmentAudioId = AUDIO_ID, assessmentAudioDurationMillis = NOW_MILLIS
    )
}
