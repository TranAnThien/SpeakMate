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
    onBack: () -> Unit,
    onContinueAssessment: () -> Unit,
    onRetryAssessment: () -> Unit,
    onDeferAssessment: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isProcessing = state.status == PlacementStatus.PROCESSING || state.status == PlacementStatus.LOADING
    val isConfirmation = state.status == PlacementStatus.CONFIRMATION
    val hasNoTask = state.stopReason == PlacementStopReason.NO_TASK_AVAILABLE
    val marker = when {
        isConfirmation -> AppConstant.CALL_MASCOT_LISTENING_MARKER
        state.status == PlacementStatus.INSUFFICIENT_EVIDENCE -> AppConstant.CALL_MASCOT_MUTED_MARKER
        else -> AppConstant.CALL_MASCOT_ERROR_MARKER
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
        onBack = onBack,
        modifier = modifier,
        illustration = {
            AnimatedMascot(
                animation = if (isProcessing) MascotAnimation.ASSESSING else MascotAnimation.CALL_MASCOT,
                modifier = Modifier.size(160.dp),
                marker = if (isProcessing) null else marker,
                iterations = if (isProcessing) LottieConstants.IterateForever else 1,
                fallbackRes = when {
                    isProcessing -> MascotAnimation.ASSESSING.fallbackRes
                    isConfirmation -> R.drawable.img_call_listening
                    state.status == PlacementStatus.INSUFFICIENT_EVIDENCE -> R.drawable.img_call_muted
                    else -> R.drawable.img_call_error
                }
            )
        },
        actions = {
            if (state.isTimeLimitReached) DetailText(text = stringResource(R.string.placement_time_limit_notice))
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
                            hasNoTask -> onGoHome
                            else -> onRetryAssessment
                        }
                    )
                    if (!hasNoTask) {
                        SecondaryButton(
                            text = stringResource(
                                if (state.canRetryLoad) R.string.placement_return_to_path
                                else R.string.placement_later
                            ),
                            onClick = if (isConfirmation) onDeferAssessment else onGoHome
                        )
                    }
                }
            }
        }
    )
}
