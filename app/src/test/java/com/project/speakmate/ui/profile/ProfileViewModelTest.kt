package com.project.speakmate.ui.profile

import com.project.speakmate.data.repository.AssessmentGradingRepositoryImpl
import com.project.speakmate.data.repository.FakeSavedVocabularyRepository
import com.project.speakmate.data.session.AssessmentGradingManager
import com.project.speakmate.domain.model.AssessmentOutcome
import com.project.speakmate.domain.model.AssessmentResult
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.domain.model.CallSessionState
import com.project.speakmate.domain.model.CallState
import com.project.speakmate.domain.model.LearningExample
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.model.TrainingProgress
import com.project.speakmate.domain.model.TrainingStage
import com.project.speakmate.domain.model.User
import com.project.speakmate.domain.model.VocabularyItem
import com.project.speakmate.domain.repository.SavedVocabularyRepository
import com.project.speakmate.domain.model.SavedVocabularyIdentity
import com.project.speakmate.domain.model.VocabularySaveResult
import com.project.speakmate.domain.rules.PlacementTestFixtures
import com.project.speakmate.domain.rules.ReassessmentTestFixtures
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakeSpeakingAssessmentRepository
import com.project.speakmate.test.FakeTrainingRepository
import com.project.speakmate.test.FakeUserRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.TrainingTestFixtures
import com.project.speakmate.ui.components.assessment.AssessmentCriterionType
import com.project.speakmate.ui.placement.FakeAssessmentTaskRepository
import com.project.speakmate.ui.placement.FakeScenarioRepository
import com.project.speakmate.ui.placement.ReassessmentViewModel
import com.project.speakmate.ui.placement.state.ReassessmentNavigation
import com.project.speakmate.ui.placement.state.ReassessmentPhase
import com.project.speakmate.ui.profile.state.SavedVocabularyCountState
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository()
    private val users = FakeUserRepository(user())

    @Test
    fun observesTheInitialProfileAndLaterLevelChanges() = runTest {
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        assertEquals(SpeakingLevel.NOT_ASSESSED, viewModel.uiState.value.level)

        users.setUser(user().copy(level = SpeakingLevel.A2))
        advanceUntilIdle()

        assertEquals(SpeakingLevel.A2, viewModel.uiState.value.level)
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
    }

    @Test
    fun observationFailureKeepsTheSessionAndAllowsRetry() = runTest {
        users.shouldFailObservation = true
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        assertTrue(viewModel.uiState.value.isProfileLoadFailed)
        assertEquals("user-1", auth.signedInUserId.value)

        users.shouldFailObservation = false
        viewModel.retryProfile()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
        assertEquals("student@example.com", viewModel.uiState.value.email)
        assertEquals(2, users.observationStarts)
        assertEquals(1, users.activeObservers)
    }

    @Test
    fun switchingAccountsCancelsThePreviousProfileListener() = runTest {
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        users.setUser(user().copy(userId = "user-2", displayName = "Second student", level = SpeakingLevel.B1))

        auth.signedInUserId.value = "user-2"
        advanceUntilIdle()
        users.setUser(user().copy(level = SpeakingLevel.B2))
        advanceUntilIdle()

        assertEquals("Second student", viewModel.uiState.value.displayName)
        assertEquals(SpeakingLevel.B1, viewModel.uiState.value.level)
        assertEquals(1, users.activeObservers)
    }

    @Test
    fun repeatedRetryKeepsOneProfileListener() = runTest {
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        viewModel.retryProfile()
        viewModel.retryProfile()
        advanceUntilIdle()

        assertEquals(1, users.activeObservers)
        assertEquals("student@example.com", viewModel.uiState.value.email)
    }

    @Test
    fun signedOutStateClearsTheProfile() = runTest {
        auth.signedInUserId.value = null
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.email.isEmpty())
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
    }

    @Test
    fun profileMapsEveryCriterionAsMeaningInsteadOfDisplayText() = runTest {
        users.setUser(
            user()
                .copy(
                    level = SpeakingLevel.B1,
                    latestAssessmentCriteria =
                        SpeakingCriteriaResult(
                            rangeMet = true,
                            accuracyMet = false,
                            fluencyMet = true,
                            interactionMet = false,
                            coherenceMet = true
                        )
                )
        )
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()
        assertEquals(SpeakingLevel.B1, viewModel.uiState.value.level)
        assertEquals(5, viewModel.uiState.value.skills.size)
        assertEquals(listOf(true, false, true, false, true), viewModel.uiState.value.skills.map { it.isPassed })
        assertTrue(viewModel.uiState.value.skills.all { it.criterion in AssessmentCriterionType.entries })
    }

    @Test
    fun initialPlacementWithoutPromotionLeavesPromotedStateUnset() = runTest {
        val assessedAtMillis = 1_700_000_000_000L
        users.setUser(
            user().copy(
                level = SpeakingLevel.A2,
                lastAssessedAt = Date(assessedAtMillis),
                lastPromotedAt = null,
                latestAssessmentCriteria = SpeakingCriteriaResult(true, true, true, true, true)
            )
        )
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()

        assertEquals(SpeakingLevel.A2, viewModel.uiState.value.level)
        assertEquals(assessedAtMillis, viewModel.uiState.value.lastAssessedAtMillis)
        assertNull(viewModel.uiState.value.lastPromotedAtMillis)
        assertFalse(viewModel.uiState.value.isPromoted)
    }

    @Test
    fun promotedProfileExposesLevelConfirmationDateAndUpdatedCriteriaForA2B1B2() = runTest {
        val promotedAtMillis = 1_795_910_400_000L // 2026-11-29
        val criteria =
            SpeakingCriteriaResult(
                rangeMet = true,
                accuracyMet = false,
                fluencyMet = true,
                interactionMet = true,
                coherenceMet = true
            )
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )

        for (level in listOf(SpeakingLevel.A2, SpeakingLevel.B1, SpeakingLevel.B2)) {
            users.setUser(
                user().copy(
                    level = level,
                    lastAssessedAt = Date(promotedAtMillis),
                    lastPromotedAt = Date(promotedAtMillis),
                    latestAssessmentCriteria = criteria
                )
            )
            advanceUntilIdle()

            assertEquals(level, viewModel.uiState.value.level)
            assertTrue(viewModel.uiState.value.isPromoted)
            assertEquals(promotedAtMillis, viewModel.uiState.value.lastPromotedAtMillis)
            assertEquals(listOf(true, false, true, true, true), viewModel.uiState.value.skills.map { it.isPassed })
        }
    }

    @Test
    fun stalePromotedDateOnA1OrUnassessedIsIgnored() = runTest {
        val staleMillis = 1_700_000_000_000L
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )

        users.setUser(
            user().copy(
                level = SpeakingLevel.A1,
                lastAssessedAt = Date(staleMillis),
                lastPromotedAt = Date(staleMillis),
                latestAssessmentCriteria = SpeakingCriteriaResult(true, true, true, true, true)
            )
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isPromoted)
        assertNull(viewModel.uiState.value.lastPromotedAtMillis)

        users.setUser(
            user().copy(
                level = SpeakingLevel.NOT_ASSESSED,
                lastAssessedAt = Date(staleMillis),
                lastPromotedAt = Date(staleMillis),
                latestAssessmentCriteria = SpeakingCriteriaResult(true, true, true, true, true)
            )
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isPromoted)
        assertNull(viewModel.uiState.value.lastPromotedAtMillis)
        assertNull(viewModel.uiState.value.lastAssessedAtMillis)
        assertTrue(viewModel.uiState.value.skills.isEmpty())
    }

    @Test
    fun switchingAccountsClearsPreviousPromotedTimestamp() = runTest {
        val promotedMillis = 1_795_910_400_000L
        users.setUser(
            user().copy(
                level = SpeakingLevel.B1,
                lastAssessedAt = Date(promotedMillis),
                lastPromotedAt = Date(promotedMillis),
                latestAssessmentCriteria = SpeakingCriteriaResult(true, true, true, true, true)
            )
        )
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isPromoted)

        users.setUser(
            User(
                userId = "user-2",
                displayName = "Second student",
                email = "second@example.com",
                photoUrl = "",
                level = SpeakingLevel.A1,
                lastAssessedAt = Date(1_700_000_000_000L),
                lastPromotedAt = null
            )
        )
        auth.signedInUserId.value = "user-2"
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isPromoted)
        assertNull(viewModel.uiState.value.lastPromotedAtMillis)
        assertEquals(SpeakingLevel.A1, viewModel.uiState.value.level)
    }

    @Test
    fun reassessmentPromotionFlowUpdatesObservedProfileState() = runTest {
        val initialUser =
            ReassessmentTestFixtures.getUser(SpeakingLevel.A1).copy(
                lastAssessedAt = Date(1_700_000_000_000L),
                lastPromotedAt = null,
                latestAssessmentCriteria = SpeakingCriteriaResult(false, false, true, false, false)
            )
        val promotedAtMillis = 1_795_910_400_000L
        val flowAuth = FakeAuthRepository(initialUser.userId)
        val flowUsers = FakeUserRepository(initialUser).apply { syncSavedUserId = initialUser.userId }
        val clock = mockk<Clock>()
        every { clock.millis() } returns promotedAtMillis
        val assessments = FakeSpeakingAssessmentRepository(PlacementTestFixtures.getOutcome(AssessmentResult.PASS))

        val profileViewModel =
            ProfileViewModel(
                authRepository = flowAuth,
                userRepository = flowUsers,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()
        assertEquals(SpeakingLevel.A1, profileViewModel.uiState.value.level)
        assertFalse(profileViewModel.uiState.value.isPromoted)

        val reassessmentViewModel =
            ReassessmentViewModel(
                authRepository = flowAuth,
                userRepository = flowUsers,
                taskRepository = FakeAssessmentTaskRepository(),
                scenarioRepository = FakeScenarioRepository(),
                assessmentRepository =
                    AssessmentGradingRepositoryImpl(
                        AssessmentGradingManager(
                            applicationScope = CoroutineScope(Dispatchers.Main),
                            assessmentRepository = assessments,
                            authRepository = flowAuth,
                            clock = clock
                        )
                    ),
                trainingRepository =
                    FakeTrainingRepository(
                        path = TrainingTestFixtures.getProgressPath(),
                        imageResult = Result.success(""),
                        copyRequestedLevel = true
                    ),
                clock = clock
            )
        advanceUntilIdle()
        assertEquals(ReassessmentPhase.INTRODUCTION, reassessmentViewModel.uiState.value.phase)

        reassessmentViewModel.start()
        advanceUntilIdle()

        val completedSession =
            CallSessionState(
                state = CallState.ENDED,
                outcome = CallOutcome.COMPLETED,
                hasUserSpeech = true,
                assessmentAudioId = "reassessment-audio",
                assessmentAudioDurationMillis = 15_000L
            )
        repeat(2) {
            reassessmentViewModel.submitCallResult(completedSession)
            advanceUntilIdle()
            assertEquals(ReassessmentPhase.NEXT_TASK, reassessmentViewModel.uiState.value.phase)
            reassessmentViewModel.continueAssessment()
            advanceUntilIdle()
        }

        val promotedCriteria =
            SpeakingCriteriaResult(
                rangeMet = true,
                accuracyMet = false,
                fluencyMet = true,
                interactionMet = true,
                coherenceMet = true
            )
        assessments.outcome =
            PlacementTestFixtures.getOutcome(AssessmentResult.PASS).copy(criteria = promotedCriteria)
        reassessmentViewModel.submitCallResult(completedSession)
        advanceUntilIdle()

        assertTrue(reassessmentViewModel.uiState.value.isSaved)
        assertEquals(true, flowUsers.savedIsPromotion)
        reassessmentViewModel.openProfile()
        assertEquals(ReassessmentNavigation.OPEN_PROFILE, reassessmentViewModel.consumePendingNavigation())

        assertEquals(SpeakingLevel.A2, profileViewModel.uiState.value.level)
        assertTrue(profileViewModel.uiState.value.isPromoted)
        assertEquals(promotedAtMillis, profileViewModel.uiState.value.lastPromotedAtMillis)
        assertEquals(listOf(true, false, true, true, true), profileViewModel.uiState.value.skills.map { it.isPassed })
    }

    @Test
    fun vocabularyCountTransitionsFromCountingToCounted() = runTest {
        val vocabFlow = MutableSharedFlow<List<VocabularyItem>>(replay = 0)
        val vocabRepo = object : SavedVocabularyRepository {
            override fun observeSavedVocabularies(): Flow<List<VocabularyItem>> = vocabFlow
            override suspend fun saveVocabulary(item: VocabularyItem): Result<VocabularySaveResult> =
                Result.success(VocabularySaveResult.SAVED)
            override suspend fun removeVocabulary(word: String, partOfSpeech: String): Result<Unit> =
                Result.success(Unit)
            override suspend fun removeVocabularies(
                userId: String,
                identities: List<SavedVocabularyIdentity>
            ): Result<Unit> = Result.success(Unit)
        }
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = vocabRepo
            )
        advanceUntilIdle()

        assertEquals(SavedVocabularyCountState.Counting, viewModel.uiState.value.savedVocabularyCountState)

        vocabFlow.emit(
            listOf(
                VocabularyItem(
                    word = "coffee",
                    mean = "cà phê",
                    phonetic = "",
                    partOfSpeech = "noun",
                    example = LearningExample("", "")
                ),
                VocabularyItem(
                    word = "Coffee ",
                    mean = "cà phê",
                    phonetic = "",
                    partOfSpeech = "noun",
                    example = LearningExample("", "")
                ),
                VocabularyItem(
                    word = "order",
                    mean = "đặt món",
                    phonetic = "",
                    partOfSpeech = "verb",
                    example = LearningExample("", "")
                )
            )
        )
        advanceUntilIdle()

        assertEquals(SavedVocabularyCountState.Counted(2), viewModel.uiState.value.savedVocabularyCountState)
    }

    @Test
    fun vocabularyObservationFailureMarksUnknownAndAllowsRetry() = runTest {
        var shouldFail = true
        var subscriptions = 0
        val vocabRepo = object : SavedVocabularyRepository {
            override fun observeSavedVocabularies(): Flow<List<VocabularyItem>> = flow {
                subscriptions++
                if (shouldFail) throw IllegalStateException("vocab error")
                emit(
                    listOf(
                        VocabularyItem(
                            word = "hello",
                            mean = "xin chào",
                            phonetic = "",
                            partOfSpeech = "interjection",
                            example = LearningExample("", "")
                        )
                    )
                )
            }
            override suspend fun saveVocabulary(item: VocabularyItem): Result<VocabularySaveResult> =
                Result.success(VocabularySaveResult.SAVED)
            override suspend fun removeVocabulary(word: String, partOfSpeech: String): Result<Unit> =
                Result.success(Unit)
            override suspend fun removeVocabularies(
                userId: String,
                identities: List<SavedVocabularyIdentity>
            ): Result<Unit> = Result.success(Unit)
        }
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = vocabRepo
            )
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasLoaded)
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
        assertTrue(viewModel.uiState.value.isSavedVocabularyCountFailed)
        assertEquals(SavedVocabularyCountState.Unknown, viewModel.uiState.value.savedVocabularyCountState)

        shouldFail = false
        viewModel.retryVocabularyCount()
        advanceUntilIdle()

        assertEquals(2, subscriptions)
        assertFalse(viewModel.uiState.value.isSavedVocabularyCountFailed)
        assertEquals(SavedVocabularyCountState.Counted(1), viewModel.uiState.value.savedVocabularyCountState)
    }

    @Test
    fun staleFailureAfterLoadPreservesHasLoadedAndAllowsUpdatingRetry() = runTest {
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = FakeSavedVocabularyRepository()
            )
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasLoaded)
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)

        users.shouldFailObservation = true
        viewModel.retryProfile()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasLoaded)
        assertTrue(viewModel.uiState.value.isProfileLoadFailed)
        assertFalse(viewModel.uiState.value.isLoading)

        users.shouldFailObservation = false
        viewModel.retryProfile()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.hasLoaded)
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
    }

    private fun user() = User(userId = "user-1", displayName = "Student", email = "student@example.com", photoUrl = "")

    @Test
    fun savedVocabularyErrorClearsCountAndKeepsProfile() = runTest {
        val vocabulary =
            object : com.project.speakmate.domain.repository.SavedVocabularyRepository by FakeSavedVocabularyRepository() {
                override fun observeSavedVocabularies(): Flow<List<com.project.speakmate.domain.model.VocabularyItem>> =
                    flow {
                        emit(
                            listOf(
                                com.project.speakmate.domain.model.VocabularyItem(
                                    word = "coffee",
                                    mean = "ca phe",
                                    phonetic = "",
                                    partOfSpeech = "noun",
                                    example = com.project.speakmate.domain.model.LearningExample("", "")
                                )
                            )
                        )
                        throw IllegalStateException("Vocab stream failed")
                    }
            }
        val viewModel =
            ProfileViewModel(
                authRepository = auth,
                userRepository = users,
                savedVocabularyRepository = vocabulary
            )
        advanceUntilIdle()

        assertEquals("student@example.com", viewModel.uiState.value.email)
        assertFalse(viewModel.uiState.value.isProfileLoadFailed)
        assertNull(viewModel.uiState.value.savedVocabularyCount)
    }
}
