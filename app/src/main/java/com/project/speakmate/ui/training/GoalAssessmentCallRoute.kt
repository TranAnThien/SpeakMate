package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.ui.call.CallRoute
import com.project.speakmate.ui.training.components.GoalAssessmentPreparationStatusScreen

@Composable
fun GoalAssessmentCallRoute(
    isRetry: Boolean,
    onBack: () -> Unit,
    onCompleted: (String, Boolean) -> Unit,
    onCallCancelled: () -> Unit,
    onReturnToPath: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalAssessmentViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(isRetry, viewModel) { viewModel.prepareCall(isRetry = isRetry) }
    val callActivity = state.activeCallActivity
    if (callActivity == null) {
        GoalAssessmentPreparationStatusScreen(
            status = state.status,
            isLocked = state.isLocked,
            isRemoved = state.isRemoved,
            onBack = onBack,
            onRetry = viewModel::retry,
            onReturnToPath = onReturnToPath,
            modifier = modifier
        )
    } else {
        CallRoute(
            activityContext =
                CallActivityContext.Training(
                    activityScenario = callActivity,
                    isReplay = state.activeCallIsReplay,
                    goalTitle = state.goalTitle
                ),
            onExit = onBack,
            onCallFinished = { session ->
                if (session.outcome == CallOutcome.CANCELLED) onCallCancelled() else onBack()
            },
            onPracticeCompleted = { attemptId -> onCompleted(attemptId, state.activeCallIsReplay) },
            modifier = modifier
        )
    }
}
