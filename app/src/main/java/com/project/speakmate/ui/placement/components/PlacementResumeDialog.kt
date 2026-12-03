package com.project.speakmate.ui.placement.components

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.DialogActions
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.dialog.MessageDialog
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator
import com.project.speakmate.domain.model.PlacementStep
import com.project.speakmate.domain.model.PlacementRole

@Composable
fun PlacementResumeDialog(
    step: PlacementStep,
    isRemovingCheckpoint: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDefer: () -> Unit,
    onDiscardCheckpoint: () -> Unit,
    modifier: Modifier = Modifier,
    onDismiss: () -> Unit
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
                onClick = onDefer,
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
