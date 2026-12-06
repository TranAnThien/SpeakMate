package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityContext
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallOutcome
import com.project.speakmate.ui.call.CallRoute
import com.project.speakmate.ui.training.components.TrainingUnavailableScreen
import com.project.speakmate.ui.training.state.TrainingContentStatus

@Composable
fun UnitCallRoute(
    unitId: String,
    isRetry: Boolean,
    onBack: () -> Unit,
    onCompleted: (String, Boolean, String, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UnitPreparationViewModel = hiltViewModel(),
    onCallCancelled: () -> Unit = onBack
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(unitId, isRetry, viewModel) { viewModel.prepareCall(unitId = unitId, isRetry = isRetry) }
    val callActivity = state.activeCallActivity
    if (callActivity == null) {
        val statusCopy = resolvePreparationStatusCopy(state.errorReason, state.isLocked)
        TrainingUnavailableScreen(
            title = stringResource(R.string.preparation_title),
            isLoading = state.status == TrainingContentStatus.LOADING,
            onBack = onBack,
            onRetry = if (statusCopy.returnsToPath) onBack else viewModel::retry,
            errorMessage = "",
            loadingTitleRes =
                if (state.isRestoringContext) R.string.preparation_restoring_title
                else R.string.preparation_loading_title,
            loadingDescriptionRes =
                if (state.isRestoringContext) R.string.preparation_restoring_description
                else R.string.preparation_loading_description,
            errorTitleRes = statusCopy.errorTitleRes,
            errorDescriptionRes = statusCopy.errorDescriptionRes,
            retryTextRes = statusCopy.ctaLabelRes,
            modifier = modifier
        )
    } else {
        val isReplay = state.activeCallIsReplay
        val onPracticeCompleted = remember(onCompleted, isReplay, callActivity.scenario) {
            { attemptId: String ->
                onCompleted(
                    attemptId,
                    isReplay,
                    callActivity.scenario.name,
                    callActivity.scenario.description
                )
            }
        }
        CallRoute(
            scenario = callActivity.scenario,
            activityType = CallActivityType.TRAINING_UNIT,
            onExit = onBack,
            onCallFinished = { session ->
                if (session.outcome == CallOutcome.CANCELLED) onCallCancelled() else onBack()
            },
            activityContext =
                CallActivityContext.Training(
                    activityScenario = callActivity,
                    isReplay = state.activeCallIsReplay
                ),
            onPracticeCompleted = onPracticeCompleted,
            modifier = modifier
        )
    }
}
