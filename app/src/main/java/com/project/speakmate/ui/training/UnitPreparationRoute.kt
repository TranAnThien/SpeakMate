package com.project.speakmate.ui.training

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.project.speakmate.R
import com.project.speakmate.ui.training.components.TrainingUnavailableScreen
import com.project.speakmate.ui.training.state.TrainingContentStatus

@Composable
fun UnitPreparationRoute(
    unitId: String,
    onBack: () -> Unit,
    onStartRoleplay: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UnitPreparationViewModel = hiltViewModel(),
    noticeContent: @Composable () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val startRoleplay by rememberUpdatedState(onStartRoleplay)
    LaunchedEffect(state.isStartReady, viewModel, lifecycleOwner) {
        if (state.isStartReady)
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumeStartReady()) startRoleplay()
            }
    }
    LaunchedEffect(unitId, viewModel) { viewModel.getPreparation(unitId) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.stopPronunciation()
        viewModel.cancelStart()
    }
    if (state.status == TrainingContentStatus.CONTENT) {
        UnitPreparationScreen(
            state = state,
            onBack = onBack,
            onSelectSection = viewModel::selectSection,
            onStartRoleplay = viewModel::prepareStart,
            onPlayText = viewModel::playText,
            modifier = modifier,
            noticeContent = noticeContent
        )
    } else {
        val statusCopy = resolvePreparationStatusCopy(state.errorReason, state.isLocked)
        val loadingTitleRes =
            if (state.isRestoringContext) R.string.preparation_restoring_title
            else R.string.preparation_loading_title
        val loadingDescriptionRes =
            if (state.isRestoringContext) R.string.preparation_restoring_description
            else R.string.preparation_loading_description
        TrainingUnavailableScreen(
            title = stringResource(R.string.preparation_title),
            isLoading = state.status == TrainingContentStatus.LOADING,
            onBack = onBack,
            onRetry = if (statusCopy.returnsToPath) onBack else viewModel::retry,
            modifier = modifier,
            loadingTitleRes = loadingTitleRes,
            loadingDescriptionRes = loadingDescriptionRes,
            errorTitleRes = statusCopy.errorTitleRes,
            errorDescriptionRes = statusCopy.errorDescriptionRes,
            retryTextRes = statusCopy.ctaLabelRes,
            noticeContent = noticeContent
        )
    }
}
