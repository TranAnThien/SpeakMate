package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.domain.repository.PracticeRepository
import com.project.speakmate.domain.repository.ScenarioRepository
import com.project.speakmate.domain.repository.ScenarioCatalogSnapshot
import com.project.speakmate.test.FakePracticeRepository
import com.project.speakmate.test.FakeScenarioRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.practice.state.CatalogSyncBanner
import com.project.speakmate.ui.practice.state.ScenarioCatalogPresentation
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class PracticeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val savedStateHandleRule = SavedStateHandleRule()

    @Test
    fun catalogLoadsCategoriesAndFiltersScenarios() = runTest {
        val viewModel =
            PracticeViewModel(
                FakePracticeRepository(),
                FakeScenarioRepository(
                    scenario = Scenario("scenario-1", "Order coffee", "Order a drink", "Prompt"),
                    copyRequestedId = true
                )
            )

        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertEquals(CatalogSyncBanner.NONE, viewModel.uiState.value.banner)
        assertEquals(listOf("ALL", "Cafe", "Travel"), viewModel.uiState.value.categories.map { it.id })

        viewModel.selectCategory("Travel")

        assertEquals("Travel", viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf("practice-2"), viewModel.uiState.value.scenarios.map { it.id })
    }

    @Test
    fun preparationLoadsScenarioAndRequiredMetadataBeforeCall() = runTest {
        val viewModel = ScenarioPreparationViewModel(
            SavedStateHandle(mapOf("practiceId" to "practice-1")),
            FakePracticeRepository(),
            FakeScenarioRepository(
                scenario = Scenario("scenario-1", "Order coffee", "Order a drink", "Prompt"),
                copyRequestedId = true
            ),
            com.project.speakmate.test.FakeAuthRepository()
        )

        val state = viewModel.uiState.value

        assertEquals(ScenarioPreparationPresentation.SUCCESS, state.presentation)
        assertEquals("scenario-1", state.scenarioId)
        assertEquals("Cafe", state.category)
        assertEquals("At a coffee shop", state.context)
        assertEquals("Barista", state.aiRole)
        assertEquals("Order a drink naturally", state.preCallHint)
        assertTrue(state.scenario?.promptTemplate == "Prompt")
    }

    @Test
    fun rapidCategoryChangesOnlyFilterTheMappedSnapshot() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(
                listOf(
                    FreePractice("cafe", "cafe", "Cafe"), FreePractice("travel", "travel", "Travel")
                )
            )
        )
        coEvery { scenarioRepository.getScenario(any(), any()) } answers {
            Scenario(firstArg(), "Title", "Description", "Prompt")
        }
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } returns
            Result.failure(IllegalStateException())
        val viewModel = PracticeViewModel(repository, scenarioRepository)

        viewModel.selectCategory("Cafe")
        viewModel.selectCategory("Travel")
        assertEquals(listOf("travel"), viewModel.uiState.value.scenarios.map { it.id })
        viewModel.selectCategory("ALL")
        runCurrent()

        assertEquals("ALL", viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf("cafe", "travel"), viewModel.uiState.value.scenarios.map { it.id })
        coVerify(exactly = 2) { scenarioRepository.getScenario(any(), any()) }
        coVerify(exactly = 2) { repository.getScenarioPreparationMetadata(any(), any()) }
    }

    @Test
    fun cancelledReloadCannotPublishItsLateCatalog() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        var requests = 0
        coEvery { repository.getScenarioCatalogSnapshot(any()) } coAnswers {
            if (++requests == 1) withContext(NonCancellable) {
                gate.await()
                Result.success(ScenarioCatalogSnapshot(listOf(FreePractice("old", "old", "Old"))))
            } else Result.success(ScenarioCatalogSnapshot(listOf(FreePractice("new", "new", "New"))))
        }
        coEvery { scenarioRepository.getScenario(any(), any()) } answers {
            Scenario(firstArg(), "Title", "Description", "Prompt")
        }
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } returns
            Result.failure(IllegalStateException())
        val viewModel = PracticeViewModel(repository, scenarioRepository)
        viewModel.loadCatalog()
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf("new"), viewModel.uiState.value.scenarios.map { it.id })
        assertEquals(listOf("ALL", "New"), viewModel.uiState.value.categories.map { it.id })
        coVerify(exactly = 0) { scenarioRepository.getScenario("old", any()) }
    }

    @Test
    fun selectingDuringMetadataReloadKeepsTheLatestCategory() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        val gate = CompletableDeferred<Unit>()
        var isReload = false
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(
                listOf(
                    FreePractice("cafe", "cafe", "Cafe"), FreePractice("travel", "travel", "Travel")
                )
            )
        )
        coEvery { scenarioRepository.getScenario(any(), any()) } answers {
            Scenario(firstArg(), "Title", "Description", "Prompt")
        }
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } coAnswers {
            if (isReload) gate.await()
            Result.failure(IllegalStateException())
        }
        val viewModel = PracticeViewModel(repository, scenarioRepository)
        isReload = true
        viewModel.loadCatalog()
        viewModel.selectCategory("Cafe")
        viewModel.selectCategory("Travel")
        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(CatalogSyncBanner.UPDATING, viewModel.uiState.value.banner)
        assertEquals("Travel", viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf("travel"), viewModel.uiState.value.scenarios.map { it.id })
        gate.complete(Unit)
        runCurrent()

        assertEquals("Travel", viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf("travel"), viewModel.uiState.value.scenarios.map { it.id })
        assertEquals(false, viewModel.uiState.value.isRefreshing)
        assertEquals(CatalogSyncBanner.NONE, viewModel.uiState.value.banner)
    }

    @Test
    fun reloadResetsRemovedCategoryAndEmptyCatalogIsUnconfigured() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(listOf(FreePractice("cafe", "cafe", "Cafe")))
        )
        coEvery { scenarioRepository.getScenario(any(), any()) } answers {
            Scenario(firstArg(), "Title", "Description", "Prompt")
        }
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } returns
            Result.failure(IllegalStateException())
        val viewModel = PracticeViewModel(repository, scenarioRepository)
        viewModel.selectCategory("Cafe")
        viewModel.selectCategory("missing")
        assertEquals("Cafe", viewModel.uiState.value.selectedCategoryId)
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns
            Result.success(ScenarioCatalogSnapshot(emptyList()))
        viewModel.loadCatalog()

        assertEquals("ALL", viewModel.uiState.value.selectedCategoryId)
        assertEquals(ScenarioCatalogPresentation.UNCONFIGURED, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.scenarios.isEmpty())
    }

    @Test
    fun repositoryExceptionBecomesLoadErrorAndRetryRecovers() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } throws IllegalStateException()
        val viewModel = PracticeViewModel(repository, scenarioRepository)
        assertEquals(ScenarioCatalogPresentation.LOAD_ERROR, viewModel.uiState.value.presentation)
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns
            Result.success(ScenarioCatalogSnapshot(emptyList()))
        viewModel.loadCatalog()
        assertEquals(ScenarioCatalogPresentation.UNCONFIGURED, viewModel.uiState.value.presentation)
    }

    @Test
    fun cancellationIsNotPublishedAsALoadFailure() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } throws CancellationException()
        val viewModel = PracticeViewModel(repository, scenarioRepository)
        assertEquals(ScenarioCatalogPresentation.LOADING, viewModel.uiState.value.presentation)
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns
            Result.success(ScenarioCatalogSnapshot(emptyList()))
        viewModel.loadCatalog()
        assertEquals(ScenarioCatalogPresentation.UNCONFIGURED, viewModel.uiState.value.presentation)
    }

    @Test
    fun emptyCacheWithServerFailureShowsUnverifiedEmptyCache() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(requireServer = false) } returns Result.success(
            ScenarioCatalogSnapshot(emptyList(), isFromCache = true)
        )
        coEvery { repository.getScenarioCatalogSnapshot(requireServer = true) } returns
            Result.failure(IllegalStateException())

        val viewModel = PracticeViewModel(repository, scenarioRepository)

        assertEquals(ScenarioCatalogPresentation.UNVERIFIED_EMPTY_CACHE, viewModel.uiState.value.presentation)
        assertFalse(viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun cachedCatalogShowsUpdatingBannerThenStaleOnServerFailure() = runTest {
        val gate = CompletableDeferred<Unit>()
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(requireServer = false) } returns Result.success(
            ScenarioCatalogSnapshot(listOf(FreePractice("p1", "s1", "Daily")), isFromCache = true)
        )
        coEvery { repository.getScenarioCatalogSnapshot(requireServer = true) } coAnswers {
            gate.await()
            Result.failure(IllegalStateException())
        }
        coEvery { scenarioRepository.getScenario(any(), any()) } answers {
            Scenario(firstArg(), "Coffee", "Order", "Prompt")
        }
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } returns
            Result.failure(IllegalStateException())

        val viewModel = PracticeViewModel(repository, scenarioRepository)
        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(CatalogSyncBanner.UPDATING, viewModel.uiState.value.banner)
        assertEquals(listOf("p1"), viewModel.uiState.value.scenarios.map { it.id })

        gate.complete(Unit)
        runCurrent()

        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertTrue(viewModel.uiState.value.hasRefreshError)
        assertEquals(CatalogSyncBanner.STALE, viewModel.uiState.value.banner)
        assertEquals(listOf("p1"), viewModel.uiState.value.scenarios.map { it.id })
    }

    @Test
    fun partialScenarioFailureShowsPartialBannerAndFilterNoMatchCanClearFilter() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(
                listOf(
                    FreePractice("p1", "s1", "Daily"),
                    FreePractice("p2", "s2", "Travel")
                )
            )
        )
        coEvery { scenarioRepository.getScenario("s1", any()) } returns Scenario("s1", "Cafe", "Order", "Prompt")
        coEvery { scenarioRepository.getScenario("s2", any()) } throws IllegalStateException()
        coEvery { repository.getScenarioPreparationMetadata(any(), any()) } returns
            Result.failure(IllegalStateException())

        val viewModel = PracticeViewModel(repository, scenarioRepository)

        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertEquals(CatalogSyncBanner.PARTIAL_FAILURE, viewModel.uiState.value.banner)
        assertEquals(listOf("p1"), viewModel.uiState.value.scenarios.map { it.id })

        viewModel.selectCategory("Travel")
        assertEquals(ScenarioCatalogPresentation.FILTER_NO_MATCH, viewModel.uiState.value.presentation)
        assertTrue(viewModel.uiState.value.scenarios.isEmpty())

        viewModel.clearFilter()
        assertEquals("ALL", viewModel.uiState.value.selectedCategoryId)
        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertEquals(listOf("p1"), viewModel.uiState.value.scenarios.map { it.id })
    }

    @Test
    fun allScenariosFailingToLoadShowsLoadErrorInsteadOfUnconfigured() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(listOf(FreePractice("p1", "s1", "Daily")))
        )
        coEvery { scenarioRepository.getScenario("s1", any()) } throws IllegalStateException()

        val viewModel = PracticeViewModel(repository, scenarioRepository)

        assertEquals(ScenarioCatalogPresentation.LOAD_ERROR, viewModel.uiState.value.presentation)
    }

    @Test
    fun infoVisibilityTogglesCleanly() = runTest {
        val viewModel = PracticeViewModel(FakePracticeRepository(), FakeScenarioRepository())
        assertFalse(viewModel.uiState.value.isInfoVisible)

        viewModel.showInfo()
        assertTrue(viewModel.uiState.value.isInfoVisible)

        viewModel.dismissInfo()
        assertFalse(viewModel.uiState.value.isInfoVisible)
    }

    @Test
    fun threeScenarioCatalogFiltersAcrossDailyLifeTravelAndWork() = runTest {
        val repository = mockk<PracticeRepository>()
        val scenarioRepository = mockk<ScenarioRepository>()
        coEvery { repository.getScenarioCatalogSnapshot(any()) } returns Result.success(
            ScenarioCatalogSnapshot(
                listOf(
                    FreePractice("cafe", "s-cafe", "Đời sống"),
                    FreePractice("hotel", "s-hotel", "Du lịch"),
                    FreePractice("office", "s-office", "Công việc")
                )
            )
        )
        coEvery { scenarioRepository.getScenario("s-cafe", any()) } returns
            Scenario("s-cafe", "Quán cà phê", "Gọi đồ uống, hỏi giá và thanh toán", "Prompt")
        coEvery { scenarioRepository.getScenario("s-hotel", any()) } returns
            Scenario("s-hotel", "Khách sạn", "Nhận phòng, hỏi tiện ích và dịch vụ", "Prompt")
        coEvery { scenarioRepository.getScenario("s-office", any()) } returns
            Scenario("s-office", "Văn phòng", "Báo cáo tiến độ dự án với quản lý", "Prompt")
        coEvery { repository.getScenarioPreparationMetadata("s-cafe", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Cafe", "nhân viên quán", "", SpeakingLevel.A2, 5)
        )
        coEvery { repository.getScenarioPreparationMetadata("s-hotel", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Hotel", "lễ tân", "", SpeakingLevel.A2, 5)
        )
        coEvery { repository.getScenarioPreparationMetadata("s-office", any()) } returns Result.success(
            ScenarioPreparationMetadata("", "Office", "quản lý", "", SpeakingLevel.B1, 7)
        )

        val viewModel = PracticeViewModel(repository, scenarioRepository)

        assertEquals(ScenarioCatalogPresentation.POPULATED, viewModel.uiState.value.presentation)
        assertEquals(listOf("ALL", "Đời sống", "Du lịch", "Công việc"), viewModel.uiState.value.categories.map { it.id })
        assertEquals(listOf("cafe", "hotel", "office"), viewModel.uiState.value.scenarios.map { it.id })
        assertEquals(SpeakingLevel.A2, viewModel.uiState.value.scenarios[0].suggestedLevel)
        assertEquals(5, viewModel.uiState.value.scenarios[0].estimatedDurationMinutes)
        assertEquals(SpeakingLevel.B1, viewModel.uiState.value.scenarios[2].suggestedLevel)
        assertEquals(7, viewModel.uiState.value.scenarios[2].estimatedDurationMinutes)

        viewModel.selectCategory("Đời sống")
        assertEquals(listOf("cafe"), viewModel.uiState.value.scenarios.map { it.id })

        viewModel.selectCategory("Du lịch")
        assertEquals(listOf("hotel"), viewModel.uiState.value.scenarios.map { it.id })

        viewModel.selectCategory("Công việc")
        assertEquals(listOf("office"), viewModel.uiState.value.scenarios.map { it.id })

        viewModel.clearFilter()
        assertEquals("ALL", viewModel.uiState.value.selectedCategoryId)
        assertEquals(listOf("cafe", "hotel", "office"), viewModel.uiState.value.scenarios.map { it.id })
    }
}
