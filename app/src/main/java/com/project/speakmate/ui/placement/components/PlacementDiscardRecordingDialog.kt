package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.DialogActions
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.dialog.MessageDialog

@Composable
fun PlacementDiscardRecordingDialog(
    onContinueGrading: () -> Unit,
    onDiscardRecording: () -> Unit,
    modifier: Modifier = Modifier
) {
    MessageDialog(
        title = stringResource(R.string.placement_discard_recording_title),
        description = stringResource(R.string.placement_discard_recording_description),
        onDismiss = onContinueGrading,
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogActions(
                primaryText = stringResource(R.string.placement_continue_grading),
                onPrimaryAction = onContinueGrading
            )
            SecondaryButton(
                text = stringResource(R.string.placement_discard_recording),
                onClick = onDiscardRecording
            )
        }
    }
}
