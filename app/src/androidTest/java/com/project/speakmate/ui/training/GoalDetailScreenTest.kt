package com.project.speakmate.ui.training

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.project.speakmate.R
import com.project.speakmate.ui.theme.SpeakMateTheme
import com.project.speakmate.ui.training.state.GoalDetailUiState
import com.project.speakmate.ui.training.state.TrainingActivityDestination
import com.project.speakmate.ui.training.state.TrainingProgressStatus
import com.project.speakmate.ui.training.state.TrainingUnitUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GoalDetailScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private var prepareCount = 0
    private var backCount = 0

    @Test
    fun currentUnitShowsShortUnitPrepareButton() {
        showSheet(
            GoalDetailUiState(
                title = "Đặt phòng khách sạn",
                description = "Hỏi phòng trống và tiện nghi",
                canPrepareCurrentUnit = true,
                units =
                    listOf(
                        TrainingUnitUiState(
                            id = "unit-2",
                            title = "Unit 05: Yêu cầu tiện nghi",
                            status = TrainingProgressStatus.CURRENT,
                            canOpen = true,
                            destination = TrainingActivityDestination.Unit("unit-2")
                        )
                    )
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_prepare_unit_named, "Unit 05")).performClick()
        assertEquals(1, prepareCount)
    }

    @Test
    fun currentAssessmentShowsPrepareAssessmentButton() {
        showSheet(
            GoalDetailUiState(
                title = "Đặt phòng khách sạn",
                description = "Hoàn thành đánh giá mục tiêu",
                canPrepareCurrentUnit = true,
                units =
                    listOf(
                        TrainingUnitUiState(
                            id = "unit-1",
                            title = "Unit 1 · Hỏi phòng",
                            status = TrainingProgressStatus.COMPLETED,
                            canOpen = true,
                            destination = TrainingActivityDestination.Unit("unit-1")
                        ),
                        TrainingUnitUiState(
                            id = "goal-1",
                            title = "Đánh giá mục tiêu",
                            status = TrainingProgressStatus.CURRENT,
                            isAssessment = true,
                            canOpen = true,
                            destination = TrainingActivityDestination.GoalAssessment("goal-1")
                        )
                    )
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_prepare_assessment)).performClick()
        assertEquals(1, prepareCount)
    }

    @Test
    fun completedGoalShowsRetryAssessmentButton() {
        showSheet(
            GoalDetailUiState(
                title = "Gọi món tại quán cà phê",
                description = "Gọi đồ uống và thanh toán",
                canPrepareCurrentUnit = true,
                isCompleted = true,
                units =
                    listOf(
                        TrainingUnitUiState(
                            id = "unit-1",
                            title = "Unit 1 · Gọi đồ uống",
                            status = TrainingProgressStatus.COMPLETED,
                            canOpen = true,
                            destination = TrainingActivityDestination.Unit("unit-1")
                        ),
                        TrainingUnitUiState(
                            id = "goal-1",
                            title = "Đánh giá mục tiêu",
                            status = TrainingProgressStatus.COMPLETED,
                            isAssessment = true,
                            canOpen = true,
                            destination = TrainingActivityDestination.GoalAssessment("goal-1")
                        )
                    )
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_retry_assessment)).performClick()
        assertEquals(1, prepareCount)
    }

    @Test
    fun assessmentOnlyGoalShowsViewAssessmentButton() {
        showSheet(
            GoalDetailUiState(
                title = "Đặt phòng khách sạn",
                canPrepareCurrentUnit = true,
                units =
                    listOf(
                        TrainingUnitUiState(
                            id = "goal-1",
                            title = "Đánh giá mục tiêu",
                            status = TrainingProgressStatus.CURRENT,
                            isAssessment = true,
                            canOpen = true,
                            destination = TrainingActivityDestination.GoalAssessment("goal-1")
                        )
                    )
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_assessment_only_title)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.training_view_assessment)).performClick()
        assertEquals(1, prepareCount)
    }

    @Test
    fun unconfiguredGoalShowsEmptyMessageAndCloseButton() {
        showSheet(
            GoalDetailUiState(
                title = "Mục tiêu",
                isConfigured = false,
                units = emptyList()
            )
        )

        composeRule.onNodeWithText(context.getString(R.string.training_goal_unconfigured_title)).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.content_close)).performClick()
        assertEquals(1, backCount)
    }

    private fun showSheet(state: GoalDetailUiState) {
        composeRule.setContent {
            SpeakMateTheme {
                GoalDetailScreen(
                    state = state,
                    onBack = { backCount++ },
                    onOpenUnit = {},
                    onPrepareCurrentUnit = { prepareCount++ },
                    onReturnToPath = { backCount++ }
                )
            }
        }
    }
}
