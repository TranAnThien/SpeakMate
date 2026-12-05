package com.project.speakmate.ui.training

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.project.speakmate.R
import com.project.speakmate.ui.theme.SpeakMateTheme
import com.project.speakmate.ui.training.state.TrainingActivityDestination
import com.project.speakmate.ui.training.state.TrainingContentStatus
import com.project.speakmate.ui.training.state.TrainingGoalUiState
import com.project.speakmate.ui.training.state.TrainingPathUiState
import com.project.speakmate.ui.training.state.TrainingProgressStatus
import com.project.speakmate.ui.training.state.TrainingUnitUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TrainingPathScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private var startPlacementCount = 0
    private var freePracticeCount = 0
    private var retryCount = 0
    private var levelInfoCount = 0
    private var viewCompletedCount = 0
    private var startPromotionCount = 0

    @Test
    fun unassessedStateShowsPlacementAndFreePractice() {
        showScreen(TrainingPathUiState(status = TrainingContentStatus.CONTENT, isUnassessed = true))

        composeRule.onNodeWithText(context.getString(R.string.training_unassessed_title)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.training_start_placement)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.training_free_practice_title)).performClick()

        assertEquals(1, startPlacementCount)
        assertEquals(1, freePracticeCount)
    }

    @Test
    fun staleStateShowsStickyRetryAndLevelInfoActions() {
        showScreen(
            TrainingPathUiState(
                status = TrainingContentStatus.CONTENT,
                level = "A2",
                isStale = true,
                goals = listOf(sampleGoal(TrainingProgressStatus.CURRENT))
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_stale_title)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.training_refresh)).performClick()
        composeRule.onNodeWithText(context.getString(R.string.training_level_info_title)).performClick()

        assertEquals(1, retryCount)
        assertEquals(1, levelInfoCount)
    }

    @Test
    fun completedIntermediatePathShowsPromotionCtaAndSummaryCard() {
        showScreen(
            TrainingPathUiState(
                status = TrainingContentStatus.CONTENT,
                level = "A2",
                isPathCompleted = true,
                completedActivityCount = 8,
                totalActivityCount = 8,
                goals = listOf(sampleGoal(TrainingProgressStatus.COMPLETED))
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.path_completion_promote, "B1")).performClick()
        composeRule.onNodeWithText(context.getString(R.string.training_goals_completed_summary_title, 1, 1))
            .performClick()

        assertEquals(1, startPromotionCount)
        assertEquals(1, viewCompletedCount)
    }

    @Test
    fun completedB2PathShowsReviewCompletedPathCtaWithoutPromotion() {
        showScreen(
            TrainingPathUiState(
                status = TrainingContentStatus.CONTENT,
                level = "B2",
                isPathCompleted = true,
                completedActivityCount = 8,
                totalActivityCount = 8,
                goals = listOf(sampleGoal(TrainingProgressStatus.COMPLETED))
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_view_completed_path)).performClick()
        assertEquals(1, viewCompletedCount)
        assertEquals(0, startPromotionCount)
    }

    private fun sampleGoal(status: TrainingProgressStatus): TrainingGoalUiState =
        TrainingGoalUiState(
            id = "goal-1",
            title = "Gọi món tại quán cà phê",
            summary = "Gọi đồ uống và thanh toán",
            status = status,
            isExpanded = true,
            units =
                listOf(
                    TrainingUnitUiState(
                        id = "unit-1",
                        title = "Unit 1 · Gọi đồ uống",
                        status = status,
                        canOpen = status != TrainingProgressStatus.LOCKED,
                        destination = TrainingActivityDestination.Unit("unit-1")
                    )
                )
        )

    private fun showScreen(state: TrainingPathUiState) {
        composeRule.setContent {
            SpeakMateTheme {
                TrainingPathScreen(
                    state = state,
                    onToggleGoal = {},
                    onOpenGoal = {},
                    onOpenUnit = {},
                    onContinuePath = {},
                    onShowLevelInformation = { levelInfoCount++ },
                    onRetry = { retryCount++ },
                    onStartPlacement = { startPlacementCount++ },
                    onFreePractice = { freePracticeCount++ },
                    onViewCompletedPath = { viewCompletedCount++ },
                    onDismissLevelInformation = {},
                    onDismissGoal = {},
                    onPrepareGoal = {},
                    onDismissNotice = {},
                    onStartPromotion = { startPromotionCount++ }
                )
            }
        }
    }
}
