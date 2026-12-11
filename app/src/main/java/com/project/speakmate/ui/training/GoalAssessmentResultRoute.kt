package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
    GoalAssessmentResultScreen(
        state = state,
        onBack = onBack,
        onReviewLessons = onReviewLessons,
        onRetryAssessment = onRetryAssessment,
        onOpenNextGoal = openNextGoal,
        onViewCompletedPath = onViewCompletedPath,
        onReturnToPath = onReturnToPath,
        onRetrySave = viewModel::retrySave,
        onRetryProgress = viewModel::retry,
        onRetryGrading = viewModel::retryGrading,
        onSaveUnassessed = viewModel::saveUnassessed,
        modifier = modifier,
        onViewSession = onViewSession
    )
}
