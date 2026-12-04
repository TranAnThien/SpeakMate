package com.project.speakmate.ui.training

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.components.state.AssessmentPendingContent
import com.project.speakmate.ui.theme.DesignColor
import com.project.speakmate.ui.training.components.GoalAssessmentStatusContent

@Composable
fun GoalAssessmentResultRoute(
    onBack: () -> Unit,
    onRetryAssessment: () -> Unit,
    onOpenNextGoal: (String) -> Unit,
    onViewCompletedPath: () -> Unit,
    onReturnToPath: () -> Unit,
    onReviewLessons: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalAssessmentResultViewModel = hiltViewModel(),
    onViewSession: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val nextGoalId = state.nextGoalId
    val openNextGoal: () -> Unit = remember(nextGoalId, onOpenNextGoal) {
        {
            if (nextGoalId != null) onOpenNextGoal(nextGoalId)
        }
    }
    if (state.isAwaitingGrading) {
        AssessmentPendingContent(
            onBack = onBack,
            onRetryGrading = viewModel::retryGrading,
            onSaveUnassessed = viewModel::saveUnassessed,
            title = stringResource(R.string.goal_assessment_header),
            modifier = modifier
        )
        return
    }
    if (state.isUnavailable || state.hasLoadError && !state.isSaved) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(DesignColor.Background)
        ) {
            BackAppBar(
                title = stringResource(R.string.goal_assessment_result_header),
                onBack = onBack,
                isClose = true
            )
            GoalAssessmentStatusContent(
                title = stringResource(R.string.goal_assessment_unavailable_title),
                description = stringResource(R.string.goal_assessment_unavailable_description),
                modifier = Modifier.weight(1f)
            )
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onViewSession != null) {
                    PrimaryButton(
                        text = stringResource(R.string.goal_assessment_view_session),
                        onClick = onViewSession
                    )
                } else if (state.hasLoadError) {
                    PrimaryButton(text = stringResource(R.string.content_retry), onClick = viewModel::retry)
                }
                SecondaryButton(
                    text = stringResource(R.string.goal_assessment_return_to_path),
                    onClick = onReturnToPath
                )
            }
        }
        return
    }
    GoalAssessmentResultScreen(
        state = state,
        onBack = onBack,
        onReviewLessons = onReviewLessons,
        onRetryAssessment = onRetryAssessment,
        onOpenNextGoal = openNextGoal,
        onViewCompletedPath = onViewCompletedPath,
        onReturnToPath = onReturnToPath,
        modifier = modifier,
        onRetrySave = viewModel::retrySave,
        onRetryProgress = viewModel::retry
    )
}
