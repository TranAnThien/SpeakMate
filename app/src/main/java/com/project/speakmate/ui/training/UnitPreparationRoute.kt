package com.project.speakmate.ui.training

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.project.speakmate.ui.components.header.BackAppBar
import com.project.speakmate.ui.training.components.TrainingUnavailableContent
import com.project.speakmate.ui.training.state.PreparationErrorReason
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
            onPlayWord = viewModel::playText,
            onPlayPattern = viewModel::playText,
            onPlayExample = viewModel::playText,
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
        Column(modifier.fillMaxSize()) {
            BackAppBar(stringResource(R.string.preparation_title), onBack)
            TrainingUnavailableContent(
                isLoading = state.status == TrainingContentStatus.LOADING,
                onRetry = if (statusCopy.returnsToPath) onBack else viewModel::retry,
                errorMessage = "",
                loadingTitleRes = loadingTitleRes,
                loadingDescriptionRes = loadingDescriptionRes,
                errorTitleRes = statusCopy.errorTitleRes,
                errorDescriptionRes = statusCopy.errorDescriptionRes,
                retryTextRes = statusCopy.ctaLabelRes,
                modifier = Modifier.weight(1f)
            )
            noticeContent()
        }
    }
}

internal data class PreparationStatusCopy(
    val errorTitleRes: Int,
    val errorDescriptionRes: Int,
    val ctaLabelRes: Int,
    val returnsToPath: Boolean
)

internal fun resolvePreparationStatusCopy(
    errorReason: PreparationErrorReason?,
    isLocked: Boolean
): PreparationStatusCopy =
    when (errorReason) {
        PreparationErrorReason.UNIT_LOCKED ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_unit_locked_title,
                errorDescriptionRes = R.string.preparation_unit_locked,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        PreparationErrorReason.UNIT_UNAVAILABLE ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_unit_unavailable_title,
                errorDescriptionRes = R.string.preparation_unit_unavailable_description,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        PreparationErrorReason.INCOMPLETE_CONFIGURATION ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_incomplete_config_title,
                errorDescriptionRes = R.string.preparation_incomplete_config_description,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        else ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_error_title,
                errorDescriptionRes = R.string.preparation_error_description,
                ctaLabelRes = if (isLocked) R.string.preparation_back_to_path else R.string.content_retry,
                returnsToPath = isLocked
            )
    }
