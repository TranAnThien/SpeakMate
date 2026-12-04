package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun CallMicrophoneBlockedContent(
    title: String,
    hasRecoveryFailed: Boolean,
    isResuming: Boolean,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    CallPermissionContent(
        screenTitle = title,
        title = stringResource(R.string.call_microphone_blocked_title),
        description = stringResource(
            if (hasRecoveryFailed) R.string.call_microphone_still_blocked_notice
            else R.string.call_microphone_blocked_notice
        ),
        marker = AppConstant.CALL_MASCOT_MUTED_MARKER,
        status = stringResource(R.string.call_microphone_blocked),
        modifier = modifier,
        footer = {
            SecondaryButton(text = stringResource(R.string.call_end), onClick = onEndCall)
        }
    ) {
        PrimaryButton(text = stringResource(R.string.call_open_settings), onClick = onOpenSettings)
        SecondaryButton(
            text = stringResource(R.string.call_try_resume),
            onClick = onRetry,
            isTonal = true,
            enabled = !isResuming
        )
    }
}
