package com.project.speakmate.ui.practice

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun PracticeSummaryRoute(
    onDone: () -> Unit,
    onViewSavedTranscript: (String) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PracticeSummaryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isTranscriptVisible = state.isTranscriptVisible
    val onBack = remember(isTranscriptVisible, viewModel, onDone) {
        { if (isTranscriptVisible) viewModel.hideTranscript() else onDone() }
    }
    val onViewTranscript: () -> Unit = remember(viewModel, onViewSavedTranscript) {
        { viewModel.openTranscript()?.let(onViewSavedTranscript) }
    }
    BackHandler(onBack = onBack)
    PracticeSummaryScreen(
        state = state,
        onBack = onDone,
        onViewTranscript = onViewTranscript,
        onGoHome = onDone,
        onOpenHistory = onOpenHistory,
        modifier = modifier,
        onRetrySave = viewModel::retrySave,
        onCloseTranscript = viewModel::hideTranscript,
        onRetry = viewModel::retry
    )
}
