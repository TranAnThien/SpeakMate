package com.project.speakmate.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle

@Composable
fun SessionDetailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onReturnToPath: () -> Unit = onBack,
    viewModel: SessionDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    val returnToHistory by rememberUpdatedState(onBack)
    LaunchedEffect(state.pendingNavigateBack, viewModel, owner) {
        if (state.pendingNavigateBack) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (viewModel.consumePendingNavigateBack()) {
                    returnToHistory()
                }
            }
        }
    }
    SessionDetailScreen(
        state = state,
        onBack = onBack,
        onRetrySession = viewModel::retry,
        onRetryTranscript = viewModel::retryTranscript,
        onReturnToHistory = onBack,
        onReturnToPath = onReturnToPath,
        onRetryGrading = viewModel::retryGrading,
        onSaveUnassessed = viewModel::saveUnassessed,
        onRetrySave = viewModel::retrySave,
        onRequestDiscard = viewModel::requestDiscard,
        onConfirmDiscard = viewModel::confirmDiscard,
        onCancelDiscard = viewModel::cancelDiscard,
        modifier = modifier
    )
}
