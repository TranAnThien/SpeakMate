package com.project.speakmate.ui.placement.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.project.speakmate.R
import com.project.speakmate.domain.model.ReassessmentStep
import com.project.speakmate.domain.model.SpeakingLevel
import com.project.speakmate.ui.components.button.PrimaryButton
import com.project.speakmate.ui.components.button.SecondaryButton
import com.project.speakmate.ui.components.lottie.AnimatedMascot
import com.project.speakmate.ui.components.lottie.MascotAnimation
import com.project.speakmate.ui.components.text.DetailText
import com.project.speakmate.ui.placement.state.ReassessmentPhase
import com.project.speakmate.utils.AppConstant

@Composable
fun ReassessmentStatusScreen(
    phase: ReassessmentPhase,
    step: ReassessmentStep?,
    targetLevel: SpeakingLevel,
    hasPendingGrading: Boolean,
    hasReachedAudioLimit: Boolean,
    onExit: () -> Unit,
    onContinue: () -> Unit,
    onRetryLoad: () -> Unit,
    onRetryGrading: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNextTask = phase == ReassessmentPhase.NEXT_TASK
    val isGrading = phase == ReassessmentPhase.GRADING
    val isLoading = phase == ReassessmentPhase.LOADING || phase == ReassessmentPhase.CLOSED
    val isProcessing = isGrading || isLoading
    val (title, description) =
        when {
            hasPendingGrading ->
                stringResource(R.string.promotion_grading_failed_title) to
                    stringResource(R.string.promotion_grading_failed_description)
            isNextTask ->
                stringResource(
                    if (step == ReassessmentStep.NEXT_PROBE) R.string.promotion_next_probe_title
                    else R.string.promotion_next_confirmation_title,
                    targetLevel.name
                ) to
                    stringResource(
                        if (step == ReassessmentStep.NEXT_PROBE) R.string.promotion_next_probe_description
                        else R.string.promotion_next_confirmation_description
                    )
            isGrading ->
                stringResource(R.string.promotion_grading_title) to
                    stringResource(R.string.promotion_grading_description)
            isLoading ->
                stringResource(R.string.assessment_loading_title) to
                    stringResource(R.string.assessment_loading_description)
            else ->
                stringResource(R.string.promotion_runtime_load_error) to
                    stringResource(R.string.promotion_load_failed_description)
        }
    PlacementStateContent(
        title = title,
        description = description,
        onBack = onExit,
        headerTitle = if (isNextTask || isGrading) null else stringResource(R.string.promotion_header),
        statusLabel = if (isGrading) stringResource(R.string.placement_grading_status) else null,
        isProcessing = isProcessing,
        modifier = modifier,
        illustration = {
            AnimatedMascot(
                animation = when {
                    isProcessing -> MascotAnimation.ASSESSING
                    isNextTask -> MascotAnimation.CALL_MASCOT
                    else -> MascotAnimation.NETWORK_ERROR
                },
                marker = if (isNextTask) AppConstant.CALL_MASCOT_LISTENING_MARKER else null,
                modifier = Modifier.size(160.dp)
            )
        },
        actions = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasReachedAudioLimit) {
                    val maxAudioMinutes =
                        AppConstant.MAX_ASSESSMENT_AUDIO_MILLIS /
                            (AppConstant.MILLIS_PER_SECOND * AppConstant.SECONDS_PER_MINUTE)
                    DetailText(text = stringResource(R.string.placement_time_limit_notice, maxAudioMinutes))
                }
                when {
                    hasPendingGrading -> PrimaryButton(
                        text = stringResource(R.string.assessment_retry_grading),
                        onClick = onRetryGrading
                    )
                    isNextTask -> {
                        PrimaryButton(text = stringResource(R.string.placement_continue), onClick = onContinue)
                        SecondaryButton(text = stringResource(R.string.promotion_end_assessment), onClick = onExit)
                    }
                    !isProcessing -> {
                        PrimaryButton(text = stringResource(R.string.content_retry), onClick = onRetryLoad)
                        SecondaryButton(
                            text = stringResource(R.string.goal_assessment_return_to_path),
                            onClick = onExit
                        )
                    }
                }
            }
        }
    )
}
