package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.project.speakmate.ui.training.components.GoalAssessmentPreparationStatusScreen
import com.project.speakmate.ui.training.state.TrainingContentStatus

@Composable
fun GoalAssessmentRoute(
    onBack: () -> Unit,
    onStartAssessment: () -> Unit,
    onReviewLessons: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GoalAssessmentViewModel = hiltViewModel(),
    noticeContent: @Composable () -> Unit = {},
    onReturnToPath: () -> Unit = onBack
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val startAssessment by rememberUpdatedState(onStartAssessment)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.cancelStart() }
    LaunchedEffect(viewModel) { viewModel.resumePreparation() }
    LaunchedEffect(state.isStartReady, viewModel, owner) {
        if (state.isStartReady)
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumeStartReady()) startAssessment()
            }
    }
    if (state.status != TrainingContentStatus.CONTENT) {
        GoalAssessmentPreparationStatusScreen(
            status = state.status,
            isLocked = state.isLocked,
            isRemoved = state.isRemoved,
            onBack = onBack,
            onRetry = viewModel::retry,
            onReturnToPath = onReturnToPath,
            modifier = modifier,
            noticeContent = noticeContent
        )
    } else {
        GoalAssessmentScreen(
            state = state,
            onBack = onBack,
            onStartAssessment = viewModel::prepareStart,
            onReviewLessons = onReviewLessons,
            modifier = modifier,
            noticeContent = noticeContent
        )
    }
}
