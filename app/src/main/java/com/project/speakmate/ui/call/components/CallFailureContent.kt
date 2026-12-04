package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun CallFailureContent(
    screenTitle: String,
    failure: CallFailure?,
    hasCallStarted: Boolean,
    hasCompletionError: Boolean,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    isUnitReplay: Boolean = false,
    activityIndex: Int? = null,
    goalNumber: Int? = null
) {
    val isUnitReplayConnectionFailure = isUnitReplay &&
        !hasCallStarted &&
        !hasCompletionError &&
        failure == CallFailure.CONFIGURATION
    val title = stringResource(
        if (hasCompletionError) R.string.call_completion_error_title
        else when (failure) {
            CallFailure.CONFIGURATION -> R.string.call_failure_configuration_title
            CallFailure.ACCESS -> R.string.call_failure_access_title
            CallFailure.QUOTA -> R.string.call_failure_quota_title
            CallFailure.MODEL -> R.string.call_failure_model_title
            CallFailure.TIMEOUT -> R.string.call_failure_timeout_title
            CallFailure.RESPONSE_TIMEOUT -> R.string.call_failure_response_timeout_title
            CallFailure.PROTOCOL -> R.string.call_failure_protocol_title
            CallFailure.AUDIO -> R.string.call_failure_audio_title
            CallFailure.PLAYBACK_BACKLOG -> R.string.call_failure_playback_backlog_title
            CallFailure.PAUSE_EXPIRED -> R.string.call_failure_pause_expired_title
            CallFailure.NETWORK ->
                if (hasCallStarted) R.string.call_failure_title else R.string.call_failure_initial_network_title
            else -> R.string.call_failure_title
        }
    )
    val description = stringResource(
        if (hasCompletionError) R.string.call_completion_error
        else if (isUnitReplayConnectionFailure) R.string.call_unit_replay_connection_failure
        else when (failure) {
            CallFailure.CONFIGURATION -> R.string.call_failure_configuration
            CallFailure.ACCESS -> R.string.call_failure_access
            CallFailure.QUOTA -> R.string.call_failure_quota
            CallFailure.MODEL -> R.string.call_failure_model
            CallFailure.TIMEOUT -> R.string.call_failure_timeout
            CallFailure.RESPONSE_TIMEOUT -> R.string.call_failure_response_timeout
            CallFailure.PROTOCOL -> R.string.call_failure_protocol
            CallFailure.MICROPHONE_PERMISSION -> R.string.call_failure_microphone
            CallFailure.AUDIO -> R.string.call_failure_audio
            CallFailure.PLAYBACK_BACKLOG -> R.string.call_failure_playback_backlog
            CallFailure.PAUSE_EXPIRED -> R.string.call_failure_pause_expired
            CallFailure.NETWORK ->
                if (hasCallStarted) R.string.call_failure_description else R.string.call_failure_initial_network
            CallFailure.RESUME_TIMEOUT,
            null -> R.string.call_failure_description
        }
    )
    val status = if (isUnitReplayConnectionFailure) {
        rememberCallUnitReplayLabel(activityIndex = activityIndex, goalNumber = goalNumber)
    } else if (hasCompletionError) "" else when (failure) {
        CallFailure.CONFIGURATION -> stringResource(R.string.call_failure_configuration_status)
        CallFailure.TIMEOUT -> stringResource(R.string.call_failure_timeout_status)
        CallFailure.PAUSE_EXPIRED -> stringResource(R.string.call_failure_pause_expired_status)
        else -> ""
    }
    val canRetry = hasCompletionError ||
        failure != CallFailure.CONFIGURATION && failure != CallFailure.ACCESS && failure != CallFailure.MODEL
    CallPermissionContent(
        screenTitle = screenTitle,
        title = title,
        description = description,
        marker = AppConstant.CALL_MASCOT_ERROR_MARKER,
        modifier = modifier,
        status = status
    ) {
        if (canRetry) {
            PrimaryButton(
                text = stringResource(
                    if (hasCompletionError) R.string.call_retry_completion else R.string.call_retry_connection
                ),
                onClick = onRetry
            )
            if (!hasCompletionError && failure == CallFailure.PAUSE_EXPIRED) {
                SecondaryButton(text = stringResource(R.string.call_exit), onClick = onExit)
            } else {
                CallPermissionTextButton(text = stringResource(R.string.call_exit), onClick = onExit)
            }
        } else {
            PrimaryButton(text = stringResource(R.string.call_exit), onClick = onExit)
        }
    }
}
