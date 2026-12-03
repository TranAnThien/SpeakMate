package com.project.speakmate.ui.placement.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.DialogActions
import com.project.speakmate.ui.components.dialog.MessageDialog
import com.project.speakmate.ui.placement.state.ReassessmentDialog

@Composable
fun ReassessmentDialogs(
    activeDialog: ReassessmentDialog?,
    onDismiss: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (activeDialog) {
        ReassessmentDialog.DiscardRecording -> PlacementDiscardRecordingDialog(
            onContinueGrading = onDismiss,
            onDiscardRecording = onDiscard,
            modifier = modifier
        )
        ReassessmentDialog.DiscardResult -> MessageDialog(
            title = stringResource(R.string.promotion_discard_result_title),
            description = stringResource(R.string.promotion_discard_result_description),
            onDismiss = onDismiss,
            modifier = modifier
        ) {
            DialogActions(
                primaryText = stringResource(R.string.promotion_discard_result),
                secondaryText = stringResource(R.string.call_stay),
                onPrimaryAction = onDiscard,
                onSecondaryAction = onDismiss,
                isDestructive = true
            )
        }
        null -> Unit
    }
}
