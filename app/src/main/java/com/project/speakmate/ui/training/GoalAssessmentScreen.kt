package com.project.speakmate.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.SpeakingCriteriaResult
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.text.CaptionText
import com.project.speakmate.ui.components.text.HeadingText
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.GoalAssessmentRequiredActions
import com.project.speakmate.ui.training.components.GoalAssessmentTextCard
import com.project.speakmate.ui.training.state.GoalAssessmentUiState

@Composable
fun GoalAssessmentScreen(
    state: GoalAssessmentUiState,
    onBack: () -> Unit,
    onStartAssessment: () -> Unit,
    onReviewLessons: () -> Unit,
    modifier: Modifier = Modifier,
    noticeContent: @Composable () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DesignColor.Background)
    ) {
        BackAppBar(title = stringResource(R.string.goal_assessment_header), onBack = onBack)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CaptionText(
                text = if (state.isReplay) {
                    stringResource(R.string.goal_assessment_replay_eyebrow, state.goalNumber, state.goalCount)
                } else {
                    stringResource(
                        R.string.goal_assessment_intro_eyebrow,
                        state.goalNumber,
                        state.goalCount,
                        state.completedUnitCount
                    )
                }
            )
            HeadingText(text = state.title)
            GoalAssessmentTextCard(
                title = stringResource(
                    if (state.isReplay) R.string.goal_assessment_replay_introduction_title
                    else R.string.goal_assessment_introduction_title
                ),
                text = stringResource(
                    if (state.isReplay) R.string.goal_assessment_replay_introduction
                    else R.string.goal_assessment_runtime_introduction,
                    state.description
                ),
                isHighlighted = false
            )
            GoalAssessmentTextCard(
                title = stringResource(R.string.goal_assessment_calculation_title),
                text =
                    stringResource(
                        R.string.goal_assessment_calculation_actions,
                        state.requiredActions.size,
                        SpeakingCriteriaResult.PASS_MIN_MET_COUNT,
                        SpeakingCriteriaResult.CRITERIA_COUNT,
                        SpeakingCriteriaResult.PARTIAL_MET_COUNT,
                        SpeakingCriteriaResult.PARTIAL_MET_COUNT - 1
                    ),
                isHighlighted = true
            )
            GoalAssessmentRequiredActions(actions = state.requiredActions)
        }
        noticeContent()
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryButton(
                text = stringResource(
                    if (state.isReplay) R.string.goal_assessment_replay_action else R.string.goal_assessment_start
                ),
                onClick = onStartAssessment,
                enabled = !state.isStarting
            )
            SecondaryButton(
                text = stringResource(R.string.goal_assessment_review_before_start),
                onClick = onReviewLessons
            )
        }
    }
}
