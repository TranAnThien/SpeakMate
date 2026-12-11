package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.repository.PracticeRepository
import com.project.speakmate.domain.repository.ScenarioRepository
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakePracticeRepository
import com.project.speakmate.test.FakeScenarioRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.practice.state.ScenarioPreparationLoadError
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioPreparationViewModelTest {
    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    @get:Rule val savedStateHandleRule = SavedStateHandleRule()

    @Test
    fun selectedFreePracticeLoadsReferencedScenarioBeforeCallCanStart() = runTest {
        val practiceRepository =
            FakePracticeRepository(
                catalogResult = Result.success(listOf(FreePractice("fp-1", "FP-SC", "Daily"))),
                metadataResult =
                    Result.success(
                        ScenarioPreparationMetadata(
                            imageUrl = "https://example.com/coffee.jpg",
                            uiContext = "You are in a coffee shop",
                            aiRole = "Barista",
                            preCallHint = "Ask about the menu"
                        )
                    )
            )
        val viewModel =
            ScenarioPreparationViewModel(
                SavedStateHandle(mapOf("practiceId" to "fp-1")),
                practiceRepository,
                FakeScenarioRepository(scenario = Scenario("FP-SC", "Coffee chat", "Order a drink", "Prompt")),
                FakeAuthRepository()
            )

        val state = viewModel.uiState.value

        assertEquals(ScenarioPreparationPresentation.SUCCESS, state.presentation)
        assertEquals("FP-SC", state.scenarioId)
        assertEquals("Daily", state.category)
        assertEquals("Coffee chat", state.title)
        assertEquals("https://example.com/coffee.jpg", state.imageUrl)
        assertEquals("You are in a coffee shop", state.context)
        assertEquals("Barista", state.aiRole)
        assertEquals("Ask about the menu", state.preCallHint)

        assertEquals("Prompt", state.scenario?.promptTemplate)
        viewModel.prepareCall()
        assertTrue(viewModel.uiState.value.isStarting)
        assertTrue(viewModel.consumeStartReady())
        assertFalse(viewModel.consumeStartReady())

        viewModel.cancelStart()
        assertFalse(viewModel.uiState.value.isStarting)
    }

    @Test
    fun minimalScenarioWithMissingImageAndHintLoadsSuccess() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(any()) } returns Result.success(
            listOf(FreePractice("fp-min", "sc-min", "Work"))
        )
        coEvery { scenarios.getScenario("sc-min", any()) } returns
            Scenario("sc-min", "Office", "Talk with your manager", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("sc-min", any()) } returns Result.success(
            ScenarioPreparationMetadata(
                imageUrl = "",
                uiContext = "",
                aiRole = "Manager",
                preCallHint = "",
                suggestedLevel = SpeakingLevel.B1,
                estimatedDurationMinutes = 6
            )
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "fp-min")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        val state = viewModel.uiState.value
        assertEquals(ScenarioPreparationPresentation.SUCCESS, state.presentation)
        assertEquals("Work", state.category)
        assertEquals(SpeakingLevel.B1, state.suggestedLevel)
        assertEquals(6, state.estimatedDurationMinutes)
        assertEquals("", state.imageUrl)
        assertEquals("", state.preCallHint)
        assertEquals("Talk with your manager", state.context)
    }

    @Test
    fun missingPracticeMarksErrorAsRemoved() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(any()) } returns Result.success(emptyList())

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "missing")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        val state = viewModel.uiState.value
        assertEquals(ScenarioPreparationPresentation.REMOVED, state.presentation)
        assertEquals(ScenarioPreparationLoadError.REMOVED, state.loadError)
        assertNull(state.scenario)
    }

    @Test
    fun loadFailureShowsErrorAndRetryRecovers() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(any()) } returns Result.failure(IllegalStateException())

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "fp-1")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        assertEquals(ScenarioPreparationPresentation.ERROR, viewModel.uiState.value.presentation)
        assertEquals(ScenarioPreparationLoadError.UNAVAILABLE, viewModel.uiState.value.loadError)

        coEvery { repository.getScenarioCatalog(any()) } returns Result.success(
            listOf(FreePractice("fp-1", "FP-SC", "Daily"))
        )
        coEvery { scenarios.getScenario("FP-SC", any()) } returns
            Scenario("FP-SC", "Coffee chat", "Order a drink", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("FP-SC", any()) } returns Result.success(
            ScenarioPreparationMetadata(
                imageUrl = "https://example.com/coffee.jpg",
                uiContext = "You are in a coffee shop",
                aiRole = "Barista",
                preCallHint = "Ask about the menu"
            )
        )

        viewModel.loadScenarioDetails()

        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)
        assertNull(viewModel.uiState.value.loadError)
        assertFalse(viewModel.uiState.value.hasRefreshError)
    }

    @Test
    fun refreshFailureAfterSuccessBlocksStartCallUntilReloadSucceeds() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(any()) } returns Result.success(
            listOf(FreePractice("fp-1", "FP-SC", "Daily"))
        )
        coEvery { scenarios.getScenario("FP-SC", any()) } returns
            Scenario("FP-SC", "Coffee chat", "Order a drink", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("FP-SC", any()) } returns Result.success(
            ScenarioPreparationMetadata(
                imageUrl = "https://example.com/coffee.jpg",
                uiContext = "You are in a coffee shop",
                aiRole = "Barista",
                preCallHint = "Ask about the menu"
            )
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "fp-1")),
            repository,
            scenarios,
            FakeAuthRepository()
        )
        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)

        coEvery { repository.getScenarioCatalog(any()) } returns Result.failure(IllegalStateException())
        viewModel.loadScenarioDetails()

        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.hasRefreshError)
        assertEquals(ScenarioPreparationLoadError.UNAVAILABLE, viewModel.uiState.value.loadError)

        viewModel.prepareCall()
        assertFalse(viewModel.uiState.value.isStarting)
        assertFalse(viewModel.uiState.value.isStartReady)
    }

    @Test
    fun blankPracticeIdMarksRemovedWithoutCallingRepository() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "  ")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        assertEquals(ScenarioPreparationPresentation.REMOVED, viewModel.uiState.value.presentation)
        assertEquals(ScenarioPreparationLoadError.REMOVED, viewModel.uiState.value.loadError)
        coVerify(exactly = 0) { repository.getScenarioCatalog(any()) }
    }

    @Test
    fun hotelScenarioLoadsCategoryRoleLevelAndTips() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(any()) } returns Result.success(
            listOf(FreePractice("hotel", "s-hotel", "Du lịch"))
        )
        coEvery { scenarios.getScenario("s-hotel", any()) } returns
            Scenario("s-hotel", "Khách sạn", "Nhận phòng, hỏi tiện ích và dịch vụ", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-hotel", any()) } returns Result.success(
            ScenarioPreparationMetadata(
                imageUrl = "https://example.com/hotel.jpg",
                uiContext = "Bạn nhận phòng ở khách sạn. Hãy hỏi giờ trả phòng và các tiện ích.",
                aiRole = "lễ tân",
                preCallHint = "Nghĩ trước loại phòng bạn muốn và một tiện ích bạn muốn hỏi.",
                suggestedLevel = SpeakingLevel.A2,
                estimatedDurationMinutes = 5
            )
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "hotel")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        val state = viewModel.uiState.value
        assertEquals(ScenarioPreparationPresentation.SUCCESS, state.presentation)
        assertEquals("Du lịch", state.category)
        assertEquals("Khách sạn", state.title)
        assertEquals("lễ tân", state.aiRole)
        assertEquals(SpeakingLevel.A2, state.suggestedLevel)
        assertEquals(5, state.estimatedDurationMinutes)
        assertEquals("Nghĩ trước loại phòng bạn muốn và một tiện ích bạn muốn hỏi.", state.preCallHint)
    }

    @Test
    fun prepareCallVerifiesWithServerBeforeAllowingStart() = runTest {
        val gate = CompletableDeferred<Unit>()
        var requireServerRequests = 0
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(requireServer = false) } returns Result.success(
            listOf(FreePractice("cafe", "s-cafe", "Đời sống"))
        )
        coEvery { repository.getScenarioCatalog(requireServer = true) } coAnswers {
            requireServerRequests++
            gate.await()
            Result.success(listOf(FreePractice("cafe", "s-cafe", "Đời sống")))
        }
        coEvery { scenarios.getScenario("s-cafe", any()) } returns
            Scenario("s-cafe", "Gọi món tại quán cà phê", "Desc", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-cafe", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Cafe", "nhân viên quán", "Tip")
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "cafe")),
            repository,
            scenarios,
            FakeAuthRepository()
        )
        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)

        viewModel.prepareCall()
        assertTrue(viewModel.uiState.value.isStarting)
        assertFalse(viewModel.uiState.value.isStartReady)
        assertEquals(1, requireServerRequests)

        gate.complete(Unit)
        assertTrue(viewModel.uiState.value.isStarting)
        assertTrue(viewModel.uiState.value.isStartReady)
    }

    @Test
    fun preCallVerificationFailureShowsWarningAndReloadRecovers() = runTest {
        val reloadGate = CompletableDeferred<Unit>()
        var failServer = true
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(requireServer = false) } returns Result.success(
            listOf(FreePractice("cafe", "s-cafe", "Đời sống"))
        )
        coEvery { repository.getScenarioCatalog(requireServer = true) } coAnswers {
            if (failServer) {
                Result.failure(IllegalStateException("offline"))
            } else {
                reloadGate.await()
                Result.success(listOf(FreePractice("cafe", "s-cafe", "Đời sống")))
            }
        }
        coEvery { scenarios.getScenario("s-cafe", any()) } returns
            Scenario("s-cafe", "Gọi món tại quán cà phê", "Desc", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-cafe", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Cafe", "nhân viên quán", "Tip")
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "cafe")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        viewModel.prepareCall()
        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.hasRefreshError)
        assertFalse(viewModel.uiState.value.isStarting)
        assertFalse(viewModel.uiState.value.isStartReady)
        assertEquals("Gọi món tại quán cà phê", viewModel.uiState.value.title)

        failServer = false
        viewModel.loadScenarioDetails()
        assertTrue(viewModel.uiState.value.isReloading)
        assertFalse(viewModel.uiState.value.hasRefreshError)

        reloadGate.complete(Unit)
        assertFalse(viewModel.uiState.value.isReloading)
        assertFalse(viewModel.uiState.value.hasRefreshError)
        coVerify(atLeast = 2) { repository.getScenarioCatalog(requireServer = true) }
    }

    @Test
    fun preCallVerificationTransitionsToRemovedWhenScenarioDeletedOnServer() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(requireServer = false) } returns Result.success(
            listOf(FreePractice("cafe", "s-cafe", "Đời sống"))
        )
        coEvery { scenarios.getScenario("s-cafe", any()) } returns
            Scenario("s-cafe", "Gọi món tại quán cà phê", "Desc", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-cafe", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Cafe", "nhân viên quán", "Tip")
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "cafe")),
            repository,
            scenarios,
            FakeAuthRepository()
        )
        assertEquals(ScenarioPreparationPresentation.SUCCESS, viewModel.uiState.value.presentation)

        coEvery { repository.getScenarioCatalog(requireServer = true) } returns Result.success(emptyList())
        viewModel.prepareCall()

        assertEquals(ScenarioPreparationPresentation.REMOVED, viewModel.uiState.value.presentation)
        assertEquals(ScenarioPreparationLoadError.REMOVED, viewModel.uiState.value.loadError)
        assertNull(viewModel.uiState.value.scenario)
        assertFalse(viewModel.uiState.value.isStarting)
        assertFalse(viewModel.uiState.value.isStartReady)
    }

    @Test
    fun cancelStartAbortsInFlightVerification() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repository = mockk<PracticeRepository>()
        val scenarios = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalog(requireServer = false) } returns Result.success(
            listOf(FreePractice("cafe", "s-cafe", "Đời sống"))
        )
        coEvery { repository.getScenarioCatalog(requireServer = true) } coAnswers {
            gate.await()
            Result.success(listOf(FreePractice("cafe", "s-cafe", "Đời sống")))
        }
        coEvery { scenarios.getScenario("s-cafe", any()) } returns
            Scenario("s-cafe", "Gọi món tại quán cà phê", "Desc", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-cafe", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Cafe", "nhân viên quán", "Tip")
        )

        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "cafe")),
            repository,
            scenarios,
            FakeAuthRepository()
        )

        viewModel.prepareCall()
        assertTrue(viewModel.uiState.value.isStarting)

        viewModel.cancelStart()
        gate.complete(Unit)

        assertFalse(viewModel.uiState.value.isStarting)
        assertFalse(viewModel.uiState.value.isStartReady)
    }
}
