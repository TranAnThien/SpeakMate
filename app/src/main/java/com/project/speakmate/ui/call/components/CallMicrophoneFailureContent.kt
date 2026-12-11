package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.rules.CallTimingRules
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun CallMicrophoneFailureContent(
    title: String,
    hasRecoveryExpired: Boolean,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    CallPermissionContent(
        screenTitle = title,
        title = stringResource(
            if (hasRecoveryExpired) R.string.call_permission_expired_title
            else R.string.call_permission_start_failed_title
        ),
        description =
            if (hasRecoveryExpired) {
                stringResource(
                    R.string.call_permission_expired_description,
                    CallTimingRules.MICROPHONE_WINDOW_MILLIS / AppConstant.MILLIS_PER_SECOND
                )
            } else {
                stringResource(R.string.call_permission_start_failed_description)
            },
        marker = if (hasRecoveryExpired) AppConstant.CALL_MASCOT_ERROR_MARKER
            else AppConstant.CALL_MASCOT_MUTED_MARKER,
        modifier = modifier
    ) {
        PrimaryButton(
            text = stringResource(
                if (hasRecoveryExpired) R.string.call_permission_retry_expired
                else R.string.call_recheck_permission
            ),
            onClick = onRetry
        )
        CallPermissionTextButton(
            text = stringResource(
                if (hasRecoveryExpired) R.string.call_permission_return_to_preparation else R.string.call_back
            ),
            onClick = onExit
        )
    }
}
