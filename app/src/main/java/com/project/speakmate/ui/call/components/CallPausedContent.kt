package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun CallPausedContent(
    screenTitle: String,
    isResuming: Boolean,
    hasNetworkRecovered: Boolean,
    isTranscriptAvailable: Boolean,
    onResumeCall: () -> Unit,
    onOpenTranscript: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    CallPermissionContent(
        screenTitle = screenTitle,
        title = stringResource(
            if (isResuming) R.string.call_resuming_title else R.string.call_paused_title
        ),
        description = stringResource(
            when {
                isResuming -> R.string.call_resuming_description
                hasNetworkRecovered -> R.string.call_network_recovered_paused
                else -> R.string.call_paused_description
            }
        ),
        marker = if (isResuming) AppConstant.CALL_MASCOT_IDLE_MARKER else AppConstant.CALL_MASCOT_MUTED_MARKER,
        modifier = modifier,
        status = stringResource(
            if (isResuming) R.string.call_resuming_status else R.string.call_paused_status
        ),
        mascotSize = if (isResuming) 184.dp else 200.dp,
        footer = {
            if (isResuming) {
                PrimaryButton(
                    text = stringResource(R.string.call_resuming_action),
                    onClick = onResumeCall,
                    enabled = false,
                    isLoading = true
                )
            }
            SecondaryButton(text = stringResource(R.string.call_end), onClick = onEndCall)
        }
    ) {
        if (!isResuming) {
            PrimaryButton(text = stringResource(R.string.call_resume_action), onClick = onResumeCall)
            if (isTranscriptAvailable && !hasNetworkRecovered) {
                SecondaryButton(text = stringResource(R.string.call_transcript), onClick = onOpenTranscript)
            }
        }
    }
}
