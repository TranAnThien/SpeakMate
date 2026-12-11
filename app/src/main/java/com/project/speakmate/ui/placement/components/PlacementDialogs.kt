package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.PlacementRole
import com.project.speakmate.domain.model.PlacementStep
import com.project.speakmate.ui.components.button.DialogActions
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.dialog.MessageDialog
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.ui.placement.state.PlacementDialog

@Composable
fun PlacementDialogs(
    activeDialog: PlacementDialog?,
    isRemovingCheckpoint: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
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

@Composable
private fun PlacementResumeDialog(
    step: PlacementStep,
    isRemovingCheckpoint: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDiscardCheckpoint: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    MessageDialog(
        title = stringResource(R.string.placement_resume_title),
        description = stringResource(
            when (step.role) {
                PlacementRole.INITIAL -> R.string.placement_resume_initial_description
                PlacementRole.PROBE -> R.string.placement_resume_probe_description
                PlacementRole.CONFIRMATION -> R.string.placement_resume_confirmation_description
            },
            step.level.name
        ),
        onDismiss = onDismiss,
        modifier = modifier,
        shouldDismissOnClickOutside = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isRemovingCheckpoint) SpeakMateLoadingIndicator()
            else DialogActions(primaryText = stringResource(R.string.placement_resume), onPrimaryAction = onResume)
            SecondaryButton(
                text = stringResource(R.string.placement_restart_from_a2),
                onClick = onRestart,
                enabled = !isRemovingCheckpoint
            )
            SecondaryButton(
                text = stringResource(R.string.placement_later),
                onClick = onDismiss,
                enabled = !isRemovingCheckpoint
            )
            SecondaryButton(
                text = stringResource(R.string.placement_discard_checkpoint),
                onClick = onDiscardCheckpoint,
                enabled = !isRemovingCheckpoint
            )
        }
    }
}

@Composable
private fun PlacementRemoveCheckpointDialog(
    isRemovingCheckpoint: Boolean,
    onRetry: () -> Unit,
    onDefer: () -> Unit,
    modifier: Modifier = Modifier
) {
    MessageDialog(
        title = stringResource(R.string.placement_remove_checkpoint_failed_title),
        description = stringResource(R.string.placement_remove_checkpoint_failed_description),
        onDismiss = onDefer,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isRemovingCheckpoint) SpeakMateLoadingIndicator()
            else DialogActions(primaryText = stringResource(R.string.placement_retry_remove), onPrimaryAction = onRetry)
            SecondaryButton(
                text = stringResource(R.string.placement_keep_for_later),
                onClick = onDefer,
                enabled = !isRemovingCheckpoint
            )
        }
    }
}
