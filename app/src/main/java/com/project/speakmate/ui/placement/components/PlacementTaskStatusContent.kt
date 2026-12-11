package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.project.speakmate.R
import com.project.speakmate.domain.model.PlacementStopReason
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.placement.state.PlacementStatus
import com.project.speakmate.ui.placement.state.PlacementStatusUiState
import com.project.speakmate.utils.AppConstant

@Composable
fun PlacementTaskStatusContent(
    state: PlacementStatusUiState,
    onExit: () -> Unit,
    onContinueAssessment: () -> Unit,
    onRetryAssessment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isProcessing = state.status == PlacementStatus.PROCESSING || state.status == PlacementStatus.LOADING
    val isConfirmation = state.status == PlacementStatus.CONFIRMATION
    val hasNoTask = state.stopReason == PlacementStopReason.NO_TASK_AVAILABLE
    val (marker, fallbackRes) =
        when {
            isProcessing -> null to MascotAnimation.ASSESSING.fallbackRes
            isConfirmation -> AppConstant.CALL_MASCOT_LISTENING_MARKER to R.drawable.img_call_listening
            state.status == PlacementStatus.INSUFFICIENT_EVIDENCE ->
                AppConstant.CALL_MASCOT_MUTED_MARKER to R.drawable.img_call_muted
            else -> AppConstant.CALL_MASCOT_ERROR_MARKER to R.drawable.img_call_error
        }
    PlacementStateContent(
        title = rememberPlacementStatusTitle(state),
        description = rememberPlacementStatusDescription(state),
        headerTitle = if (state.canRetryLoad || hasNoTask) stringResource(R.string.placement_title) else null,
        statusLabel = if (isProcessing) {
            stringResource(
                if (state.status == PlacementStatus.LOADING) R.string.placement_restoring_status
                else R.string.placement_grading_status
            )
        } else null,
        isProcessing = isProcessing,
        onBack = onExit,
        modifier = modifier,
        illustration = {
            AnimatedMascot(
                animation = if (isProcessing) MascotAnimation.ASSESSING else MascotAnimation.CALL_MASCOT,
                modifier = Modifier.size(160.dp),
                marker = marker,
                iterations = if (isProcessing) LottieConstants.IterateForever else 1,
                fallbackRes = fallbackRes
            )
        },
        actions = {
            if (state.isTimeLimitReached) {
                val maxAudioMinutes =
                    AppConstant.MAX_ASSESSMENT_AUDIO_MILLIS /
                        (AppConstant.MILLIS_PER_SECOND * AppConstant.SECONDS_PER_MINUTE)
                DetailText(text = stringResource(R.string.placement_time_limit_notice, maxAudioMinutes))
            }
            if (!isProcessing) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton(
                        text = stringResource(
                            when {
                                isConfirmation -> R.string.placement_continue
                                hasNoTask -> R.string.placement_return_to_path
                                state.canRetryLoad -> R.string.content_retry
                                state.status == PlacementStatus.INSUFFICIENT_EVIDENCE ->
                                    R.string.assessment_record_again
                                else -> R.string.placement_restart_assessment
                            }
                        ),
                        onClick = when {
                            isConfirmation -> onContinueAssessment
                            hasNoTask -> onExit
                            else -> onRetryAssessment
                        }
                    )
                    if (!hasNoTask) {
                        SecondaryButton(
                            text = stringResource(
                                if (state.canRetryLoad) R.string.placement_return_to_path
                                else R.string.placement_later
                            ),
                            onClick = onExit
                        )
                    }
                }
            }
        }
    )
}
