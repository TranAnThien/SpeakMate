package com.project.speakmate.ui.call.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.project.speakmate.R
import com.project.speakmate.domain.model.CallActivityType
import com.project.speakmate.domain.model.CallFailure
import com.project.speakmate.ui.call.state.CallActivityUiState
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.utils.AppConstant

@Composable
fun CallFailureContent(
    activity: CallActivityUiState,
    failure: CallFailure?,
    hasCallStarted: Boolean,
    hasCompletionError: Boolean,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnitReplay = activity.type == CallActivityType.TRAINING_UNIT && activity.isReplay
    val isUnitReplayConnectionFailure = isUnitReplay &&
        !hasCallStarted &&
        !hasCompletionError &&
        failure == CallFailure.CONFIGURATION
    val (titleRes, descriptionRes) =
        when {
            hasCompletionError -> R.string.call_completion_error_title to R.string.call_completion_error
            isUnitReplayConnectionFailure ->
                R.string.call_failure_configuration_title to R.string.call_unit_replay_connection_failure
            failure == CallFailure.CONFIGURATION ->
                R.string.call_failure_configuration_title to R.string.call_failure_configuration
            failure == CallFailure.ACCESS -> R.string.call_failure_access_title to R.string.call_failure_access
            failure == CallFailure.QUOTA -> R.string.call_failure_quota_title to R.string.call_failure_quota
            failure == CallFailure.MODEL -> R.string.call_failure_model_title to R.string.call_failure_model
            failure == CallFailure.TIMEOUT -> R.string.call_failure_timeout_title to R.string.call_failure_timeout
            failure == CallFailure.RESPONSE_TIMEOUT ->
                R.string.call_failure_response_timeout_title to R.string.call_failure_response_timeout
            failure == CallFailure.PROTOCOL -> R.string.call_failure_protocol_title to R.string.call_failure_protocol
            failure == CallFailure.AUDIO -> R.string.call_failure_audio_title to R.string.call_failure_audio
            failure == CallFailure.PLAYBACK_BACKLOG ->
                R.string.call_failure_playback_backlog_title to R.string.call_failure_playback_backlog
            failure == CallFailure.PAUSE_EXPIRED ->
                R.string.call_failure_pause_expired_title to R.string.call_failure_pause_expired
            failure == CallFailure.NETWORK && !hasCallStarted ->
                R.string.call_failure_initial_network_title to R.string.call_failure_initial_network
            else -> R.string.call_failure_title to R.string.call_failure_description
        }
    val title = stringResource(titleRes)
    val description = stringResource(descriptionRes)
    val status = if (isUnitReplayConnectionFailure) {
        rememberCallUnitReplayLabel(activityIndex = activity.index, goalNumber = activity.goalNumber)
    } else if (hasCompletionError) "" else when (failure) {
        CallFailure.CONFIGURATION -> stringResource(R.string.call_failure_configuration_status)
        CallFailure.TIMEOUT -> stringResource(R.string.call_failure_timeout_status)
        CallFailure.PAUSE_EXPIRED -> stringResource(R.string.call_failure_pause_expired_status)
        else -> ""
    }
    val canRetry = hasCompletionError ||
        failure != CallFailure.CONFIGURATION && failure != CallFailure.ACCESS && failure != CallFailure.MODEL
    CallStatusLayout(
        screenTitle = activity.title,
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
