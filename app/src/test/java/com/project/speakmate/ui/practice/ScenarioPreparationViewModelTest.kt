package com.project.speakmate.ui.practice

import androidx.lifecycle.SavedStateHandle
import com.project.speakmate.domain.model.FreePractice
import com.project.speakmate.domain.model.Scenario
import com.project.speakmate.domain.model.ScenarioPreparationMetadata
import com.project.speakmate.test.FakeAuthRepository
import com.project.speakmate.test.FakePracticeRepository
import com.project.speakmate.test.FakeScenarioRepository
import com.project.speakmate.test.MainDispatcherRule
import com.project.speakmate.test.SavedStateHandleRule
import com.project.speakmate.ui.practice.state.ScenarioPreparationPresentation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
        assertEquals("Coffee chat", state.title)
        assertEquals("https://example.com/coffee.jpg", state.imageUrl)
        assertEquals("You are in a coffee shop", state.context)
        assertEquals("Barista", state.aiRole)
        assertEquals("Ask about the menu", state.preCallHint)

        assertEquals("Prompt", state.scenario?.promptTemplate)
        viewModel.prepareCall()
        assertTrue(viewModel.uiState.value.isStarting)

        viewModel.cancelStart()
        assertTrue(!viewModel.uiState.value.isStarting)
    }
}
