package com.project.speakmate.ui.placement.components

import androidx.compose.runtime.Composable
import com.project.speakmate.ui.placement.state.PlacementDialog

@Composable
fun PlacementDialogs(
    activeDialog: PlacementDialog?,
    isRemovingCheckpoint: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDefer: () -> Unit,
    onDiscardCheckpoint: () -> Unit,
    onRetryRemoveCheckpoint: () -> Unit,
    onDismiss: () -> Unit,
    onDiscardRecording: () -> Unit
) {
    when (activeDialog) {
        is PlacementDialog.Resume -> PlacementResumeDialog(
            step = activeDialog.step,
            isRemovingCheckpoint = isRemovingCheckpoint,
            onResume = onResume,
            onRestart = onRestart,
            onDefer = onDefer,
            onDiscardCheckpoint = onDiscardCheckpoint,
            onDismiss = onDismiss
        )
        is PlacementDialog.RemoveCheckpointFailed -> PlacementRemoveCheckpointDialog(
            isRemovingCheckpoint = isRemovingCheckpoint,
            onRetry = onRetryRemoveCheckpoint,
            onDefer = onDismiss
        )
        PlacementDialog.DiscardRecording -> PlacementDiscardRecordingDialog(
            onContinueGrading = onDismiss,
            onDiscardRecording = onDiscardRecording
        )
        null -> Unit
    }
}
