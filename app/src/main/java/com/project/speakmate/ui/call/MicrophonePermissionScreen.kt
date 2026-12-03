package com.project.speakmate.ui.call

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.ui.call.components.CallPermissionContent
import com.project.speakmate.ui.call.components.CallPermissionTextButton
import com.project.speakmate.ui.call.state.MicrophonePermissionPresentation
import com.project.speakmate.ui.call.state.MicrophonePermissionUiState
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun MicrophonePermissionScreen(
    state: MicrophonePermissionUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRecheckPermission: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = ""
) {
    val isRationale = state.presentation == MicrophonePermissionPresentation.RATIONALE
    CallPermissionContent(
        screenTitle = title,
        title = stringResource(
            if (isRationale) R.string.call_permission_rationale_title else R.string.call_permission_denied_title
        ),
        description = stringResource(
            when {
                isRationale -> R.string.call_permission_rationale_description
                state.hasRecheckFailed -> R.string.call_microphone_still_blocked_notice
                state.hasSettingsLaunchFailed -> R.string.call_permission_settings_failed_description
                else -> R.string.call_permission_denied_description
            }
        ),
        marker = if (isRationale) AppConstant.CALL_MASCOT_IDLE_MARKER else AppConstant.CALL_MASCOT_MUTED_MARKER,
        modifier = modifier
    ) {
        if (isRationale) {
            PrimaryButton(text = stringResource(R.string.call_allow_microphone), onClick = onRequestPermission)
        } else {
            PrimaryButton(text = stringResource(R.string.call_open_settings), onClick = onOpenSettings)
            SecondaryButton(
                text = stringResource(R.string.call_recheck_permission),
                onClick = onRecheckPermission,
                isTonal = true
            )
        }
        CallPermissionTextButton(
            text = stringResource(if (isRationale) R.string.call_permission_later else R.string.call_back),
            onClick = onBack
        )
    }
}
