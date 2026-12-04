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
import com.project.speakmate.ui.components.state.SpeakMateLoadingIndicator

@Composable
fun PlacementRemoveCheckpointDialog(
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
