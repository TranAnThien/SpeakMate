package com.project.speakmate.ui.training

import androidx.lifecycle.ViewModelStore
import com.project.speakmate.R
import com.project.speakmate.domain.model.GrammarPoint
import com.project.speakmate.domain.model.LearningExample
import com.project.speakmate.domain.model.PronunciationState
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.SentencePattern
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.model.User
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakePronunciationRepository
import com.project.speakmate.test.FakeScenarioRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.TrainingTestFixtures
import com.project.speakmate.ui.training.components.PronunciationPopoverState
import com.project.speakmate.ui.training.components.toPopoverState
import com.project.speakmate.ui.training.state.PreparationErrorReason
import com.project.speakmate.ui.training.state.PreparationSection
import com.project.speakmate.ui.training.state.TrainingContentStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnitPreparationViewModelTest {
    companion object {
        private const val UNIT_ID = "unit-1"
        private const val LOCKED_UNIT_ID = "unit-3"
        private const val VIEW_MODEL_KEY = "preparation"
    }

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val user =
        User(
            userId = "user-1",
            displayName = "Student",
            email = "student@example.com",
            photoUrl = "",
            level = SpeakingLevel.A1,
            trainingProgress = TrainingProgress(currentGoalOrder = 0, currentUnitOrder = 0, stage = TrainingStage.UNIT)
        )
    private val pronunciation = FakePronunciationRepository()

    @Test
    fun preparationCombinesScenarioAndUnitContent() = runTest {
        val viewModel = createViewModel()
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TrainingContentStatus.CONTENT, state.status)
        assertEquals("Bối cảnh: Scenario context", state.description)
        assertEquals("Focus unit-1", state.overview.communicativeFocus)
        assertEquals(listOf("Action unit-1"), state.overview.requiredActions)
        assertEquals("https://example.com/image.jpg", state.overview.imageUrl)
        assertEquals(SpeakingLevel.A1, state.activity?.targetLevel)
    }

    @Test
    fun aLockedUnitCannotProvideACallContext() = runTest {
        val viewModel = createViewModel()
        viewModel.getPreparation(LOCKED_UNIT_ID)
        advanceUntilIdle()

        assertEquals(TrainingContentStatus.ERROR, viewModel.uiState.value.status)
        assertEquals(PreparationErrorReason.UNIT_LOCKED, viewModel.uiState.value.errorReason)
        assertEquals(true, viewModel.uiState.value.isLocked)
        assertFalse(viewModel.uiState.value.canStartRoleplay)
        assertNull(viewModel.uiState.value.activity)
    }

    @Test
    fun anUnavailableUnitReportsUnitUnavailableErrorReason() = runTest {
        val viewModel = createViewModel()
        viewModel.getPreparation("missing-unit")
        advanceUntilIdle()

        assertEquals(TrainingContentStatus.ERROR, viewModel.uiState.value.status)
        assertEquals(PreparationErrorReason.UNIT_UNAVAILABLE, viewModel.uiState.value.errorReason)
        assertTrue(viewModel.uiState.value.isLocked)
        assertFalse(viewModel.uiState.value.canStartRoleplay)
    }

    @Test
    fun anIncompleteScenarioReportsIncompleteConfigurationErrorReason() = runTest {
        val scenarios =
            FakeScenarioRepository(
                scenario =
                    Scenario(
                        scenarioId = "scenario-unit-1",
                        name = "Scenario",
                        description = "Context",
                        promptTemplate = ""
                    )
            )
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = FakeTrainingRepository(),
                scenarioRepository = scenarios,
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        assertEquals(TrainingContentStatus.ERROR, viewModel.uiState.value.status)
        assertEquals(PreparationErrorReason.INCOMPLETE_CONFIGURATION, viewModel.uiState.value.errorReason)
        assertFalse(viewModel.uiState.value.canStartRoleplay)
    }

    @Test
    fun pronunciationUsesTheRepositoryAndIsReleasedWithTheViewModel() = runTest {
        val viewModel = createViewModel()
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()
        val stopsBeforePlayback = pronunciation.stops
        viewModel.playText("A coffee please")
        viewModel.stopPronunciation()
        assertTrue(pronunciation.stops > stopsBeforePlayback)
        val store = ViewModelStore()
        store.put(VIEW_MODEL_KEY, viewModel)
        store.clear()

        assertEquals(listOf("A coffee please"), pronunciation.playedTexts)
        assertEquals(1, pronunciation.releases)
    }

    @Test
    fun preparationKeepsEveryGrammarAndSentencePatternExample() = runTest {
        val path = TrainingTestFixtures.getPath()
        val goal = path.goals.first()
        val unit = goal.units.first()
        val examples =
            listOf(
                LearningExample("First sentence", "First translation"),
                LearningExample("Second sentence", "Second translation")
            )
        val preparation =
            unit.preparation.copy(
                grammarPoints =
                    listOf(
                        GrammarPoint(
                            title = "Grammar",
                            structure = "Structure",
                            explanation = "Explanation",
                            usage = "Usage",
                            examples = examples
                        )
                    ),
                sentencePatterns =
                    listOf(
                        SentencePattern(pattern = "Pattern", mean = "Meaning", usage = "Usage", examples = examples)
                    )
            )
        val repository =
            FakeTrainingRepository(
                pathResult =
                    Result.success(
                        path.copy(goals = listOf(goal.copy(units = listOf(unit.copy(preparation = preparation)))))
                    )
            )
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = repository,
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        assertEquals(
            examples.map { it.sentence },
            viewModel.uiState.value.grammar.single().examples.map { it.sentence }
        )
        assertEquals(
            examples.map { it.sentence },
            viewModel.uiState.value.sentencePatterns.single().examples.map { it.sentence }
        )
    }

    @Test
    fun userUpdateWhileInContentKeepsContentSectionAndStartReadiness() = runTest {
        val users = FakeUserRepository(user)
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = FakeTrainingRepository(),
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = users,
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()
        viewModel.selectSection(PreparationSection.GRAMMAR)
        viewModel.prepareStart()
        assertTrue(viewModel.uiState.value.isStarting)
        assertTrue(viewModel.uiState.value.isStartReady)

        users.setUser(user.copy(displayName = "Updated Student"))
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(TrainingContentStatus.CONTENT, state.status)
        assertEquals(PreparationSection.GRAMMAR, state.section)
        assertTrue(state.isStarting)
        assertTrue(state.isStartReady)
    }

    @Test
    fun prepareCallLocksActiveCallAndStopsObservingUntilPreparationResumes() = runTest {
        val users = FakeUserRepository(user)
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = FakeTrainingRepository(),
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = users,
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()
        assertEquals(1, users.activeObservers)

        viewModel.prepareCall(unitId = UNIT_ID, isRetry = false)
        runCurrent()

        assertNotNull(viewModel.uiState.value.activeCallActivity)
        assertFalse(viewModel.uiState.value.activeCallIsReplay)
        assertEquals(0, users.activeObservers)

        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.activeCallActivity)
        assertEquals(1, users.activeObservers)
    }

    @Test
    fun prepareCallWithRetryLoadsAndLocksWithoutManualRouteState() = runTest {
        val users = FakeUserRepository(user)
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = FakeTrainingRepository(),
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = users,
                pronunciationRepository = pronunciation
            )
        viewModel.prepareCall(unitId = UNIT_ID, isRetry = true)
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.activeCallActivity)
        assertEquals(0, users.activeObservers)
    }

    @Test
    fun networkFailureReportsNetworkOrUnknownErrorReasonWithoutLock() = runTest {
        val repository =
            FakeTrainingRepository(
                pathResult = Result.failure(IllegalStateException("Network unavailable"))
            )
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = repository,
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TrainingContentStatus.ERROR, state.status)
        assertEquals(PreparationErrorReason.NETWORK_OR_UNKNOWN, state.errorReason)
        assertFalse(state.isLocked)
        assertFalse(state.canStartRoleplay)
    }

    @Test
    fun preparationPopulatesEyebrowLabelsAndModulePreviews() = runTest {
        val path = TrainingTestFixtures.getPath()
        val goal = path.goals.first()
        val unit = goal.units.first()
        val preparation =
            unit.preparation.copy(
                vocabulary =
                    listOf(
                        VocabularyItem(
                            word = "size",
                            mean = "Kích cỡ",
                            phonetic = "/saɪz/",
                            partOfSpeech = "danh từ",
                            example = LearningExample("What size?", "Cỡ nào?")
                        ),
                        VocabularyItem(
                            word = "extra",
                            mean = "Thêm",
                            phonetic = "/ˈek.strə/",
                            partOfSpeech = "tính từ",
                            example = LearningExample("Extra ice?", "Thêm đá?")
                        )
                    ),
                grammarPoints =
                    listOf(
                        GrammarPoint(
                            title = "Could I ...?",
                            structure = "Could I + V?",
                            explanation = "Polite request",
                            usage = "Ordering",
                            examples = listOf(LearningExample("Could I change?", "Tôi đổi được không?"))
                        ),
                        GrammarPoint(
                            title = "Would it be possible ...?",
                            structure = "Would it be possible to + V?",
                            explanation = "Polite option",
                            usage = "Ordering",
                            examples = emptyList()
                        )
                    ),
                sentencePatterns =
                    listOf(
                        SentencePattern(
                            pattern = "Could I change ...?",
                            mean = "Tôi có thể đổi ...?",
                            usage = "Đổi món",
                            examples = emptyList()
                        ),
                        SentencePattern(
                            pattern = "Less sugar, please.",
                            mean = "Ít đường thôi.",
                            usage = "Bớt đường",
                            examples = emptyList()
                        )
                    )
            )
        val repository =
            FakeTrainingRepository(
                pathResult =
                    Result.success(
                        path.copy(goals = listOf(goal.copy(units = listOf(unit.copy(preparation = preparation)))))
                    )
            )
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = repository,
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(SpeakingLevel.A1, state.targetLevel)
        assertEquals(1, state.goalNumber)
        assertEquals(1, state.unitNumber)
        assertEquals("size, extra", state.overview.modules[0].preview)
        assertEquals("Could I ...? · Would it be possible ...?", state.overview.modules[1].preview)
        assertEquals("Could I change ...?, Less sugar, please.", state.overview.modules[2].preview)
    }

    @Test
    fun moduleItemCountsReflectDeduplicatedItems() = runTest {
        val path = TrainingTestFixtures.getPath()
        val goal = path.goals.first()
        val unit = goal.units.first()
        val duplicateWord =
            VocabularyItem(
                word = "size",
                mean = "kích cỡ",
                phonetic = "/saɪz/",
                partOfSpeech = "noun",
                example = LearningExample("What size?", "Cỡ nào?")
            )
        val duplicateGrammar =
            GrammarPoint(
                title = "Could I ...?",
                structure = "Could I + V?",
                explanation = "Polite request",
                usage = "Ordering",
                examples = emptyList()
            )
        val duplicatePattern =
            SentencePattern(
                pattern = "Less sugar, please.",
                mean = "Ít đường thôi.",
                usage = "Bớt đường",
                examples = emptyList()
            )
        val preparation =
            unit.preparation.copy(
                vocabulary = listOf(duplicateWord, duplicateWord),
                grammarPoints = listOf(duplicateGrammar, duplicateGrammar),
                sentencePatterns = listOf(duplicatePattern, duplicatePattern)
            )
        val repository =
            FakeTrainingRepository(
                pathResult =
                    Result.success(
                        path.copy(goals = listOf(goal.copy(units = listOf(unit.copy(preparation = preparation)))))
                    )
            )
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = repository,
                scenarioRepository = FakeScenarioRepository(),
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.getPreparation(UNIT_ID)
        advanceUntilIdle()

        val modules = viewModel.uiState.value.overview.modules
        assertEquals(1, modules[0].itemCount)
        assertEquals(1, modules[1].itemCount)
        assertEquals(1, modules[2].itemCount)
    }

    @Test
    fun prepareCallSetsAndClearsRestoringContextDuringServerReload() = runTest {
        val viewModel =
            UnitPreparationViewModel(
                trainingRepository = FakeTrainingRepository(),
                scenarioRepository = FakeScenarioRepository(delayMillis = 100L),
                authRepository = FakeAuthRepository(),
                userRepository = FakeUserRepository(user),
                pronunciationRepository = pronunciation
            )
        viewModel.prepareCall(unitId = UNIT_ID, isRetry = true)
        runCurrent()

        assertEquals(TrainingContentStatus.LOADING, viewModel.uiState.value.status)
        assertTrue(viewModel.uiState.value.isRestoringContext)

        advanceUntilIdle()

        assertEquals(TrainingContentStatus.CONTENT, viewModel.uiState.value.status)
        assertFalse(viewModel.uiState.value.isRestoringContext)
        assertNotNull(viewModel.uiState.value.activeCallActivity)
    }

    @Test
    fun resolvePreparationStatusCopyMapsEveryErrorReasonAndLockState() {
        val locked = resolvePreparationStatusCopy(PreparationErrorReason.UNIT_LOCKED, isLocked = true)
        assertEquals(R.string.preparation_unit_locked_title, locked.errorTitleRes)
        assertEquals(R.string.preparation_back_to_path, locked.ctaLabelRes)
        assertTrue(locked.returnsToPath)

        val unavailable = resolvePreparationStatusCopy(PreparationErrorReason.UNIT_UNAVAILABLE, isLocked = true)
        assertEquals(R.string.preparation_unit_unavailable_title, unavailable.errorTitleRes)
        assertEquals(R.string.preparation_back_to_path, unavailable.ctaLabelRes)
        assertTrue(unavailable.returnsToPath)

        val incomplete =
            resolvePreparationStatusCopy(PreparationErrorReason.INCOMPLETE_CONFIGURATION, isLocked = false)
        assertEquals(R.string.preparation_incomplete_config_title, incomplete.errorTitleRes)
        assertEquals(R.string.preparation_back_to_path, incomplete.ctaLabelRes)
        assertTrue(incomplete.returnsToPath)

        val network = resolvePreparationStatusCopy(PreparationErrorReason.NETWORK_OR_UNKNOWN, isLocked = false)
        assertEquals(R.string.preparation_error_title, network.errorTitleRes)
        assertEquals(R.string.content_retry, network.ctaLabelRes)
        assertFalse(network.returnsToPath)
    }

    @Test
    fun pronunciationStateMapsToExpectedPopoverState() {
        assertEquals(PronunciationPopoverState.Idle, PronunciationState.IDLE.toPopoverState())
        assertEquals(PronunciationPopoverState.Preparing, PronunciationState.LOADING.toPopoverState())
        assertEquals(PronunciationPopoverState.Playing, PronunciationState.PLAYING.toPopoverState())
        assertEquals(PronunciationPopoverState.Error, PronunciationState.FAILED.toPopoverState())
    }

    private fun createViewModel() =
        UnitPreparationViewModel(
            trainingRepository = FakeTrainingRepository(),
            scenarioRepository = FakeScenarioRepository(),
            authRepository = FakeAuthRepository(),
            userRepository = FakeUserRepository(user),
            pronunciationRepository = pronunciation
        )
}
